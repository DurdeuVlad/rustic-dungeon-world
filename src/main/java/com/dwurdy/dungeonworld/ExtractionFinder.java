package com.dwurdy.dungeonworld;

import com.mojang.datafixers.util.Either;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Queue;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;
import net.minecraft.Util;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ChunkLevel;
import net.minecraft.server.level.ChunkHolder;
import net.minecraft.server.level.FullChunkStatus;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkStatus;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureCheckResult;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;
import net.minecraft.world.level.levelgen.structure.placement.StructurePlacement;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.TickEvent;

/**
 * Finds the nearest extraction zone without stalling the server.
 *
 * <p>Vanilla {@code /locate} scans rings of structure cells in one go, which froze a fresh dimension
 * for minutes, and its structure cache is not thread safe, so it can't move to a worker thread
 * either. This lists the possible zone chunks (plain math), then checks a few of them per tick on
 * the server thread. Answers are remembered until the server stops.
 */
public final class ExtractionFinder {
    private static final ResourceKey<Structure> ZONE = ResourceKey.create(Registries.STRUCTURE, DungeonWorld.id("extraction_zone"));
    private static final long BUDGET_NANOS = 2_000_000L;
    private static final int MAX_KNOWN = 8192;
    private static final int HINT_RADIUS_CHUNKS = 160;
    private static final double HINT_REFRESH_BLOCKS = 128.0;
    private static final int LOAD_ATTEMPTS = 5;
    /**
     * Keeps a chunk's structure data loading until it is read. The ticket {@code getChunkFuture} adds by
     * itself lasts one tick, so any load that takes longer was cancelled.
     */
    private static final TicketType<ChunkPos> TICKET = TicketType.create("dungeonworld_extraction_finder", Comparator.comparingLong(ChunkPos::toLong));
    /** Ticket distance that loads a chunk to structure starts and no further. */
    private static final int TICKET_DISTANCE = ChunkLevel.byStatus(FullChunkStatus.FULL) - ChunkLevel.byStatus(ChunkStatus.STRUCTURE_STARTS);

    private static final Queue<Search> QUEUE = new ArrayDeque<>();
    private static final Map<Long, Optional<BlockPos>> KNOWN = new HashMap<>();
    private static final Map<UUID, Hint> HINTS = new HashMap<>();
    private static final Set<UUID> SEARCHING = new HashSet<>();

    private ExtractionFinder() {
    }

    private record Hint(BlockPos from, Optional<BlockPos> zone) {
    }

    private static final class Search {
        final List<ChunkPos> candidates;
        final StructurePlacement placement;
        final Holder<Structure> structure;
        final Consumer<Optional<BlockPos>> done;
        int next;
        /** Structure data of the current candidate while the chunk system works on it. Completes with null if the load failed. */
        CompletableFuture<Optional<BlockPos>> loading;
        int attempts;

        Search(List<ChunkPos> candidates, StructurePlacement placement, Holder<Structure> structure, Consumer<Optional<BlockPos>> done) {
            this.candidates = candidates;
            this.placement = placement;
            this.structure = structure;
            this.done = done;
        }
    }

    /** Queues a search. {@code done} runs on the server thread, with an empty result when nothing is in range. */
    public static void find(ServerLevel level, BlockPos origin, int radiusChunks, Consumer<Optional<BlockPos>> done) {
        Holder<Structure> holder = level.registryAccess().registryOrThrow(Registries.STRUCTURE).getHolder(ZONE).orElse(null);
        if (holder != null) {
            for (StructurePlacement placement : level.getChunkSource().getGeneratorState().getPlacementsForStructure(holder)) {
                if (placement instanceof RandomSpreadStructurePlacement spread) {
                    QUEUE.add(new Search(candidates(level.getChunkSource().getGeneratorState().getLevelSeed(), spread, new ChunkPos(origin), radiusChunks), spread, holder, done));
                    return;
                }
            }
        }
        done.accept(Optional.empty());
    }

    private static List<ChunkPos> candidates(long seed, RandomSpreadStructurePlacement placement, ChunkPos center, int radius) {
        int spacing = placement.spacing();
        List<ChunkPos> found = new ArrayList<>();
        for (int cx = Math.floorDiv(center.x - radius, spacing); cx <= Math.floorDiv(center.x + radius, spacing); ++cx) {
            for (int cz = Math.floorDiv(center.z - radius, spacing); cz <= Math.floorDiv(center.z + radius, spacing); ++cz) {
                ChunkPos chunk = placement.getPotentialStructureChunk(seed, cx * spacing, cz * spacing);
                if (distance(chunk, center) <= (long) radius * radius) {
                    found.add(chunk);
                }
            }
        }
        found.sort(Comparator.comparingLong(chunk -> distance(chunk, center)));
        return found;
    }

    private static long distance(ChunkPos a, ChunkPos b) {
        long dx = a.x - b.x;
        long dz = a.z - b.z;
        return dx * dx + dz * dz;
    }

    static void tick(TickEvent.LevelTickEvent event) {
        if (event.phase != TickEvent.Phase.END || QUEUE.isEmpty() || !(event.level instanceof ServerLevel level) || !DungeonWorld.dungeon(level)) {
            return;
        }
        long deadline = System.nanoTime() + BUDGET_NANOS;
        do {
            Search search = QUEUE.peek();
            Optional<BlockPos> zone = Optional.empty();
            if (search.next < search.candidates.size()) {
                zone = check(level, search, search.candidates.get(search.next));
                if (zone == null) {
                    return; // still loading, look again next tick
                }
                ++search.next;
            }
            if (zone.isPresent() || search.next >= search.candidates.size()) {
                QUEUE.poll();
                search.done.accept(zone);
            }
        } while (!QUEUE.isEmpty() && System.nanoTime() < deadline);
    }

    /** The zone in this chunk, empty if there is none, or null while the answer is being loaded. */
    private static Optional<BlockPos> check(ServerLevel level, Search search, ChunkPos chunk) {
        Optional<BlockPos> zone = KNOWN.get(chunk.toLong());
        if (zone != null) {
            return zone;
        }
        Structure structure = search.structure.value();
        if (search.loading == null) {
            if (level.structureManager().checkStructurePresence(chunk, structure, false) == StructureCheckResult.START_NOT_PRESENT) {
                return remember(chunk, Optional.empty());
            }
            level.getChunkSource().addRegionTicket(TICKET, chunk, TICKET_DISTANCE, chunk);
            // Asked from another thread, getChunkFuture hands the work to the chunk system without making the server wait for it.
            search.loading = CompletableFuture
                .supplyAsync(() -> level.getChunkSource().getChunkFuture(chunk.x, chunk.z, ChunkStatus.STRUCTURE_STARTS, true), Util.backgroundExecutor())
                .thenCompose(future -> future)
                .handle((result, error) -> loaded(result, structure));
        }
        if (!search.loading.isDone()) {
            return null;
        }
        zone = search.loading.join();
        search.loading = null;
        level.getChunkSource().removeRegionTicket(TICKET, chunk, TICKET_DISTANCE, chunk);
        if (zone == null) {
            // A failed load says nothing about the zone, so it is tried again and never remembered.
            if (++search.attempts < LOAD_ATTEMPTS) {
                return null;
            }
            search.attempts = 0;
            return Optional.empty();
        }
        search.attempts = 0;
        return remember(chunk, zone);
    }

    /** The zone in a loaded chunk, empty if it has none, or null if the chunk could not be loaded. */
    static Optional<BlockPos> loaded(Either<ChunkAccess, ChunkHolder.ChunkLoadingFailure> result, Structure structure) {
        ChunkAccess chunk = result == null ? null : result.left().orElse(null);
        return chunk == null ? null : zoneIn(chunk, structure);
    }

    private static Optional<BlockPos> zoneIn(ChunkAccess chunk, Structure structure) {
        StructureStart start = chunk.getStartForStructure(structure);
        return start != null && start.isValid() ? Optional.of(start.getBoundingBox().getCenter()) : Optional.empty();
    }

    private static Optional<BlockPos> remember(ChunkPos chunk, Optional<BlockPos> zone) {
        if (KNOWN.size() >= MAX_KNOWN) {
            KNOWN.clear();
        }
        KNOWN.put(chunk.toLong(), zone);
        return zone;
    }

    /** The zone to point this player at, or null while it is unknown. Starts a new search after the player has moved on. */
    static BlockPos hint(ServerPlayer player) {
        UUID id = player.getUUID();
        BlockPos here = player.blockPosition();
        Hint hint = HINTS.get(id);
        if ((hint == null || !hint.from().closerThan(here, HINT_REFRESH_BLOCKS)) && SEARCHING.add(id)) {
            find(player.serverLevel(), here, HINT_RADIUS_CHUNKS, zone -> {
                if (SEARCHING.remove(id)) {
                    HINTS.put(id, new Hint(here, zone));
                }
            });
        }
        return hint == null ? null : hint.zone().orElse(null);
    }

    static void forget(UUID player) {
        HINTS.remove(player);
        SEARCHING.remove(player);
    }

    static void logout(PlayerEvent.PlayerLoggedOutEvent event) {
        forget(event.getEntity().getUUID());
    }

    static void clear() {
        QUEUE.clear();
        KNOWN.clear();
        HINTS.clear();
        SEARCHING.clear();
    }
}
