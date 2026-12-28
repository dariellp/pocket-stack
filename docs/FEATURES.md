# Player behavior · 1.3.0

These are intended interactions unless labeled as implementation details or limits. See [status](DEVELOPMENT_STATUS.md) for unresolved reports and [playtest](PLAYTEST.md) for regressions. The [changelog](../publishing/1.3.0/changelog.md) covers differences from 1.2.0.

## Quick stack

Press **K** during gameplay, or use **Stack** on the Survival inventory or Creative player inventory tab. Keep the cursor empty. Only one request runs at a time. Spectators and unrelated menus are ineligible. Walking near storage by itself does nothing.

- Start with backpack supplies. Include hotbar slots, including the held stack, only when enabled. Skip favorites while Favorites is on. Never deposit armor, offhand or cursor contents.
- Add only to storage already containing a compatible stack. A full matching stack can seed an empty slot. Unrelated or entirely empty storage stays untouched. Custom names and other item data matter. A double chest counts once.
- **Single-player host** uses loaded accessible chests, trapped chests and barrels in the chosen range. A wall alone does not prevent a deposit. Blocked lids, access restrictions, unloaded partners and unopened loot can prevent it. Prefer partial matches across destinations before using empty space.
- **Server or LAN guest** uses ordinary visible chests and barrels within actual reach. The range slider cannot extend it. Sneaking or using an item can prevent a start. The inventory can close and containers can open in sequence. A nearby chest can take the entire stack before another is inspected. Manual input takes priority. Stopping partway leaves completed moves intact.
- **Limits** Named containers, modified menus and protection plugins can interrupt the remote scan. Seeing distant storage says nothing about its contents. “Sent” counts predicted changes. Check server inventory if corrected later.

## Favorites and protection

With an empty cursor, **Alt + left-click** a nonempty player backpack, hotbar or offhand slot to toggle the gold mark. The mark follows one stack as it moves.

| Interaction | Expected result |
| --- | --- |
| Pick up and place, swap player slots, or use a hotbar number | Move the mark with the contents. In Creative use the player inventory tab. |
| Swap hands with F | Follow the observed main-hand and offhand swap. Identical contents can be ambiguous. |
| Shift-click a favorite in player inventory | Move the whole stack to the first available empty slot in the other section. No automatic merge or equip. If full, stay put and warn when feedback is on. No such shortcut from offhand or in an external menu. |
| Right-click to split | Original remainder stays marked. Separated portion is ordinary. |
| Place one at a time from a marked cursor | Placed items are ordinary while some remain on the cursor. Last placement carries the mark. |
| Merge | A marked destination stays marked. A partial deposit into an ordinary stack leaves the mark on the carried remainder. A complete transfer carries it to the destination. |
| Drag a marked stack | Remaining cursor keeps protection. When exhausted, mark one receiving portion with the largest increase. Current tie-break prefers the origin, then lower inventory index. |
| Double-click loose items next to a matching favorite | Gather ordinary matching player stacks up to capacity, leaving protected donors intact. The filtered path needs a usable player slot and skips storage. Vanilla collection applies when no protected matching donor remains. |
| Start collection with the only favorite | Pick up the marked stack and collect loose matches into it. Keep its protection. |
| Q, Ctrl+Q, outside drop or Creative trash | With Protect drops on, prevent accidental loss, including bulk trash. For a carried favorite try the origin or a valid empty player slot before closing. Avoid forcing a drop if there is no safe return. |

Favorite movement is limited to player slots. Turning off Protect drops relaxes drop protection while retaining favorite stacking rules. Turning off Favorites bypasses those rules, so formerly protected items can be deposited. Recheck marks after disabling or changing profiles. Protection cannot prevent death, use, crafting, breakage, commands or independent inventory edits. Persistent marks rely on slot and item type. An indistinguishable replacement may inherit one.

## Settings and cues

**F8** opens settings in gameplay. Rebind K and F8 through Minecraft Controls. With a compatible Fabric Mod Menu, Configure opens the same screen and returns to its parent. Mod Menu is optional.

| Tab | Defaults and controls |
| --- | --- |
| Stacking | Quick stack and Stack hotkey on, Include hotbar off. Favorites and Protect drops on. Single-player range 12 blocks, adjustable 2–24. Disabling Quick stack leaves favorites available. |
| Feedback | Detailed notifications, Success sound, Highlights, Outlines and Aim icon on. Volume 55% (0–100), subject to master volume. Play sound previews the amethyst chime. |
| Button | Inventory button on, Icon only off. Default offsets zero. X spans −160 to 160, Y −165 to 50 GUI units. Use Left, Center, Reset position or adjust the sliders. |

Detailed shows totals, destinations and relevant leftovers. Minimal shortens totals and warnings. Off suppresses messages and effects while gold marks remain. “Stored” indicates an integrated transfer. A successful transfer can chime and show green sparks after closing the screen. Particle settings affect visibility. Warnings distinguish full matches, exclusions, blocked or unreachable storage where observable. Silence after manual cancellation is possible.

Aim at storage before opening **F8 → Stacking → Exclude storage**. Use **Include storage** to undo. Either half selects a paired chest. Only quick stacking is affected. Exclusions persist by world or server, player, dimension and position, even after block replacement. The latest toggle traces red for excluded or green for included for about three visible seconds. The small chest with a red minus appears near the first-person crosshair while aiming at excluded storage. Scans or HUD overrides can hide it. Neither effect is needed for exclusion.

**Current layout details.** Stack uses a 48 × 16 button or 20 × 16 icon and a “Quick stack” tooltip. Move temporarily to a free side or below inventory when the recipe book overlaps. Hide the button and its click target when the narrow book replaces inventory. Creative confines it to available space above the grid. Preserve saved offsets throughout.
