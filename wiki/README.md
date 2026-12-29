# The Dungeon World wiki

Made for <https://durdeuvlad.github.io/rustic-dungeon-world/>. A push to `master` that touches the wiki, or a new
release, builds and publishes it (`.github/workflows/wiki.yml`). A pull request only builds it.

## Build it on your computer

```
pip install -r wiki/requirements.txt
cd wiki
mkdocs serve
```

Then open <http://127.0.0.1:8000/rustic-dungeon-world/>. You need the git tags: `git fetch --tags`.

The build stops on a dead link, a missing picture, a heading that does not exist, or an em dash.

## Where things are

| Path | What it is |
|---|---|
| `docs/` | the pages |
| `dungeon_data.py` | lists of dungeons and monsters, and all settings, read from the newest release |
| `content/pictures/` | pictures made in Blender (`.webp`, 1280 by 720) |
| `brand/`, `templates/` | the looks: burning sky, black towers, the timer of the game |
| `shell/` | search, menu, page layout, checks. The same in the wikis of all Dwurdy mods |

## It describes the released version

Dungeons, monsters and the settings come from the newest `vX.Y.Z` tag (Minecraft 1.21.1). A new setting in the table of
the main `README.md` appears by itself; a new group of settings stops the build until it has a place on
`docs/servers/settings.md`. The other pages are written by hand: read the changes and correct them at every release.
To preview the next version: `WIKI_REF=HEAD mkdocs serve`.
