# Geotagged Screenshots Modern

Originally created by **[CCr4ft3r](https://github.com/CCr4ft3r/geotagged-screenshots)**. This is a **modernized fork maintained by [ludwici](https://github.com/ludwici)**, focused on supporting newer Minecraft versions and keeping the mod compatible with current releases.

![versions](https://cf.way2muchnoise.eu/versions/1787408.svg)

![neoforge](https://github.com/thomasglasser/thomasglasser/blob/main/files/badges/cozy/supported/neoforge_64h.png?raw=true) ![fabric](https://cdn.jsdelivr.net/npm/@intergrav/devins-badges@3/assets/cozy/supported/fabric_64h.png)

[![patreon-singular](https://cdn.jsdelivr.net/npm/@intergrav/devins-badges@3/assets/cozy/donate/patreon-singular_64h.png)](https://www.patreon.com/ludwici) [![kofi-singular](https://cdn.jsdelivr.net/npm/@intergrav/devins-badges@3/assets/cozy/donate/kofi-singular-alt_64h.png)](https://ko-fi.com/ludwici)

## About

Minecraft usually saves screenshots as files without an easy way to find the location where they were taken. Geotagged Screenshots links your screenshots to their locations in **JourneyMap**, **Xaero's World Map / Minimap**, **Diorama** and **FTB Chunks**, letting you revisit memorable places. All map integrations are optional: screenshots are still saved when no supported map mod is installed.

![Screenshot preview](https://i.imgur.com/KabmXSc.png)

## Features

- Save screenshots in PNG or JPEG format.
- Temporarily hide the HUD when taking screenshots and restore your previous F1 state.
- Automatically create screenshot waypoints in Xaero's maps when both Xaero's Minimap and World Map are installed.
- Display screenshot thumbnails on Xaero's maps, JourneyMap, Diorama and FTB Chunks.
- Open full-size screenshots by left-clicking a thumbnail on the full-screen map.
- Persist screenshot positions and dimensions so JourneyMap, Diorama and FTB Chunks markers are restored after reconnecting.
- Regenerate missing thumbnails from the original screenshots.
- Customize waypoint sets and screenshot-related chat notifications.

## Configuration

Settings are stored in the Minecraft `config` directory in `geotagged_screenshots_modern-client.toml` (NeoForge) or `geotagged_screenshots_modern-client.json` (Fabric).

## FAQ

**I can't see my screenshots on the world map. What should I check?**

Install JourneyMap, FTB Chunks, Diorama (0.12.0 or newer), or both Xaero's Minimap and Xaero's World Map. In Diorama, enable Geotagged Screenshots Modern in the Addons settings. Screenshot previews and clicking use the map's rendering hooks; if those hooks change in a newer Diorama release, the API markers remain available. With Xaero, ensure screenshot waypoints are enabled and select the configured screenshot waypoint set. JourneyMap, Diorama and FTB Chunks markers are rebuilt from the screenshot location index in `screenshots/geotagged_locations/`. Existing Xaero screenshot waypoints are imported into that index when Xaero is loaded. FTB Chunks screenshots are temporary map icons supplied by its client API, not saved as FTB waypoints.

**Can I include Geotagged Screenshots in my modpack?**

Yes. Please follow the project's LGPL-3.0 license and retain the applicable copyright notices.

**Where can I report a bug or request a feature?**

Use the [GitHub issue tracker](https://github.com/ludwici/geotagged-screenshots-modern/issues).

## Links

[GitHub repository](https://github.com/ludwici/geotagged-screenshots-modern) · [Issues and feature requests](https://github.com/ludwici/geotagged-screenshots-modern/issues) · [Original mod](https://github.com/CCr4ft3r/geotagged-screenshots)

## My modpacks:

[![cobblewatch](https://i.postimg.cc/kg0VTRKw/Untitled-125.jpg)](https://www.curseforge.com/minecraft/modpacks/cobblewatch)

## Check my other mods:

[![carpet-variants](https://i.imgur.com/G1XpmL4.png)](https://www.curseforge.com/minecraft/mc-mods/carpet-variants) [![copper-deco](https://i.postimg.cc/8c2kJqYK/copperdeco125.png)](https://www.curseforge.com/minecraft/mc-mods/copper-deco) [![mob-loot-variants](https://i.imgur.com/n1X16BM.png)](https://www.curseforge.com/minecraft/mc-mods/mob-loot-variants) [![better-block-sounds-fork](https://i.imgur.com/epM9STT.png)](https://www.curseforge.com/minecraft/mc-mods/better-block-sounds-fork) [![slime-overhaul](https://i.postimg.cc/7LPXcWkr/so-logo-mini.png)](https://www.curseforge.com/minecraft/mc-mods/slime-overhaul) [![polyglot](https://i.postimg.cc/d3RCh0RZ/polyglot-mini.jpg)](https://www.curseforge.com/minecraft/mc-mods/polyglot) [![weapon-mastery](https://i.postimg.cc/C1fM4HHC/WM125.jpg)](https://www.curseforge.com/hytale/mods/weapon-mastery) [![bigwater](https://i.postimg.cc/NMB0gG5S/icon.png)](https://www.curseforge.com/minecraft/mc-mods/big-water) [![tooltipfixmodern](https://i.postimg.cc/6qSwj7h9/637375641204961499.jpg)](https://www.curseforge.com/minecraft/mc-mods/tooltipfix-modern) [![cobblemon-raid-den-icons](https://i.postimg.cc/fywpGqft/cri.png)](https://www.curseforge.com/minecraft/mc-mods/cobblemon-raid-den-icons) [![cobblemon-pokedex-network](https://i.postimg.cc/pLhfzVGZ/cpn.png)](https://www.curseforge.com/minecraft/mc-mods/cobblemon-pokedex-network) [![cobblemon-streamer-mode](https://i.postimg.cc/8zX55R0Q/csm.png)](https://www.curseforge.com/minecraft/mc-mods/cobblemon-streamer-mode)
