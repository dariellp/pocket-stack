# How Pocket Stack was made

These notes describe the original implementation through 1.2.0. For current behavior use [features](FEATURES.md) and [architecture](ARCHITECTURE.md).

## Starting point

The goal was Terraria-style quick stacking and favorites while keeping Minecraft's own inventory controls. Opening Minecraft's inventory interrupts movement. A gameplay shortcut solves the common “walk past storage and unload” case without changing how movement works while a screen is open.

The early review looked at Stack to Nearby Chests 0.5.10 as a behavior reference. An earlier experiment used an add-on. The maintained Pocket Stack implementation is standalone and has no dependency on that mod. This repository contains the Pocket Stack source and build tools. It excludes the reference JAR, decompiled materials, game libraries, player saves and early experiments.

## Implementation

The original target was Fabric 1.21.1. Tests used fresh worlds, followed by a separate copy of the Tensura Fabric profile with competing stacking functionality disabled. The original profile stayed separate. Later ports use fresh client directories.

- **Pocket** handles hotkeys and state. A request snapshots eligible player slots and respects the hotbar toggle. Favorites are skipped even with hotbar inclusion enabled.
- **Deposit** runs on the integrated server thread. It checks loaded chunks, storage access, blocked lids, both halves of double chests, stack components and available space. Rechecking the inventory protects against a slot changing while the request is queued.
- **Remote** uses ordinary client container interactions. It waits for menu contents, checks the menu, skips mismatches and closes the menu before moving on. This mode has no server plugin and cannot grant remote access.
- **Actions and the input mixins** handle marking, picking up, splitting, restoring and drawing. Marks are scoped by player and world or server, slot and item type. They are local to the client and do not change item metadata. Replacing an item with an identical type in a marked slot can inherit that mark.
- **Prefs and OptionsPage** store settings in the profile's `config/pocketstack.json` in 1.2.0. Version 1.3.0 uses `config/dariellp-pocket-stack.json` with a guarded legacy import. The Creative button is constrained to the free panel so it cannot cover a slot or tab.

## What testing changed

1. Hotbar handling became explicit. The main inventory has priority. The held stack can be included, and a favorite remains excluded.
2. Alt-click is handled before a normal pickup. The cursor state carries the favorite during a move. Outside clicks try to restore the origin or another free player slot.
3. Creative has its own click path and wrapper slots. The Creative hook resolves the real slot, handles the trash target and synchronizes normal moves. Server-side counts check whether the old slot actually emptied.
4. Minecraft 26.3 changed input constants, inventory actions, key registration and GUI drawing. The first Survival port accepted clicks on an invisible button. A screenshot exposed it. The fixed hook draws during the shared container content pass. Later runs check both images and item counts.
5. The older versions need their own runtime names and loader metadata. Fabric uses intermediary mappings on the older branches. Forge builds use the corresponding patched client and remap where needed. The 26.3 builds target the named Java 25 client.
6. On 1.21.11 the first automated shutdown waited on a saving screen. The test driver now disconnects the player before waiting for shutdown. An early short-range message check failed once. Two clean runs passed without changing the deposit logic. Its exact cause is unknown.

## Maintenance

Keep gameplay changes aligned across version directories. Check slot indices, key constants, rendered offsets, target method signatures and mixin registration for every port. A successful compile is only the first check. Verify the actual UI and compare client results with server inventory counts before shipping.
