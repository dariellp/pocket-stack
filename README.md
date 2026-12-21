<img src="publishing/pocket-stack.png" width="100" alt="Pocket Stack icon">

# Pocket Stack

Return from a mining trip, press **K**, and put away the items that already have a home. Mark the blocks, tools or supplies you want to keep with **Alt + left-click**. Pocket Stack is a client-side Minecraft Java mod for Survival and Creative.

![Stack button and gold favorite markers in Creative](docs/creative.png)

## Play

1. Install the **one** JAR for your Minecraft version and loader in that profile's `mods` folder. Remove the older Pocket Stack JAR first. The mod is standalone. Disable other quick-stack mods if they duplicate controls.
2. Put one sample item in each destination chest or barrel. Empty containers are skipped. A custom-named stack stays separate from ordinary items.
3. Press **K** while playing or click **Stack** in your inventory. In Creative, choose the chest tab at the lower right.
4. Hold **Alt** and left-click a player slot to toggle its gold marker. Release Alt to pick up and move a favorite normally. Splitting it protects both halves. Drop protection blocks Q, Ctrl+Q and outside drops, and guards the Creative trash slot.
5. Press **F8** in gameplay for range, hotbar inclusion, button position, messages and feature switches. Hotbar stacking defaults to off. Rebind K and F8 in Minecraft Controls.

![Settings for range, hotbar and protection](docs/settings.png)

## Compatibility

| Minecraft Java | Fabric | Forge | NeoForge |
| --- | --- | --- | --- |
| 26.3 | 0.20.1 | 66.1.13 | 26.3.0.119 |
| 1.21.11 | 0.19.5 | 61.2.6 | 21.11.48 |
| 1.21.1 | 0.19.5 | 52.1.0 | 21.1.251 |
| 1.20.1 | 0.19.5 | 47.4.32 | 47.1.106 (Forge file) |

These are test configurations. Check the [test log](docs/TESTING.md) before installing. Match the complete version string. 1.21.1 and 1.21.11 use different JARs.

**Single-player.** The integrated server checks loaded storage within 2–24 blocks, default 12. It fills matching partial stacks before using free space. The inventory can stay open.

**Multiplayer.** Only the client needs the mod. It closes the inventory to interact with visible chests and barrels within normal reach. The server controls access and may restrict automation. Follow its rules. The range slider cannot extend server reach.

**Protection limits.** Marking helps prevent accidental drops and quick stacking. It cannot prevent death drops, crafting, consumption, commands or changes made by other mods. Shift-transfer or offhand swaps may require unmarking. Check the gold marker after another mod rearranges items.

## Project

- [How it was made](docs/DEVELOPMENT.md) covers the original goal, architecture, ports and fixes.
- [Build and test](docs/TESTING.md) lists supported toolchains and test boundaries.
- [Release process](docs/RELEASING.md) explains GitHub and CurseForge.
- [Report a problem](https://github.com/dariellp/pocket-stack/issues) with your game version, loader, mode, hotbar setting, expected result and steps. Remove identifying details from screenshots and logs.

[All rights reserved](LICENSE.md). Independent Minecraft community mod.
