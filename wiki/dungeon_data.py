"""Everything the wiki takes from Dungeon World itself.

Dungeons, monsters and settings come from the newest released version (the git
tag). Set WIKI_REF to build another version.
"""
import html
import json
import re
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).parent / "shell"))
from base import Base  # noqa: E402

E = html.escape
DATA = "src/main/resources/data/dungeonworld/"
MODS = {"dungeons_arise": "When Dungeons Arise", "born_in_chaos_v1": "Born in Chaos",
        "block_factorys_bosses": "Bosses' Rise"}
# Names that are not simply the id with spaces
NAMES = {"keep_kayra": "Keep Kayra", "kisegi_sanctuary": "Kisegi Sanctuary", "shiraz_palace": "Shiraz Palace"}
# Settings whose text in the README only makes sense next to the row above it
TEXT = {
    "deathCooldownPercent": "share of the cooldown charged after dying in the dungeon; 200 doubles the wait",
    "leaveCooldownPercent": "share of the cooldown charged after leaving early, also when a teleport of another mod took the player out",
    "timeoutCooldownPercent": "share of the cooldown charged when the time runs out",
    "runSeconds": "length of an expedition, in seconds",
    "cooldownSeconds": "wait before the next expedition, in seconds",
    "mobs.nearbyTaggedMobLimit": "most of these monsters around one spot",
    "mobs.nearbyBlocks": "how far \"around one spot\" reaches, in blocks",
    "commands.onStart": "commands the server runs when an expedition starts",
    "commands.onExtract": "commands after extracting, for example `give %player% minecraft:diamond 2`",
    "commands.onDeath": "commands after dying in the dungeon",
    "commands.onTimeout": "commands when the time ran out",
    "commands.onLeave": "commands after leaving early",
    "biomes.extraBiomes": "biomes of other mods for the dungeon, see [Add your own biomes](../packs/biomes.md)",
    "biomes.extraBiomeChance": "percent of the land regions that use one of them",
}
GROUPS = ("blocks", "players", "mobs", "relics", "sky", "structures", "commands", "biomes")


def plain(markdown, link=None):
    text = E(markdown, quote=False)
    text = re.sub(r"\[([^\]]+)\]\(([^)]+)\)", lambda m: f'<a href="{m[2].replace(".md", "/").replace("../", "../../")}">{m[1]}</a>', text)
    return re.sub(r"`([^`]+)`", r"<code>\1</code>", text)


class Wiki(Base):
    ARCHIVE = ["README.md", DATA + "worldgen/structure_set", DATA + "neoforge/biome_modifier"]
    LOGO = "src/main/resources/dungeonworld_logo.png"

    def __init__(self, root):
        super().__init__(root)
        self.settings = {}
        section = ""
        for line in self.tree["README.md"].decode("utf-8").splitlines():
            if line.startswith("#"):
                section = line
            row = re.match(r"\| `([^`]+)` \| (.+?) \| (.+?) \|$", line)
            if not row or "config/dungeonworld-" not in section:
                continue
            key, default, text = row.groups()
            if "reset" in section:
                group, key = "reset", "reset." + key
            else:
                group = key.split(".")[0] if "." in key else "expedition"
            if group not in GROUPS + ("reset", "expedition"):
                raise SystemExit(f"dungeon_data.py: put the settings group '{group}' on docs/servers/settings.md")
            self.settings.setdefault(group, []).append((key, default, TEXT.get(key, text)))
        self.used = set()

    def json(self, path):
        return json.loads(self.tree[DATA + path])

    def dungeons(self, mod):
        out = []
        sets = ["dungeon_mix", "block_factorys_bosses"]
        for s in sets:
            for entry in self.json(f"worldgen/structure_set/{s}.json")["structures"]:
                name = entry["structure"].split(":")[1]
                if name.startswith(mod):
                    out.append((name.removeprefix(mod).strip("_"), entry["weight"]))
        return out

    # ---- macros --------------------------------------------------------

    def m_dungeon_count(self, link, mod):
        return str(len(self.dungeons(mod)))

    def m_dungeons(self, link, mod):
        names, graves = [], 0
        for name, _ in self.dungeons(mod):
            if name.startswith("grave"):
                graves += 1
                continue
            names.append(NAMES.get(name, name.replace("_", " ").capitalize()))
        if graves:
            names.append(f"{graves} graves, each with a name on it")
        return '<ul class="names">' + "".join(f"<li>{E(n)}</li>" for n in names) + "</ul>"

    def m_monsters(self, link, which):
        rows = []
        spawners = self.json(f"neoforge/biome_modifier/{which}_monsters.json")["spawners"]
        total = sum(s["weight"] for s in spawners)
        if which == "born_in_chaos":
            names = [s["type"].split(":")[1].replace("_", " ").capitalize() for s in spawners]
            return '<ul class="names">' + "".join(f"<li>{E(n)}</li>" for n in names) + "</ul>"
        for s in sorted(spawners, key=lambda s: -s["weight"]):
            many = f"{s['minCount']} to {s['maxCount']}" if s["maxCount"] > s["minCount"] else str(s["maxCount"])
            rows.append(f"<tr><td>{s['type'].split(':')[1].replace('_', ' ').capitalize()}</td><td>{many}</td>"
                        f"<td>{round(100 * s['weight'] / total)}%</td></tr>")
        return ("<table><thead><tr><th>Monster</th><th>Together</th><th>Share</th></tr></thead>"
                f"<tbody>{''.join(rows)}</tbody></table>")

    def m_settings(self, link, group):
        return "\n".join(
            f'<div class="setting"><h3 id="{re.sub("[^a-z0-9]+", "-", key.lower()).strip("-")}">{plain(key)}</h3>'
            f'<p>{plain(text[0].upper() + text[1:])}</p><p class="meta">Default: {plain(default)}</p></div>'
            for key, default, text in self.settings[group])
