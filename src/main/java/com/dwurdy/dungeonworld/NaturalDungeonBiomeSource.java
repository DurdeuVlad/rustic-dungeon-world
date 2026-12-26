package com.dwurdy.dungeonworld;

import com.google.common.base.Suppliers;
import com.mojang.datafixers.util.Pair;
import com.mojang.logging.LogUtils;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.Supplier;
import java.util.stream.Stream;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.RegistryOps;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.biome.FeatureSorter;
import net.minecraft.world.level.biome.MultiNoiseBiomeSource;
import net.minecraft.world.level.biome.MultiNoiseBiomeSourceParameterList;
import org.slf4j.Logger;

/**
 * Biome source of the dungeon dimension.
 *
 * <p>Land is split into Voronoi regions (96 quarts across). Each region gets one of four base biomes
 * ({@code basalt_deltas}, {@code crimson_forest}, {@code desert}, {@code warped_forest}); the base
 * index also drives {@link ForestTerrainMask}, so terrain and biome always agree. Oceans follow the
 * vanilla overworld climate.
 *
 * <p>Biomes from other mods can be mixed in through the {@code dungeonworld:extra_biomes} biome tag
 * (datapacks, KubeJS) and the {@code biomes.extraBiomes} config list. A region picked for an extra
 * biome keeps the terrain shape of the base biome it replaces, and structures treat it as that base
 * biome (see {@link #structureBiome}), so dungeons keep spawning there.
 */
public final class NaturalDungeonBiomeSource extends BiomeSource {
    private static final Logger LOGGER = LogUtils.getLogger();
    public static final TagKey<Biome> EXTRA_BIOMES_TAG = TagKey.create(Registries.BIOME, DungeonWorld.id("extra_biomes"));
    public static final Codec<NaturalDungeonBiomeSource> CODEC = RecordCodecBuilder.create(i -> i.group(RegistryOps.retrieveGetter(Registries.BIOME)).apply(i, NaturalDungeonBiomeSource::new));

    private final HolderGetter<Biome> biomes;
    private final Optional<HolderSet.Named<Biome>> extraTag;
    private final List<Holder<Biome>> choices;
    private final Holder<Biome> ocean;
    private final MultiNoiseBiomeSource terrainBiomes;
    private final List<Holder<Biome>> landChoices;
    // Resolved on first use: biome tags are bound after the dimension is decoded, before chunks generate.
    private final Supplier<Extras> extras = Suppliers.memoize(this::resolveExtras);

    private record Extras(List<Holder<Biome>> biomes, int chancePercent) {
    }

    @SuppressWarnings("unchecked")
    private NaturalDungeonBiomeSource(HolderGetter<Biome> biomes) {
        this.biomes = biomes;
        this.extraTag = biomes.get(EXTRA_BIOMES_TAG);
        Climate.ParameterList<Holder<Biome>> vanilla = (Climate.ParameterList<Holder<Biome>>) (Climate.ParameterList<?>) MultiNoiseBiomeSourceParameterList.knownPresets().get(MultiNoiseBiomeSourceParameterList.Preset.OVERWORLD);
        TreeSet<String> names = new TreeSet<>(List.of("crimson_forest", "warped_forest", "basalt_deltas", "desert", "ocean"));
        this.choices = names.stream().map(name -> (Holder<Biome>) biomes.getOrThrow(ResourceKey.create(Registries.BIOME, DungeonWorld.id(name)))).toList();
        this.ocean = this.choices.stream().filter(b -> path(b).equals("ocean")).findFirst().orElseThrow();
        this.terrainBiomes = MultiNoiseBiomeSource.createFromList(new Climate.ParameterList<>(vanilla.values().stream().map(pair -> Pair.of(pair.getFirst(), this.terrainBiome(((ResourceKey<Biome>) (Object) pair.getSecond()).location().getPath()))).toList()));
        this.landChoices = this.choices.stream().filter(b -> !terrainBound(path(b))).toList();
    }

    /**
     * The dungeon's version of an overworld biome. Biome mods can add their own entries to the
     * vanilla overworld list this is built from; those only need to be told apart as land or ocean.
     */
    private Holder<Biome> terrainBiome(String path) {
        Optional<Holder.Reference<Biome>> own = this.biomes.get(ResourceKey.create(Registries.BIOME, DungeonWorld.id(path)));
        if (own.isPresent()) {
            return own.get();
        }
        return path.contains("ocean") ? this.ocean : this.choices.get(0);
    }

    @Override
    protected Codec<? extends BiomeSource> codec() {
        return CODEC;
    }

    @Override
    protected Stream<Holder<Biome>> collectPossibleBiomes() {
        return Stream.concat(this.choices.stream(), this.extras.get().biomes().stream());
    }

    @Override
    public Holder<Biome> getNoiseBiome(int x, int y, int z, Climate.Sampler sampler) {
        Holder<Biome> base = this.structureBiome(x, y, z, sampler);
        if (base == this.ocean) {
            return base;
        }
        Extras extra = this.extras.get();
        int slot = DungeonRegionLayout.extraSlot(x, z, extra.chancePercent(), extra.biomes().size());
        return slot < 0 ? base : extra.biomes().get(slot);
    }

    /**
     * The biome structures see at this position: the base biome, ignoring extra biomes. Keeps the
     * mod's own structures spawning in extra-biome regions and keeps overworld structures of other
     * mods (which list those biomes) out of the dungeon, as before.
     */
    public Holder<Biome> structureBiome(int x, int y, int z, Climate.Sampler sampler) {
        Holder<Biome> terrain = this.terrainBiomes.getNoiseBiome(x, y, z, sampler);
        if (path(terrain).contains("ocean")) {
            return this.ocean;
        }
        return this.landChoices.get(DungeonRegionLayout.regionIndex(x, z, this.landChoices.size()));
    }

    /** Whether the surface at this block column is ocean. */
    boolean isOcean(int blockX, int blockZ, Climate.Sampler sampler) {
        return this.structureBiome(blockX >> 2, 16, blockZ >> 2, sampler) == this.ocean;
    }

    private Extras resolveExtras() {
        Set<Holder<Biome>> found = new LinkedHashSet<>();
        int chance = DungeonSettings.EXTRA_BIOME_CHANCE.getDefault();
        List<?> raw = List.of();
        try {
            raw = DungeonSettings.EXTRA_BIOMES.get();
            chance = DungeonSettings.EXTRA_BIOME_CHANCE.get();
        } catch (IllegalStateException notLoaded) {
            LOGGER.warn("Dungeon World: config not loaded yet, using no extra biomes from config", notLoaded);
        }
        ExtraBiomeEntries.Parsed parsed = ExtraBiomeEntries.parse(raw);
        for (String bad : parsed.invalid()) {
            LOGGER.warn("Dungeon World: ignoring extraBiomes entry '{}': expected modid:biome or #modid:tag", bad);
        }
        for (ExtraBiomeEntries.Entry entry : parsed.entries()) {
            ResourceLocation id = new ResourceLocation(entry.namespace(), entry.path());
            if (entry.tag()) {
                Optional<HolderSet.Named<Biome>> tag = this.biomes.get(TagKey.create(Registries.BIOME, id));
                if (tag.isEmpty() || tag.get().size() == 0) {
                    LOGGER.warn("Dungeon World: extra biome tag {} is empty or unknown (is its mod installed?), skipping", entry);
                } else {
                    tag.get().forEach(found::add);
                }
            } else {
                Optional<Holder.Reference<Biome>> biome = this.biomes.get(ResourceKey.create(Registries.BIOME, id));
                if (biome.isEmpty()) {
                    LOGGER.warn("Dungeon World: extra biome {} is not registered (is its mod installed?), skipping", entry);
                } else {
                    found.add(biome.get());
                }
            }
        }
        this.extraTag.ifPresent(tag -> tag.forEach(found::add));
        // The dimension's own biomes are already in the base layout.
        List<Holder<Biome>> list = new ArrayList<>(found.stream().filter(b -> b.unwrapKey().map(k -> !k.location().getNamespace().equals(DungeonWorld.ID)).orElse(false)).toList());
        list = this.dropFeatureOrderConflicts(list);
        if (list.isEmpty()) {
            LOGGER.info("Dungeon World: no extra biomes configured, using the built-in dungeon biomes");
        } else {
            LOGGER.info("Dungeon World: mixing {} extra biome(s) into {}% of dungeon land regions: {}", list.size(), chance, list.stream().map(b -> b.unwrapKey().map(k -> k.location().toString()).orElse("?")).toList());
        }
        return new Extras(List.copyOf(list), chance);
    }

    /**
     * Minecraft crashes with "Feature order cycle found" when two biomes of one dimension list the
     * same features in a different order, which happens between biome mods. Leave out the extra
     * biomes that would do that.
     */
    private List<Holder<Biome>> dropFeatureOrderConflicts(List<Holder<Biome>> extra) {
        if (extra.isEmpty() || sortable(Stream.concat(this.choices.stream(), extra.stream()).toList())) {
            return extra;
        }
        List<Holder<Biome>> accepted = new ArrayList<>(this.choices);
        for (Holder<Biome> biome : extra) {
            accepted.add(biome);
            if (!sortable(accepted)) {
                accepted.remove(accepted.size() - 1);
                LOGGER.warn("Dungeon World: skipping extra biome {}: it orders its features differently from another dungeon biome, which would crash world generation", biome.unwrapKey().map(key -> key.location().toString()).orElse("?"));
            }
        }
        return new ArrayList<>(accepted.subList(this.choices.size(), accepted.size()));
    }

    private static boolean sortable(List<Holder<Biome>> biomes) {
        try {
            FeatureSorter.buildFeaturesPerStep(biomes, biome -> biome.value().getGenerationSettings().features(), false);
            return true;
        } catch (IllegalStateException cycle) {
            return false;
        }
    }

    private static String path(Holder<Biome> biome) {
        return biome.unwrapKey().orElseThrow().location().getPath();
    }

    private static boolean terrainBound(String name) {
        return name.contains("ocean") || name.contains("river") || name.contains("beach") || name.equals("lush_caves") || name.equals("dripstone_caves") || name.equals("deep_dark");
    }
}
