# Pocket Stack 1.3.0 • quick visual check

In the Fabric 26.3 test copy, confirm the new version in Mods first. Use your normal server and GUI scale 3 with a chest or barrel you own.

1. Exclude the storage in F8 → Stacking. Let the red particles fade. A small chest with a red minus should remain beside the crosshair while you aim at it. No exclusion announcement should appear just from looking.
2. Look away and back. Check both halves of a double chest and then an included container. The icon should follow the current target and disappear when you look away, open a menu or restore the chest.
3. In F8 → Feedback switch Aim icon off and on. Outlines and the success sound should stay independent. Try a normal deposit into included storage. You should still see the usual transfer result.
4. Tell me whether the icon is easy to recognize or distracts from aiming. The amethyst chime, its volume and the red and green particle effects are unchanged.

---

# Pocket Stack 1.3.0-beta.7 • owner review

Test in the Fabric 26.3 copy after installation. Confirm the version in Mods first. The original profile should stay on 1.2.0. Use inexpensive blocks and storage you own. A test profile still changes your actual inventory on a server.

1. **Listen.** Open F8 → Feedback. Try Play sound at 55%, 25% and 0%. Return to your preferred level. Press K to stack into two chests. Do you hear one clear chime? Try an empty transfer and then switch Success sound off. Minecraft's normal button and chest sounds can still play.
2. **Exclude.** Aim at a double chest, open F8 → Stacking, choose Exclude storage and close settings. Check that red particles briefly trace the whole double chest. Look away, then aim at either half. Is the exclusion reminder easy to notice without getting in the way?
3. **Restore.** Include it again from the opposite half. Check that the outline turns green and the reminder does not reappear. Try a barrel and a fast exclude/include too. Switch Outlines and Aim label off separately. Restart and confirm your settings stick.
4. **Check your original reach issue.** Go back to the same spot and compare manually opening the chest with using K. Check the compact button with the recipe book open at GUI scale 3. Try F and the favorite split and double-click sequence once.
5. **Review the release.** Note any important issues, including exact counts and whether another player was using the same storage. Please avoid private server addresses or chat in screenshots. Review the proposed 1.3.0 description and changelog before approving a stable build.

Desired feedback is the preferred chime volume, how noticeable the particles and reminder are, any reach warnings, and whether you consider the changes ready for release.

---

# Pocket Stack 1.3.0-beta.6 • follow-up playtest

Use the Fabric 26.3 test copy with only one Pocket Stack JAR enabled. Verify the version in Mods. Your server inventory is real, so use a few cheap items in storage you own.

1. Revisit the spot where “Move closer” appeared. Check whether you can open the intended chest by hand without moving. Close it, then try K with an ordinary stack matching a sample inside. Try the Stack button too. Record whether you aimed at the center or an edge and whether other chests were in front or beside it.
2. Place nearby storage with no matches and an unrelated chest farther away. Expect “No matching items” when reachable storage was checked and no items matched. If the warning returns unexpectedly, a cropped screenshot and the exact message help.
3. At GUI scale 3, put the compact button on the left. Toggle the recipe book. The button should move clear, work at the visible spot and return when closed. Try the full button too. On very narrow screens the open book replaces the inventory and the button should stay hidden.
4. In Fabric Mod Menu choose Pocket Stack, then Configure. Change an option, click Done, and check it from F8. Try the shorter tooltip and Minimal messages.
5. Try F twice with one marked item when the server is busy. The mark should follow both swaps. Report any repeatable lag or loss of protection.
6. Optional sound check. With notifications enabled, compare the same successful deposit with Success sound on and off. The current cue is a quiet pickup sound. The volume and particles have not changed.

If anything behaves unexpectedly, include the version, steps, expected result and what happened. Please hide addresses, chat and other players’ names in screenshots.

---

# Pocket Stack 1.3.0-beta.5 • playtest

Please check **Pocket Stack 1.3.0-beta.5** in Mods first. The previous test copy last had beta.2 installed. You only need the Fabric 26.3 build for your usual setup. Use one Pocket Stack JAR and keep other quick-stack mods disabled. Test in a disposable world or with cheap blocks in storage you own. Server inventory changes are real, even in a copied profile.

## If you have five minutes

1. **Try your normal inventory routine.** Shift-click a favorited stack from backpack to hotbar and back. Its star should follow it to an empty slot. With that side full, it should stay separate even if a matching stack could take more. With a chest open, Shift-click should leave the favorite with you. Tell me if anything feels sticky or takes a second click.
2. **Press F8 and open Feedback.** Set Detailed, then try Minimal and Off. Use K or the inventory button near a chest and a barrel with sample items. Is the count helpful? Is the sound too quiet or loud? Can you see green sparks after closing inventory? Try disabling Success sound and Highlights separately. Off should silence mod feedback. Vanilla chest sounds can still play.
3. **Try F8 → Button.** Switch Icon only on and off. Try Left, Center, Reset position, and the sliders. Open the recipe book, change GUI scale, and check for overlap with other mods. Try the Creative player inventory tab in a test world. Which placement and style would you use by default?
4. **Try the server.** Use a reachable chest, then two chests. Does the brief pause feel reasonable? Try sneaking or manually clicking while stacking. A transfer already sent can still finish. Further automatic moves should stop. Count your items across storage, inventory and cursor after reopening. If a count is wrong, stop and record it before retrying.

## Extra checks when convenient

- **Favorites** — Alt + left-click the offhand. Swap hands with F, check Q and Ctrl+Q on a cheap marked stack, and try an outside drop. Split 64 marked torches into 32 and 32, scatter the unmarked half, then double-click an ordinary torch. Expect two separate groups of 32. Starting from the favorite should gather compatible ordinary torches. Right-click placing a few should leave those pieces unmarked.
- **Storage** — Put one matching stack of 60 in a chest and fill every other slot with unrelated items. Carry 20 of the match. With no other matching destination available, expect 4 moved and 16 left. Try again with the chest full. Try a blocked chest, no match and a distant chest. In solo play try changing the range. Multiplayer respects normal reach. “Sent” is a client estimate. Reopen the chest to check.
- **Exclusions** — Aim at half of a double chest, open F8 → Stacking → Exclude storage. Check both halves, restart, then include it again from the other side. Make sure exclusions and favorites do not leak between your test world and the server.
- **Settings and metadata** — Check Include hotbar, Stack hotkey, Favorites and Protect drops. Restart to check saved choices. In Mod Menu check icon, author, description and links at your usual and a smaller window size. Note any clipping. Try your normal particle setting and reduced particles.
- **If another player is available** — Each put a known number into one shared double chest at about the same time. Compare both inventories and the chest after reopening. No need to share server details.

## Send feedback

A short note is enough. Include the version, solo or server, what you did, expected and actual counts, and whether the issue repeats. For UI feedback include GUI scale, the button style, whether the recipe book was open, and a cropped screenshot if useful. Please hide player names, addresses and chat. No need to repeat everything on Forge or NeoForge.
