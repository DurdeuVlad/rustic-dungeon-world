import sys; sys.path[:0]=['/tmp/promo/lib','/tmp/promo/dungeonworld']
from render import *; from brand import BRAND
R='/home/user/rustic-dungeon-world/docs/promo/capture/raw/'
F=lambda *a,**k: feature_card(BRAND,*a,**k)
HERO=R+'dw_13_dragon_tower_b.png'
BIG=" .bt{font-size:46px} .bd{font-size:32px;margin-top:14px}"
def boxes(items,cols=2,rows=2):
    b="".join(f'<div class="box"><div class="bt">{a}</div><div class="bd">{c}</div></div>' for a,c in items)
    return f'<div class="grid" style="grid-template-columns:repeat({cols},1fr);grid-template-rows:repeat({rows},1fr)">{b}</div>'

loop=info_card(BRAND,"The expedition loop","Enter, loot, get out in time",
  boxes([("1. Step through the portal","Operators place crying-obsidian portals in the overworld. Walking in starts your run."),
         ("2. One hour on the clock","Real time, and it keeps running while you are offline. A HUD shows what is left."),
         ("3. Reach an extraction zone","Stand on the pad for 60 seconds to get out with what you found."),
         ("4. Four hours to recover","Finish, run out of time, leave or die: the portal waits before your next run.")]),BIG)
reset=info_card(BRAND,"Fresh every week","A dungeon that resets itself",
  boxes([("Weekly wipe","Terrain, loot, items and corpses reset on a schedule. Default: Monday 05:00, Europe/Bucharest."),
         ("Players come home","Everyone inside is returned to their entrance portal, with 5 and 1 minute warnings."),
         ("Survives restarts","The schedule runs on wall-clock time, so a crash or restart never skips a reset."),
         ("Short days, long nights","5 minutes of daylight, 30 minutes of night. Born in Chaos undead don't burn.")]),BIG)
admin=info_card(BRAND,"For server owners","Built to run unattended",
  boxes([("Protected world","Non-operators are in adventure mode. Blocks and explosions can't scar the dimension. Ladders and scaffolding still place."),
         ("Spawn caps","Spawns from the dimension's spawn rules are capped at 120 in total and 40 near any player."),
         ("Admin commands","portal, list, end, resetcooldown, repair, reset now and a lag-free nearest extraction search."),
         ("Tunable","Run length (default 1 hour) and cooldown (default 4 hours) are config values. Relic loot tiers if RPG Series is installed.")]),BIG)

cards=[
 ('01-title',title_card(BRAND,HERO)),
 ('02-portal',F(R+'dw_01_portal_b.png',"A portal to the dungeon world","Operators build crying-obsidian portals in the overworld with one command. Players walk in to start an expedition.")),
 ('03-enter',F(R+'dw_03_enter.png',"One hour on the clock","Your expedition starts the moment you arrive. The timer counts real time and keeps running while you are offline.",zoom=1.15,focus="20% 90%")),
 ('04-world',F(R+'dw_05_vista_a.png',"A whole dimension of its own","Overworld-style terrain from 58 dedicated biomes, from crimson forests to deserts and basalt deltas, under an orange sky.")),
 ('05-nest',F(R+'dw_08_mechanical_nest_a.png',"40 When Dungeons Arise structures","The Mechanical Nest, Keep Kayra, Illager Fort, Coliseum, Thornborn Towers and more, with a dungeon roughly every 24 chunks.",zoom=1.25,focus="25% 40%")),
 ('06-coliseum',F(R+'dw_09_coliseum.png',"Coliseum","Every When Dungeons Arise structure is in the pool. No vanilla structures dilute it.")),
 ('07-thornborn',F(R+'dw_11_thornborn_towers.png',"Thornborn Towers","Terrain features like basalt columns are kept out of structure footprints, so big dungeons generate whole.")),
 ('08-airship',F(R+'dw_10_heavenly_conqueror_a.png',"Heavenly Conqueror","Sky structures too: airships and the Mechanical Nest hang over the landscape.")),
 ('09-fort',F(R+'dw_07_illager_fort_b.png',"Illager Fort","Illager forts, bandit villages and corsair ships wait in the crimson forests.")),
 ('10-bosses',F(R+'dw_13_dragon_tower_a.png',"Bosses' Rise towers","With Bosses' Rise installed, its Dragon Tower, Yeti Hideout, Kraken Ship, Sandworm Nest and Underworld Arena join the world.")),
 ('11-chaos',F(R+'dw_14_dark_tower.png',"Born in Chaos","With Born in Chaos installed, 31 of its structures join in: dark towers, graves, clown caravans and the Infernal Pumpkin.")),
 ('12-fight',F(R+'dw_16_mobs.png',"Everything inside wants you dead","Survival rules, structure mobs and a clock. Plan your route before the timer runs out.")),
 ('13-zone',F(R+'dw_17_extraction_zone_fixed.png',"Find an extraction zone","Glowing pads appear about once per 64 chunks. They are the way out with your loot; dying or running out of time also ends the run.",zoom=1.15,focus="45% 55%")),
 ('14-extracting',F(R+'dw_18_extracting.png',"Hold the zone for 60 seconds","Stand inside the marked area while the countdown runs. Step off and it starts over.",zoom=1.2,focus="50% 85%")),
 ('15-cooldown',F(R+'dw_20_cooldown_b.png',"Back home, then a cooldown","Extraction returns you to your own portal. The next run opens four hours later.",zoom=1.1,focus="50% 60%")),
 ('16-loop',loop),
 ('17-reset',reset),
 ('18-admin',admin),
]
O2='/tmp/promo/dungeonworld/gallery/'
import shutil; shutil.rmtree(O2,ignore_errors=True)
J=[(*c,O2+f'gallery-{k}.png') for k,c in cards]
B2=dict(BRAND,tagline='One hour. One shared dungeon world. Get out before the clock runs out.',chips=["NeoForge 1.21.1","Forge 1.20.1","When Dungeons Arise"])
J.append((*header_banner(B2,HERO),O2+'banner.png'))
render_all(J)
