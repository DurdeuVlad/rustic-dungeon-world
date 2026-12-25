package com.dwurdy.dungeonworld;

import com.dwurdy.dungeonworld.commands.DungeonWorldCommands;
import java.util.HashSet;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.event.entity.EntityTravelToDimensionEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.event.level.ExplosionEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

@Mod(value = "dungeonworld")
public final class DungeonWorld {
    public static final String ID = "dungeonworld";
    public static final ResourceKey<Level> DIMENSION = ResourceKey.create(Registries.DIMENSION, id("dungeon"));
    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, ID);
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, ID);
    private static final DeferredRegister<com.mojang.serialization.Codec<? extends BiomeSource>> BIOME_SOURCES = DeferredRegister.create(Registries.BIOME_SOURCE, ID);
    private static final DeferredRegister<com.mojang.serialization.Codec<? extends DensityFunction>> DENSITIES;
    public static final RegistryObject<Block> EXTRACTION;
    public static final RegistryObject<PortalBlock> PORTAL;
    public static final RegistryObject<PortalFrameBlock> PORTAL_FRAME;
    public static final RegistryObject<PortalKitItem> PORTAL_KIT;
    private static final String PROTOCOL = "2";
    private static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(id("main"), () -> PROTOCOL, PROTOCOL::equals, PROTOCOL::equals);
    private static final String DATA = "dungeonworld";
    private static final String PREVIOUS_MODE = "previousMode";
    private static final Set<UUID> TRANSFERRING;
    private static final ForgeConfigSpec SPEC;
    public static final ForgeConfigSpec.IntValue RUN_SECONDS;
    public static final ForgeConfigSpec.IntValue COOLDOWN_SECONDS;
    public static final ForgeConfigSpec.IntValue EXTRACTION_SECONDS;
    public static final ForgeConfigSpec.IntValue EXTRACTION_COOLDOWN_PERCENT;
    public static final ForgeConfigSpec.BooleanValue EXTRACTION_HINT;
    public static final ForgeConfigSpec.BooleanValue PORTAL_KITS;
    public static final ForgeConfigSpec.BooleanValue PROTECT_DUNGEON;
    public static final ForgeConfigSpec.ConfigValue<java.util.List<? extends String>> EXTRA_BIOMES;
    public static final ForgeConfigSpec.IntValue EXTRA_BIOME_CHANCE;

    public DungeonWorld() {
        IEventBus bus = FMLJavaModLoadingContext.get().getModEventBus();
        ModLoadingContext container = ModLoadingContext.get();
        BLOCKS.register(bus);
        ITEMS.register(bus);
        BIOME_SOURCES.register(bus);
        DENSITIES.register(bus);
        container.registerConfig(ModConfig.Type.COMMON, SPEC);
        container.registerConfig(ModConfig.Type.COMMON, WeeklyReset.SPEC, "dungeonworld-reset.toml");
        MinecraftForge.EVENT_BUS.addListener(WeeklyReset::beforeStart);
        MinecraftForge.EVENT_BUS.addListener(WeeklyReset::tick);
        MinecraftForge.EVENT_BUS.addListener(DungeonSpawnLimits::finalizeSpawn);
        MinecraftForge.EVENT_BUS.addListener(ExtractionZones::tick);
        MinecraftForge.EVENT_BUS.addListener(ExtractionZones::logout);
        MinecraftForge.EVENT_BUS.addListener(ExtractionFinder::tick);
        MinecraftForge.EVENT_BUS.addListener(ExtractionFinder::logout);
        MinecraftForge.EVENT_BUS.addListener(DungeonWorld::stopped);
        MinecraftForge.EVENT_BUS.addListener(DungeonRelicLoot::load);
        MinecraftForge.EVENT_BUS.addListener(DungeonDayCycle::tick);
        CHANNEL.registerMessage(0, Timer.class, Timer::write, Timer::read, (timer, context) -> {
            context.get().enqueueWork(() -> DungeonHudState.update(timer.seconds(), timer.zone()));
            context.get().setPacketHandled(true);
        }, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        if (FMLEnvironment.dist == Dist.CLIENT) {
            DungeonWorldClient.init(container);
        }
        bus.addListener(DungeonWorld::creativeTab);
        bus.addListener(OlderModVersions::addPacks);
        MinecraftForge.EVENT_BUS.addListener(DungeonWorldCommands::register);
        MinecraftForge.EVENT_BUS.addListener(DungeonWorld::tick);
        MinecraftForge.EVENT_BUS.addListener(DungeonWorld::clonePlayer);
        MinecraftForge.EVENT_BUS.addListener(DungeonWorld::respawn);
        MinecraftForge.EVENT_BUS.addListener(DungeonWorld::travel);
        MinecraftForge.EVENT_BUS.addListener(DungeonWorld::breakBlock);
        MinecraftForge.EVENT_BUS.addListener(DungeonWorld::placeBlock);
        MinecraftForge.EVENT_BUS.addListener(DungeonWorld::explosion);
        MinecraftForge.EVENT_BUS.addListener(DungeonWorld::useBed);
    }

    public static ResourceLocation id(String path) {
        return new ResourceLocation(ID, path);
    }

    public static CompoundTag data(ServerPlayer p) {
        CompoundTag root = p.getPersistentData();
        if (!root.contains(DATA)) {
            root.put(DATA, new CompoundTag());
        }
        return root.getCompound(DATA);
    }

    public static String clock(long seconds) {
        seconds = Math.max(0L, seconds);
        return String.format("%02d:%02d:%02d", seconds / 3600L, seconds / 60L % 60L, seconds % 60L);
    }

    /** Sends a line from the mod's language file. */
    public static void message(ServerPlayer p, String key, Object... args) {
        p.sendSystemMessage(Component.translatable("dungeonworld." + key, args));
    }

    public static boolean dungeon(Level l) {
        return l.dimension().equals(DIMENSION);
    }

    public static boolean operator(ServerPlayer p) {
        return p.hasPermissions(2);
    }

    /** Operators in creative or spectator mode can visit the dungeon freely, outside the expedition rules. */
    static boolean visiting(ServerPlayer p) {
        return operator(p) && (p.isCreative() || p.isSpectator());
    }

    /** Players who are bound to adventure mode and the block protection inside the dungeon. */
    private static boolean restricted(ServerPlayer p) {
        return PROTECT_DUNGEON.get() && !operator(p);
    }

    /** Switches to adventure mode for the run and remembers the old mode, so {@link #finish} can give it back. */
    private static void restrict(ServerPlayer p, CompoundTag d) {
        if (!restricted(p)) {
            return;
        }
        GameType mode = p.gameMode.getGameModeForPlayer();
        if (!d.contains(PREVIOUS_MODE)) {
            d.putString(PREVIOUS_MODE, mode.getName());
        }
        if (mode != GameType.ADVENTURE) {
            p.setGameMode(GameType.ADVENTURE);
        }
    }

    static boolean move(ServerPlayer p, ServerLevel target, double x, double y, double z, float yaw) {
        TRANSFERRING.add(p.getUUID());
        try {
            p.teleportTo(target, x, y, z, Set.of(), yaw, 0.0f);
            // The player's own tick ends by restoring the position it started with. Without this the player
            // stands at the old coordinates in the new dimension until their client answers.
            p.connection.resetPosition();
            p.setDeltaMovement(0.0, 0.0, 0.0);
            p.fallDistance = 0.0f;
            // Still the block below the old position: the next tick would look it up in the new
            // dimension and wait for that far-away chunk to generate.
            p.mainSupportingBlockPos = Optional.empty();
            return p.serverLevel() == target;
        } finally {
            TRANSFERRING.remove(p.getUUID());
        }
    }

    static void enter(ServerPlayer p, BlockPos portal) {
        if (WeeklyReset.pending()) {
            return;
        }
        if (!p.isAlive() || p.isPassenger() || p.isVehicle() || !p.serverLevel().dimension().equals(Level.OVERWORLD)) {
            return;
        }
        CompoundTag d = data(p);
        long now = System.currentTimeMillis();
        if (d.getLong("portalMessageAt") > now) {
            return;
        }
        d.putLong("portalMessageAt", now + 3000L);
        if (d.getLong("endsAt") > 0L) {
            return;
        }
        long remaining = d.getLong("cooldownUntil") - now;
        if (remaining > 0L) {
            message(p, "portal.cooldown", clock((remaining + 999L) / 1000L));
            return;
        }
        ServerLevel target = p.server.getLevel(DIMENSION);
        if (target == null) {
            message(p, "portal.unavailable");
            return;
        }
        BlockPos base = portal;
        while (p.level().getBlockState(base.below()).is(PORTAL.get())) {
            base = base.below();
        }
        Direction facing = p.level().getBlockState(base).getValue(PortalBlock.FACING);
        BlockPos back = base.relative(facing, 2);
        if (!safe(p.serverLevel(), back)) {
            message(p, "portal.blocked_exit");
            return;
        }
        if (!Landing.prepare(target)) {
            message(p, "portal.preparing");
            return;
        }
        d.putDouble("returnX", back.getX() + 0.5);
        d.putDouble("returnY", back.getY());
        d.putDouble("returnZ", back.getZ() + 0.5);
        d.putFloat("returnYaw", facing.getOpposite().toYRot());
        d.putBoolean("hasReturn", true);
        BlockPos arrival = Landing.place(target);
        if (arrival == null) {
            message(p, "portal.no_landing");
            return;
        }
        d.putLong("endsAt", now + RUN_SECONDS.get() * 1000L);
        d.putLong("resetGeneration", WeeklyReset.generation());
        if (!move(p, target, arrival.getX() + 0.5, arrival.getY(), arrival.getZ() + 0.5, 0.0f)) {
            d.remove("endsAt");
            message(p, "portal.entry_blocked");
            return;
        }
        d.remove(PREVIOUS_MODE);
        restrict(p, d);
        ExtractionFinder.forget(p.getUUID());
        sync(p, d.getLong("endsAt"));
        message(p, "run.started", clock(RUN_SECONDS.get()));
    }

    static boolean safe(ServerLevel level, BlockPos pos) {
        return level.getBlockState(pos).getCollisionShape(level, pos).isEmpty()
            && level.getBlockState(pos.above()).getCollisionShape(level, pos.above()).isEmpty()
            && level.getFluidState(pos).isEmpty()
            && level.getFluidState(pos.above()).isEmpty()
            && level.getBlockState(pos.below()).isCollisionShapeFullBlock(level, pos.below());
    }

    static BlockPos fallback(ServerLevel level, BlockPos origin) {
        for (int r = 0; r <= 8; ++r) {
            for (int x = -r; x <= r; ++x) {
                for (int z = -r; z <= r; ++z) {
                    for (int dy = -3; dy <= 3; ++dy) {
                        BlockPos pos = origin.offset(x, dy, z);
                        if (!safe(level, pos)) continue;
                        return pos;
                    }
                }
            }
        }
        int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, origin.getX(), origin.getZ());
        return new BlockPos(origin.getX(), y, origin.getZ());
    }

    public static void finish(ServerPlayer p, Component reason, long endedAt) {
        finish(p, reason, endedAt, 100);
    }

    /** Returns the player to their portal and charges {@code cooldownPercent} of the cooldown if a run was active. */
    public static void finish(ServerPlayer p, Component reason, long endedAt, int cooldownPercent) {
        CompoundTag d = data(p);
        boolean active = d.getLong("endsAt") > 0L;
        ServerLevel overworld = p.server.overworld();
        BlockPos wanted = d.getBoolean("hasReturn")
            ? BlockPos.containing(d.getDouble("returnX"), d.getDouble("returnY"), d.getDouble("returnZ"))
            : overworld.getSharedSpawnPos();
        BlockPos back = safe(overworld, wanted) ? wanted : fallback(overworld, wanted);
        if (!move(p, overworld, back.getX() + 0.5, back.getY(), back.getZ() + 0.5, d.contains("returnYaw") ? d.getFloat("returnYaw") : 180.0f)) {
            return;
        }
        if (active) {
            d.putLong("cooldownUntil", endedAt + COOLDOWN_SECONDS.get() * 10L * cooldownPercent);
        }
        d.remove("endsAt");
        d.putLong("portalMessageAt", System.currentTimeMillis() + 3000L);
        if (d.contains(PREVIOUS_MODE)) {
            p.setGameMode(GameType.byName(d.getString(PREVIOUS_MODE), GameType.SURVIVAL));
            d.remove(PREVIOUS_MODE);
        } else if (active && !operator(p) && p.gameMode.getGameModeForPlayer() == GameType.ADVENTURE) {
            // Run started by a version that did not remember the old mode.
            p.setGameMode(GameType.SURVIVAL);
        }
        ExtractionFinder.forget(p.getUUID());
        sync(p, 0L);
        p.sendSystemMessage(reason);
    }

    /** Rewrites the saved position of a player whose run ended while they were offline. {@link #tick} then finishes the run. */
    public static void joinAtPortal(ServerPlayer p, CompoundTag saved) {
        CompoundTag d = data(p);
        long end = d.getLong("endsAt");
        boolean over = end > 0L && (end <= System.currentTimeMillis() || d.getLong("resetGeneration") < WeeklyReset.generation());
        if (over && d.getBoolean("hasReturn") && DIMENSION.location().toString().equals(saved.getString("Dimension"))) {
            saved.putString("Dimension", Level.OVERWORLD.location().toString());
            // Something they rode in the dungeon would come along otherwise.
            saved.remove("RootVehicle");
            p.moveTo(d.getDouble("returnX"), d.getDouble("returnY"), d.getDouble("returnZ"), d.getFloat("returnYaw"), 0.0f);
        }
    }

    private static void tick(TickEvent.PlayerTickEvent event) {
        Player player = event.player;
        if (event.phase != TickEvent.Phase.END || !(player instanceof ServerPlayer p) || p.tickCount % 20 != 0 || !p.isAlive()) {
            return;
        }
        CompoundTag d = data(p);
        long end = d.getLong("endsAt");
        if (end > 0L) {
            if (d.getLong("resetGeneration") < WeeklyReset.generation()) {
                finish(p, Component.translatable("dungeonworld.run.reset_offline"), Math.min(System.currentTimeMillis(), end), 0);
                return;
            }
            if (System.currentTimeMillis() >= end) {
                finish(p, Component.translatable("dungeonworld.run.expired"), end);
                return;
            }
            if (!dungeon(p.level())) {
                finish(p, Component.translatable("dungeonworld.run.left_dimension"), System.currentTimeMillis());
                return;
            }
            restrict(p, d);
            sync(p, end);
        } else if (dungeon(p.level()) && !visiting(p)) {
            finish(p, Component.translatable("dungeonworld.run.no_run"), System.currentTimeMillis());
        }
    }

    private static void clonePlayer(PlayerEvent.Clone event) {
        if (event.getEntity() instanceof ServerPlayer p) {
            p.getPersistentData().put(DATA, event.getOriginal().getPersistentData().getCompound(DATA).copy());
        }
    }

    private static void respawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer p && data(p).getLong("endsAt") > 0L) {
            finish(p, Component.translatable("dungeonworld.run.respawned"), Math.min(System.currentTimeMillis(), data(p).getLong("endsAt")));
        }
    }

    private static void travel(EntityTravelToDimensionEvent event) {
        Entity entity = event.getEntity();
        if (entity instanceof ServerPlayer p && !TRANSFERRING.contains(p.getUUID()) && !visiting(p)
            && (event.getDimension().equals(DIMENSION) || dungeon(p.level()))) {
            event.setCanceled(true);
            CompoundTag d = data(p);
            long now = System.currentTimeMillis();
            if (d.getLong("travelMessageAt") <= now) {
                d.putLong("travelMessageAt", now + 3000L);
                message(p, "portal.use_portal");
            }
        }
    }

    private static void breakBlock(BlockEvent.BreakEvent event) {
        if (event.getPlayer() instanceof ServerPlayer p && dungeon(p.level()) && restricted(p)) {
            event.setCanceled(true);
        }
    }

    private static void placeBlock(BlockEvent.EntityPlaceEvent event) {
        if (event.getEntity() instanceof ServerPlayer p && dungeon(p.level()) && restricted(p)
            && !event.getPlacedBlock().is(Blocks.LADDER) && !event.getPlacedBlock().is(Blocks.SCAFFOLDING)) {
            event.setCanceled(true);
        }
    }

    /** Many dungeons are furnished with beds, and like in the Nether they would blow up in the player's face. */
    private static void useBed(PlayerInteractEvent.RightClickBlock event) {
        if (dungeon(event.getLevel()) && event.getLevel().getBlockState(event.getPos()).getBlock() instanceof BedBlock) {
            event.setUseBlock(Event.Result.DENY);
            if (event.getHand() == InteractionHand.MAIN_HAND) {
                event.getEntity().displayClientMessage(Component.translatable("dungeonworld.no_sleep"), true);
            }
        }
    }

    private static void explosion(ExplosionEvent.Detonate event) {
        if (PROTECT_DUNGEON.get() && dungeon(event.getLevel())) {
            event.getAffectedBlocks().clear();
        }
    }

    public static int createPortal(ServerPlayer p) {
        if (!p.level().dimension().equals(Level.OVERWORLD)) {
            message(p, "portal.overworld_only");
            return 0;
        }
        BlockPos corner = p.blockPosition().offset(-1, 0, -4);
        if (!PortalStructure.clear(p.level(), corner, Direction.SOUTH)) {
            message(p, "portal.need_space_command");
            return 0;
        }
        PortalStructure.buildPermanent(p.serverLevel(), corner, Direction.SOUTH);
        prepareLanding(p);
        message(p, "portal.created");
        return 1;
    }

    /** A new portal is about to be used, so start on the landing area. */
    static void prepareLanding(ServerPlayer p) {
        ServerLevel dungeon = p.server.getLevel(DIMENSION);
        if (dungeon != null) {
            Landing.prepare(dungeon);
        }
    }

    private static void creativeTab(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey().equals(CreativeModeTabs.TOOLS_AND_UTILITIES)) {
            event.accept(PORTAL_KIT.get());
        }
    }

    private static void stopped(ServerStoppedEvent event) {
        ExtractionZones.WAITING.clear();
        ExtractionFinder.clear();
        Landing.clear();
        TRANSFERRING.clear();
    }

    private static void send(ServerPlayer p, Timer timer) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> p), timer);
    }

    public static void sync(ServerPlayer p, long end) {
        if (end == 0L) {
            send(p, new Timer(0L, Optional.empty()));
            return;
        }
        BlockPos zone = EXTRACTION_HINT.get() && dungeon(p.level()) ? ExtractionFinder.hint(p) : null;
        send(p, new Timer(Math.max(1L, (end - System.currentTimeMillis() + 999L) / 1000L), Optional.ofNullable(zone)));
    }

    static {
        BIOME_SOURCES.register("natural", () -> NaturalDungeonBiomeSource.CODEC);
        DENSITIES = DeferredRegister.create(Registries.DENSITY_FUNCTION_TYPE, ID);
        DENSITIES.register("forest_mask", () -> ForestTerrainMask.CODEC);
        DENSITIES.register("column_cache", () -> ColumnCache.CODEC);
        EXTRACTION = BLOCKS.register("extraction_marker", () -> new Block(BlockBehaviour.Properties.of().strength(-1.0f, 3600000.0f).pushReaction(PushReaction.BLOCK).lightLevel(state -> 15)));
        PORTAL = BLOCKS.register("portal", () -> new PortalBlock(BlockBehaviour.Properties.of().strength(-1.0f, 3600000.0f).noCollission().noOcclusion().pushReaction(PushReaction.BLOCK).lightLevel(state -> 12).noLootTable()));
        PORTAL_FRAME = BLOCKS.register("portal_frame", () -> new PortalFrameBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BLACK).strength(10.0f, 3600000.0f).lightLevel(state -> 10).pushReaction(PushReaction.BLOCK).noLootTable()));
        PORTAL_KIT = ITEMS.register("portal_kit", () -> new PortalKitItem(new Item.Properties().stacksTo(16)));
        TRANSFERRING = new HashSet<>();
        ForgeConfigSpec.Builder b = new ForgeConfigSpec.Builder();
        RUN_SECONDS = b.comment("Real seconds per expedition; continues while offline.").defineInRange("runSeconds", 3600, 10, 86400);
        COOLDOWN_SECONDS = b.comment("Real seconds after an expedition ends before re-entry.").defineInRange("cooldownSeconds", 14400, 0, 604800);
        EXTRACTION_SECONDS = b.comment("Seconds a player has to stand on an extraction pad.").defineInRange("extractionSeconds", 60, 1, 600);
        EXTRACTION_COOLDOWN_PERCENT = b.comment("Percent of the cooldown charged after leaving through an extraction zone.",
                "This is the reward for extracting: 50 halves the wait, 0 removes it, 100 makes it the same as any other way out.").defineInRange("extractionCooldownPercent", 50, 0, 100);
        EXTRACTION_HINT = b.comment("Show players on an expedition the distance and direction to the nearest extraction zone.").define("showExtractionHint", true);
        PORTAL_KITS = b.comment("Let players build dungeon portals with the craftable portal kit.",
                "Turn this off if only operators should place portals (/dungeonworld portal). To change the price, override the recipe dungeonworld:portal_kit.").define("portalKits", true);
        PROTECT_DUNGEON = b.comment("Keep the dungeon intact: adventure mode for non-operators, no block breaking or placing (except ladders and scaffolding), no explosion damage to blocks.").define("protectDungeon", true);
        b.comment("Mix biomes from other mods into the dungeon dimension.",
                "Biomes can also be added with a datapack: add them to the biome tag dungeonworld:extra_biomes",
                "(data/dungeonworld/tags/worldgen/biome/extra_biomes.json). Entries from both places are combined.",
                "Changes apply to chunks generated after a restart; the weekly reset regenerates the whole dimension.").push("biomes");
        EXTRA_BIOMES = b.comment("Biome ids (\"modid:biome\") or biome tags (\"#modid:tag\") to mix in.",
                "Entries whose mod is not installed are skipped with a warning in the log.",
                "Example: [\"biomesoplenty:lavender_field\", \"#minecraft:is_jungle\"]").defineListAllowEmpty("extraBiomes", java.util.List.of(), ExtraBiomeEntries::isString);
        EXTRA_BIOME_CHANCE = b.comment("Percent of dungeon land regions that use one of the extra biomes instead of a built-in one.",
                "Each region still keeps the terrain shape of the built-in biome it replaces. 0 turns extra biomes off.").defineInRange("extraBiomeChance", 35, 0, 100);
        b.pop();
        SPEC = b.build();
    }

    /** Seconds left (0 = no expedition) and the nearest extraction zone, if the server shares it. */
    public record Timer(long seconds, Optional<BlockPos> zone) {
        void write(FriendlyByteBuf buffer) {
            buffer.writeVarLong(seconds);
            buffer.writeOptional(zone, FriendlyByteBuf::writeBlockPos);
        }

        static Timer read(FriendlyByteBuf buffer) {
            return new Timer(buffer.readVarLong(), buffer.readOptional(FriendlyByteBuf::readBlockPos));
        }
    }
}
