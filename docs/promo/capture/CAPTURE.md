# Dungeon World capture notes (2026-12-21)

The raw shots in `raw/` were taken in a dev client (`runClient`, NeoForge 1.21.1) on Vlad's PC, with
When Dungeons Arise 2.1.68, Bosses' Rise 2.1.2, Born in Chaos 1.7.6 and GeckoLib 4.9.2 copied from his
Rustic Craft 2 testing instance. In Control was not loaded (it also needs Lost Cities and KubeJS).
The gallery cards in `../out/` are built from them by `../src/build.py`.

`dw_17_extraction_zone_fixed.png` was taken on the fix branch for PR #1; every other shot is from
master (1.1.0).

## Shots that could not be taken

- **Time expired:** no quick way to trigger it without editing the config.
- **Small Blimp:** could not be framed. **Yeti Hideout:** generated underwater. **Plague Asylum:**
  buried, by design. **Illager Galley:** buried in trees.
- **Survival protection:** untestable as an operator; only non-operators get adventure mode.

## Bugs and rough edges seen while capturing

1. **Extraction zones never work in 1.1.0.** `extraction_zone.nbt` names the block
   `rustic_dungeon_world:extraction_marker`, which no longer exists, so the pad gets a hole and
   nothing triggers. Fixed in PR #1 and verified in game.
2. `/dungeonworld nearest` prints y as 0, ignores a zone placed with `/place`, and returned a zone
   705 blocks away after announcing a 512-block search.
3. The HUD timer sits in the chat area, so chat lines cover "Dungeon time:", and the extraction
   action bar renders on top of the timer.
4. After returning to the overworld, the "Extracting: 1s" action bar stays on screen for a moment.
5. Extraction drops you inside or facing the portal frame instead of onto the apron.
6. Structure placement: Keep Kayra floats over low ground at a fixed y=54, the galley sits on land in
   a crimson forest, the Yeti Hideout is underwater, the Bandit Village sits on basalt pillars and
   the Clown Caravan platform floats.
7. Heavy fog and large ash particles wash out distant structures. The sky stays orange in daytime
   whatever `/time` says and turns dark red at night. Basalt deltas cover a lot of ground and biome
   borders are abrupt.
8. `/locate biome` can't find any dungeonworld biome.
9. Creating a world shows the Experimental Settings warning (the custom dimension).
10. Log: 425 ERROR lines, 397 of them "Block-attached entity at invalid position" during structure
    generation; also 13 "Failed to parse vibration listener for Sculk Sensor", 6 GeckoLib "Unable to
    parse animation: idle", missing advancements `dungeons_arise:find_thornborn_towers` and
    `dungeons_arise:find_fishing_hut`, warnings for unknown attributes `forge:entity_gravity` and
    `forge:step_height_addition`, and a missing In Control mixin class.
11. Every Java source still starts with a "Decompiled with CFR 0.152" header. The lang file only has
    the portal block name, so all chat strings are hard-coded English.
12. Many structures generate close together; natural Dragon Towers and forts appeared right next to
    placed ones.
