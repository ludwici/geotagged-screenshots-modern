# Geotagged Screenshots Modern

[Download on CurseForge](https://www.curseforge.com/minecraft/mc-mods/geotagged-screenshots-modern)

A modernized fork of [CCr4ft3r's Geotagged Screenshots](https://github.com/CCr4ft3r/geotagged-screenshots), maintained by ludwici for newer Minecraft releases.

Minecraft normally saves screenshots without an easy way to find where you took them. This mod connects screenshots to waypoints in **Xaero's World Map**, **Xaero's Minimap**, or **JourneyMap** so you can revisit those locations.

![Screenshot preview](https://i.imgur.com/KabmXSc.png)

### Features

- Save screenshots as PNG or JPEG.
- Temporarily hide the HUD when taking a screenshot and restore its previous F1 state afterward.
- Automatically create waypoints and show screenshot thumbnails on the map.
- Open full-size screenshots by clicking their waypoints on the world map.
- Regenerate missing thumbnails from the original screenshots.

### Configuration

Settings are in the Minecraft `config` directory: `geotagged_screenshots-client.toml` (NeoForge) or `geotagged_screenshots-client.json` (Fabric).

If screenshots don't appear in Xaero's map, enable screenshot waypoints and select the **Geotagged Screenshots** waypoint set. Modpacks may include the mod under the LGPL-3.0 license with applicable copyright notices intact. Report bugs and requests in [GitHub Issues](https://github.com/ludwici/geotagged-screenshots-modern/issues).

### How it works

Each newly created screenshot records a screenshot ID, a world ID, the player's coordinates, and the dimension. The mod creates separate thumbnails with the same metadata and loads the full screenshot only when you open it. Removing the associated waypoint hides the screenshot from the map.
