<img src="publishing/pocket-stack.png" width="100" alt="Pocket Stack icon">

# Pocket Stack

Return from a mining trip, press **K**, and put away the items that already have a home. Mark the blocks, tools or supplies you want to keep with **Alt + left-click**. Pocket Stack is a client-side Minecraft Java mod for Survival and Creative.

**1.3.0 · Favorites and Storage** — [CurseForge](https://www.curseforge.com/minecraft/mc-mods/pocket-stack) · [Modrinth](https://modrinth.com/mod/pocket-stack) · [What's new](publishing/1.3.0/changelog.md)

## Quick start

1. Put a sample of each item in a chest or barrel.
2. Press **K** while playing, or click **Stack** in your inventory. In Creative, use the player inventory tab.
3. **Alt + left-click** an item to mark it with a gold border. Repeat to unmark it.
4. Press **F8** to adjust stacking, favorites, notifications and the inventory button. Fabric players can also open settings from Mod Menu.

## Keep what you need

Favorites stay out of quick stack, including items in your offhand. With drop protection enabled, Pocket Stack guards against Q, Ctrl+Q, throwing items outside the inventory and Creative trash.

Move a favorite normally or Shift-click it between your backpack and hotbar. It needs an empty destination slot. Split a favorite and only the original portion keeps its mark. Double-click an ordinary stack to gather matching items while leaving favorites alone.

Hotbar stacking starts off. Turn it on if you want unmarked hotbar items included. Favorites cannot prevent item use, death drops, crafting, commands or inventory changes made by other mods.

## Choose which chests to use

Aim at a chest or barrel, open **F8 → Stacking**, and select **Exclude storage**. Repeat with **Include storage** to use it again. Both halves of a double chest share the setting. Exclusions are saved by location for that world or server, player and dimension. Replacing a chest in the same spot can keep the exclusion.

A brief red outline means excluded. Green means included again. When you aim at excluded storage, a tiny chest with a red minus appears beside the crosshair. In **F8 → Feedback**, choose Detailed, Minimal or Off, adjust the amethyst chime, and control particles and the Aim icon. Minecraft's particle and sound settings still apply.

## Compatibility

| Minecraft Java | Fabric | Forge | NeoForge |
| --- | --- | --- | --- |
| 26.3 | 0.20.1 | 66.1.13 | 26.3.0.119 |
| 1.21.11 | 0.19.5 | 61.2.6 | 21.11.48 |
| 1.21.1 | 0.19.5 | 52.1.0 | 21.1.251 |
| 1.20.1 | 0.19.5 | 47.4.32 | 47.1.106 (Forge file) |

These are test configurations. Check the [test log](docs/TESTING.md) before installing. Match the complete version string. 1.21.1 and 1.21.11 use different JARs.

**Single-player** — The integrated server checks loaded storage within 2–24 blocks, default 12. It fills matching partial stacks before using free space. The inventory can stay open.

**Multiplayer** — Only the client needs the mod. It closes the inventory to interact with visible chests and barrels within normal reach. The server controls access and may restrict automation. Follow its rules. The range slider cannot extend server reach.

**Updating from 1.2.0** — Keep only the matching client JAR active. Recognized settings are imported if the new config is absent. Check your favorites after updating. No server installation is required.

**AI disclosure** — The project owner directs development and playtests the mod. Generative AI wrote most of the code, test tools and project text. No AI runs during gameplay.

## Project

- [How it was made](docs/DEVELOPMENT.md) covers the original goal, architecture, ports and fixes.
- [Build and test](docs/TESTING.md) lists supported toolchains and test boundaries.
- [Release process](docs/RELEASING.md) covers GitHub, CurseForge and Modrinth.
- [Report a problem](https://github.com/dariellp/pocket-stack/issues) with your game version, loader, mode, hotbar setting, expected result and steps. Remove identifying details from screenshots and logs.

[All rights reserved](LICENSE.md). Independent Minecraft community mod.
