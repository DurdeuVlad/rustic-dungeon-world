package com.dwurdy.dungeonworld;

import java.util.Set;
import net.minecraft.advancements.critereon.LocationPredicate;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.entries.TagEntry;
import net.minecraft.world.level.storage.loot.predicates.LocationCheck;
import net.minecraft.world.level.storage.loot.predicates.LootItemRandomChanceCondition;
import net.minecraft.world.level.storage.loot.providers.number.ConstantValue;
import net.neoforged.neoforge.event.LootTableLoadEvent;

/** Adds relics of the RPG Series mods to dungeon chests. */
public final class DungeonRelicLoot {
    private static final Set<String> STRUCTURE_MODS = Set.of("dungeons_arise", "block_factorys_bosses");
    private static final Set<String> BORN_IN_CHAOS_CHESTS = Set.of("chests/basic_chest", "chests/chest_level_1", "chests/chest_level_2", "chests/chest_level_3", "chests/farm_drop", "chests/firewell_d", "chests/shater");

    private DungeonRelicLoot() {
    }

    static boolean target(ResourceLocation id) {
        return STRUCTURE_MODS.contains(id.getNamespace()) && id.getPath().startsWith("chests/")
            || id.getNamespace().equals("minecraft") && BORN_IN_CHAOS_CHESTS.contains(id.getPath());
    }

    static void load(LootTableLoadEvent event) {
        if (!target(event.getName()) || !DungeonSettings.RELICS.get()) {
            return;
        }
        for (int tier = 1; tier <= DungeonSettings.RELIC_PERCENT.size(); ++tier) {
            float chance = (float) (DungeonSettings.RELIC_PERCENT.get(tier - 1).get() / 100.0);
            event.getTable().addPool(LootPool.lootPool()
                .name("dungeonworld_relic_tier_" + tier)
                .setRolls(ConstantValue.exactly(1.0f))
                .add(TagEntry.expandTag(TagKey.create(Registries.ITEM, ResourceLocation.parse("rpg_series:loot_tier/tier_" + tier + "_relics"))))
                .when(LocationCheck.checkLocation(LocationPredicate.Builder.location().setDimension(DungeonWorld.DIMENSION)))
                .when(LootItemRandomChanceCondition.randomChance(chance))
                .build());
        }
    }
}
