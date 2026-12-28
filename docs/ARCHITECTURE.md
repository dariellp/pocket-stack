# Architecture and debugging guide

Use [26.3 src/pocket](../versions/26.3/port/src/pocket/) as a worked example. The [matrix](PROJECT_CONTEXT.md#repository-map) shows which ports share code. Eight copies can diverge. Check the actual mixin JSON, entry points, injection descriptors and loader resources alongside Java. Search by class and responsibility across `versions/` before applying a change. See [build prerequisites](BUILDING.md).

## Lifecycle and input

1. Client mixin tick tail calls `Pocket.tick`. A player or connection change flushes pending settings and resets transient interaction, request, hand-swap, remote and feedback state. Allow login inventory sync before clearing stale marks (60 ticks). Menu and cursor changes can end a carried mark.
2. `Pocket` owns key mappings, request state and marks. `OptionsPage` is shared by F8 and the optional Fabric [PocketMenu adapter](../versions/modmenu/PocketMenu.java). Compile against the port's Screen with `-implicit:none`. The minimal API declarations are compile-only. Shipping them would conflict with Mod Menu.
3. `Actions` owns slot translation, click policy and layout. `InventoryInput` handles Alt press before vanilla pickup and consumes the corresponding release. `Clicks` brackets accepted changes with state capture and reconciliation (`Actions.Move`). `CreativeInput` also handles wrapper slots, trash and forwarding to the real player menu. Check both paths for double processing. `PlayerDrop` guards gameplay drops. `watchHands` observes the outcome of F for up to 60 checks without sending another swap.
4. Use `Actions.index` and validate the backing inventory. Inventory indices 0–8 are hotbar, 9–35 backpack, 36–39 armor and 40 offhand. In the **player menu** hotbar slots are 36–44 and offhand is 45. Other menus have different offsets. Creative wrappers must resolve to a real player slot.

## Three different notions of identity

| Question | Comparison | Consequence |
| --- | --- | --- |
| Is this slot marked? | Profile, inventory index and item registry ID, plus transient cursor tracking | No item metadata writes. Identical replacements or swaps can be ambiguous. |
| Can these stack? | Same item and components, or tags on 1.20.1 | Differently named or modified items can be incompatible despite sharing an ID. |
| Is the source still the one we examined? | Expected stack including count and data | Recheck before moving or accepting a predicted change. |

A favorite Shift-click uses the first legal empty destination and a number-key SWAP. `Actions.collectLoose` handles a matching marked donor by using a vacated player slot as temporary space, moving ordinary partial then full stacks with pickup clicks, returning overflow and picking up the result. A single vanilla PICKUP_ALL could collect protected stacks on the server. See [interaction rules](FEATURES.md) for splits, drag ties and guards.

## One request, two execution paths

`Pocket.request` checks activation, pending work, player, spectator, menu and cursor. The 36-slot snapshot omits ineligible sources. Reproduce a failing path by checking the snapshot first, then the destination filter, then the observed inventory changes.

**Integrated world.** `Deposit` runs through the integrated server executor. Resolve the player again by UUID and check dimension, life, menu and cursor. Examine loaded block entities inside the configured block-position sphere. Check both chest halves, border, obstructions, access and loot state. Apply the immutable exclusion snapshot, deduplicate pairs and sort by distance then position. Recheck source stacks, backpack first. Fill partial matches across eligible destinations before opening empty slots in already matching storage. Mark changed containers and broadcast inventory changes. Return a result to the client without sharing live containers.

**Remote connection.** `Remote` uses vanilla main-hand block interaction, menu contents, quick moves and close. No custom protocol or server installation. A LAN guest also lacks direct integrated-server access.

- Search near the eye using a bounded cube (radius `ceil(min(8, reach)) + 1`). Test center, current aim and nearest inset points against the first block hit and normal interaction distance. Inspect the visible half of paired storage. Reach APIs differ on 1.20.1. A nearby position alone proves neither visibility nor contents.
- With candidates, leave the inventory and open one destination at a time. `Contents` observes full container contents after vanilla handling. Require a synchronized positive menu ID, expected chest menu with 3 or 6 rows and recognized vanilla title, still-valid target, partner, ray and player slots. Vanilla menu packets cannot prove which block opened a menu. Fail conservatively on unexpected screens.
- Allow up to 100 client ticks per target with a waiting hint after 20. Issue at most four matching QUICK_MOVE operations per tick when there is room. Estimate transfers from source deltas. Hold predicted counts briefly (up to 14 ticks based on opening delay). A full refresh can be another player's activity. Compare expected player slots before accepting. Corrections, timeouts and player takeover stop automation. Avoid blind retries and avoid closing an unrelated menu. Watch for late opens after cancellation.
- Remote destinations are visited in sequence. A nearer chest can take overflow before the next chest is inspected. There is no final server acknowledgement of the displayed total. Compare server-side counts after settling when debugging.

## Feedback and rendering

`Feedback` aggregates counts, distinct receiving positions, types and matching leftovers. `Pocket.message` uses an inventory overlay when the button is visible and otherwise the HUD. Sound is throttled at 250 ms. Sparks are queued for at most 32 destinations, four per tick, held behind screens and expired after 200 active ticks. Clear on world change.

`Exclusions.tick` tracks a single toggle animation and the current target. The optional Hotbar crosshair hook rechecks the live hit before drawing. If only the icon disappears, check HUD overrides and camera mode separately from the exclusion set. For invisible inventory buttons compare render, tooltip and hit-test coordinates in `Actions` with the recipe book open.

## Persistence and migration

- `Prefs` loads Gson JSON lazily from `config/dariellp-pocket-stack.json` under the game directory. Options apply across that client profile. Only when absent can `config/pocketstack.json` supply legacy settings, recognized by the keys `marks`, `offsetX`, `offsetY`, `favorites` and `guard`. Write only the new file on save. An unreadable new file can fall back to defaults and a later save can overwrite it. Preserve a copy before diagnosing.
- Profile key input is the normalized absolute integrated save root or multiplayer entry address, followed by `|` and player UUID, encoded UTF-8 for `UUID.nameUUIDFromBytes`. Moving a world, changing address or account can change the key. Without a usable world or server entry persistence may be unavailable. Avoid logging raw addresses or paths.
- Marks map profile to slot to item ID. Exclusions map profile to a set of dimension plus packed block position (`dimension|pos.asLong()`). Store both halves when paired and match either. Replacing or splitting storage can leave an excluded position. The integrated path reads an immutable copy.
- Sanitize null collections and clamp options. Changed marks debounce for five ticks. Serialize snapshots on the caller and queue ordered writes on one daemon worker. Replace through a temporary file with a fallback if atomic move is unavailable. Options removal and exclusion toggles save. Drain writes on close. Check logs for write failures. Avoid adding disk I/O to individual clicks.

## Updating Minecraft

Trace the nearest port's build script, mappings, Java target, registration, mixin list and packaging rules. Check changes to slot numbering, input event types, rendering passes, menu content packets, title keys, item equality and reach. Verify optional hooks with and without other UI mods. Add the target to both build and gameplay runners, packaging and upload matrices, fixtures and guides. Compile, launch and inspect screenshots and authoritative counts. See [QA](TESTING.md) before claiming compatibility.
