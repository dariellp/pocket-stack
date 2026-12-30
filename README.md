<img src="docs/pocket-stack-logo.png" width="96" alt="Pocket Stack logo">

# Pocket Stack

Quick-stack matching loot into nearby storage with one key. Protect the stacks you want to keep. A client-side mod for Minecraft Java Edition in Survival and Creative.

**1.3.1 · Deep Freeze compatibility** — [CurseForge](https://www.curseforge.com/minecraft/mc-mods/pocket-stack) · [Modrinth](https://modrinth.com/mod/pocket-stack) · [What's new](publishing/1.3.1/changelog.md)

## Keep 32 cobblestone. Put the other 96 away.

Back from the mines? Press **K** near your storage to send matching items to nearby **chests, double chests and barrels** without opening your inventory. Pocket Stack follows the system you already use. Leave a sample of each item where it belongs. Empty chests stay empty, and anything without a match stays with you.

**Before** · Need a few blocks for your next trip? **Alt + left-click** one stack to mark it in gold. Here, just one of the three cobblestone stacks is a favorite.

![Survival inventory with three stacks of cobblestone, one marked in gold, and the Stack button](docs/1.3.0/before.png)

**After one quick stack** · In this storage room, 477 items went into three barrels. The 32 favorite blocks and six diamonds stayed put, ready for the next trip.

![The same inventory after storing 477 items, with favorites and hotbar intact](docs/1.3.0/stored.png)

## Take what you need

- **Split a favorite** to share a few items. In 1.3.0 the original stack keeps its gold border and the pieces you take out are free to give away. In 1.2.0 both halves stayed marked.
- **Double-click an ordinary stack** to gather matching items without touching your favorites.
- **Move favorites** between your inventory, hotbar and offhand. Shift-click between your inventory and hotbar when there's an empty slot. Alt + left-click again to remove the mark.
- **Guard against accidental drops.** Drop protection blocks Q, Ctrl+Q, tossing favorites outside the inventory and Creative trash. You can still use or craft with the items, and death drops still apply.

## Keep a chest off limits

Saving supplies for a build? Aim at the chest or barrel, open **F8 → Stacking** and choose **Exclude storage**. A small red minus beside your crosshair shows which container Pocket Stack will skip. Choose **Include storage** to use it again. Both halves of a double chest share the setting.

![A red outline and a small minus beside the crosshair identify an excluded barrel](docs/1.3.0/excluded.png)

Exclusions are saved by location for each player, world or server, and dimension. A replacement chest in the same spot can inherit the exclusion.

## Play your way

- **K** quick-stacks while you play. Prefer a button? Click **Stack** in your inventory. In Creative, use the player inventory tab.
- **F8** opens settings. Include your hotbar (off by default), move the button or adjust messages, particles, the aim icon and the amethyst chime. Fabric players can also use Mod Menu.
- **Single-player** checks loaded storage up to 12 blocks away by default. Choose a range from 2 to 24 blocks.
- **Multiplayer** needs only the client mod. Your inventory may close as Pocket Stack opens visible containers one at a time within normal reach. The server decides what you can access. The range slider only affects single-player. Follow your server's rules.

On servers, **Sent** is an estimate. Sneak to stop further moves. Items already sent can still transfer. Protected storage, custom menus and other inventory mods can affect stacking.

[See which barrels received items](docs/1.3.0/storage.png) · [View stacking settings](docs/1.3.0/stacking.png)

## Help shape the next update

After your next mining trip, press **K** near your storage. Did everything land where you expected? [Tell us what worked or what surprised you](https://github.com/dariellp/pocket-stack/issues/new?template=player_feedback.md). A sentence or two is enough.

[Report a bug](https://github.com/dariellp/pocket-stack/issues/new?template=bug_report.md) if something went wrong. GitHub posts are public. Remove player names, server addresses and personal details from screenshots and logs.

Prefer to answer privately? [Take the short Pocket Stack survey](https://docs.google.com/forms/d/e/1FAIpQLScnuOpSsASv8GC8MQ758vq5x7uqMi3hP68xTsQYtoY8xE6Asg/viewform). All questions are optional and the survey doesn't collect email addresses.

## Compatibility

| Minecraft Java | Fabric | Forge | NeoForge |
| --- | --- | --- | --- |
| 26.4.1 | 0.20.1 | 68.0.4 | 26.4.1.7-beta |
| 26.4 | 0.20.1 | 67.0.8 | 26.4.0.34-beta |
| 26.3 | 0.20.1 | 66.1.13 | 26.3.0.119 |
| 1.21.11 | 0.19.5 | 61.2.6 | 21.11.48 |
| 1.21.1 | 0.19.5 | 52.1.0 | 21.1.251 |
| 1.20.1 | 0.19.5 | 47.4.32 | 47.1.106 (Forge file) |

Use Pocket Stack 1.3.1 for 26.4 or 26.4.1 and 1.3.0 for the older versions above. Check the [test log](docs/TESTING.md) before installing. Match the complete version string. Each game version needs its own JAR.

**Updating from 1.2.0** — Keep only the matching client JAR active. Recognized settings are imported if the new config is absent. Check your favorites after updating. No server installation is required.

**AI disclosure** — The project owner directs development and playtests the mod. Generative AI wrote most of the code, test tools and project text. No AI runs during gameplay.

## Project

- [Project overview](docs/PROJECT_CONTEXT.md) covers goals, ports and [current status](docs/DEVELOPMENT_STATUS.md).
- [Player guide](docs/FEATURES.md) covers controls, favorites, storage and exceptions.
- [Architecture](docs/ARCHITECTURE.md) explains the implementation. [Development history](docs/DEVELOPMENT.md) covers early fixes.
- [Build](docs/BUILDING.md) and [testing](docs/TESTING.md) cover requirements, commands and known gaps.
- [Release process](docs/RELEASING.md) covers GitHub, CurseForge and Modrinth.
- [Browse existing reports and suggestions](https://github.com/dariellp/pocket-stack/issues).

[All rights reserved](LICENSE.md). Independent Minecraft community mod.
