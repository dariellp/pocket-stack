# Manual regression checklist

Choose the cases affected. Use a clean disposable profile with a normal client JAR, inexpensive items and owned storage. Record game, loader, mod version, mode, GUI scale and settings. A profile copy still acts on the same server inventory. Use private fixtures for destructive or interruption tests. See [expected behavior](FEATURES.md) and [automated checks](TESTING.md).

## Conservation first

Before and after each action count each item variant across backpack, hotbar, offhand, cursor, both chest halves, other participants and dropped entities. With no crafting, use or deliberate creation, totals must match. Verify from the server after settling and reopening. Check the mark separately. A client animation or success message alone cannot establish a transfer. Stop on an unexpected loss, duplicate or correction and preserve a minimal, redacted reproduction.

## Inventory · Survival and Creative player tab

- [ ] Toggle Alt + left-click on backpack, hotbar and offhand. No pickup on press or release. Repeat after slight pointer movement, rapid ordinary clicks and a long session. Check for stale cursor marks, freezes or missed input.
- [ ] Mark 64 torches. Right-click split. Leave 32 marked, distribute the other 32 as 7, 9 and 16. Double-click a loose stack and expect 32 loose plus 32 protected. Reset and start on the favorite for one protected 64. Repeat with overflow, a second favorite and an open chest.
- [ ] Place single items from a marked cursor, partially merge, exhaust a drag with equal recipients, then swap two different stacks. Confirm the mark stays on only the intended portion. Test ordinary and marked destinations.
- [ ] Shift-click both ways, then fill the destination and retry. Check no merge, equip or external transfer. Try hotbar numbers, F into and out of offhand, rapid switches and a delayed server. Recheck after relogging.
- [ ] Try Q, Ctrl+Q, outside clicks, closing with a held favorite and a full inventory, plus Creative trash and bulk clear. Verify ordinary drops still work and test Protect drops independently from Favorites.

## Storage and synchronization

- [ ] Seed a partial match, a full match with free space, a completely full match, unrelated items, a differently named item and empty storage. Try K and button, held hotbar disabled and enabled. Preserve armor, offhand and marks. Check partial and full warnings and double-chest counts.
- [ ] In single-player compare range 12 and 22 with a target between them. Check blocked lids, trapped chest, barrel, paired chest and excluded storage. Confirm partial-first behavior across destinations.
- [ ] On a server compare manual opening with K near the reach boundary, including a visible edge with the center out of reach. Try an obstruction and a second, distant chest. Check for misleading move-closer hints. Allow sequential filling.
- [ ] Interrupt between opens with manual input. Check for unwanted closes, ghost items, repeated transfers and premature success. With two players overlap deposits in a shared double chest under delay. Compare totals after both reconnect.

## Presentation and persistence

- [ ] Inspect labeled and icon buttons with book open and closed, presets and slider extremes, scales 2 and 3 and a narrow window. Verify visible click, tooltip, unobstructed slots and no hidden target. Check Creative placement.
- [ ] Check F8 and rebound controls, Fabric with and without Mod Menu, and Configure returning to its parent. Compare Detailed, Minimal and Off. Preview volume 55%, 25% and 0% with master sound on. Check a single chime and green receiving sparks on success, none on a no-op.
- [ ] Exclude a double chest, check red trace and the small red-minus aim icon on either half. Look away, open a menu, restore from the other half and check green. Toggle Outlines and Aim icon separately. Confirm no repeating action-bar reminder. Check a barrel and block replacement.
- [ ] Change settings, marks and exclusions. Restart A → B → A. Options persist globally within the game directory. Marks and exclusions stay scoped. Test dimension changes for exclusions and rapid exit after an edit.
- [ ] In disposable copies only, compare fresh defaults, a recognizable legacy file, an unrelated legacy file, both files present and malformed new JSON. Check precedence, clamping and preservation of the original legacy bytes. Keep copies before testing recovery. See [persistence](ARCHITECTURE.md#persistence-and-migration).
