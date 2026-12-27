package pocket;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.state.properties.ChestType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import java.util.*;

// The client has no access to inventories of closed containers on a remote server.
// Use ordinary, visible interactions, one storage screen at a time.
public final class Remote {
    private record Target(BlockPos pos, BlockPos partner, boolean barrel) {
        String title() {
            return barrel ? "container.barrel" : partner == null ? "container.chest" : "container.chestDouble";
        }
    }

    private static final Deque<Target> queue = new ArrayDeque<>();
    private static final BitSet full = new BitSet(36);
    // A menu close is not a server acknowledgement. Keep this batch provisional
    // while ordinary slot updates and full menu resyncs can still reach the client.
    private static final BitSet pendingSlots = new BitSet(36);
    private static int pendingCount, settle, responseTicks, abandoned;
    private static ItemStack[] expected;
    private static Target target;
    private static Object level;
    private static ChestMenu activeMenu;
    private static Feedback report;
    private static int wait, synced, delay, next;
    private static boolean automatic, excluded, blocked, distant, changed, inspected;

    static void reset() {
        queue.clear();
        full.clear();
        pendingSlots.clear();
        pendingCount = settle = responseTicks = abandoned = 0;
        expected = null;
        target = null;
        level = activeMenu = null;
        report = null;
        wait = delay = next = 0;
        synced = -1;
        automatic = excluded = blocked = distant = changed = inspected = false;
    }

    static boolean busy() { return expected != null; }

    // A player's own click immediately takes precedence. Leave their menu and cursor alone.
    static void manualInput() {
        if (!busy() || automatic) return;
        // Don't attribute a late open from a cancelled request to the next scan.
        int outstanding = target != null && activeMenu == null && synced == -1 ? wait : 0;
        reset();
        abandoned = outstanding;
    }

    private static Target identify(Minecraft mc, BlockPos pos) {
        if (!mc.level.hasChunkAt(pos) || !mc.level.getWorldBorder().isWithinBounds(pos)) return null;
        var state = mc.level.getBlockState(pos);
        boolean barrel = state.is(Blocks.BARREL);
        if (!barrel && !state.is(Blocks.CHEST)) return null;
        BlockPos partner = null;
        if (!barrel && state.getValue(ChestBlock.TYPE) != ChestType.SINGLE) {
            partner = pos.relative(ChestBlock.getConnectedDirection(state));
            if (!mc.level.hasChunkAt(partner) || !mc.level.getWorldBorder().isWithinBounds(partner)) {
                blocked = true;
                return null;
            }
            var other = mc.level.getBlockState(partner);
            if (!other.is(Blocks.CHEST) || other.getValue(ChestBlock.TYPE) == ChestType.SINGLE
                    || !partner.relative(ChestBlock.getConnectedDirection(other)).equals(pos)) {
                blocked = true;
                return null;
            }
        }
        if (Exclusions.contains(mc.level, pos)) {
            excluded = true;
            return null;
        }
        return new Target(pos.immutable(), partner, barrel);
    }

    private static BlockHitResult hit(Minecraft mc, Target storage) {
        var p = mc.player;
        BlockPos pos = storage.pos();
        if (!p.isWithinBlockInteractionRange(pos, 0)) {
            distant = true;
            return null;
        }
        if (!storage.barrel() && (ChestBlock.isChestBlockedAt(mc.level, pos)
                || storage.partner() != null && ChestBlock.isChestBlockedAt(mc.level, storage.partner()))) {
            blocked = true;
            return null;
        }
        Vec3 eye = p.getEyePosition();
        double reach = p.blockInteractionRange();
        var center = Vec3.atCenterOf(pos);
        var hit = visibleHit(mc, pos, eye, center, reach);
        if (hit != null) return hit;

        // Aiming at a visible edge can work even when the center is hidden.
        // Recheck the current ray instead of trusting a previous frame's hit.
        if (mc.hitResult instanceof BlockHitResult aimed && aimed.getType() == HitResult.Type.BLOCK
                && aimed.getBlockPos().equals(pos)) {
            Vec3 end = aimed.getLocation();
            hit = visibleHit(mc, pos, eye, end.add(end.subtract(eye).scale(0.001)), reach);
            if (hit != null) return hit;
        }

        // Check the nearest point on the actual outline (chests are inset).
        // Aim just inside it so the ray crosses the surface. Always validate
        // the first block hit and exact face distance with normal player reach.
        var shape = mc.level.getBlockState(pos).getShape(mc.level, pos);
        if (shape.isEmpty()) {
            blocked = true;
            return null;
        }
        var box = shape.bounds().move(pos);
        Vec3 near = new Vec3(net.minecraft.util.Mth.clamp(eye.x, box.minX, box.maxX),
                net.minecraft.util.Mth.clamp(eye.y, box.minY, box.maxY),
                net.minecraft.util.Mth.clamp(eye.z, box.minZ, box.maxZ));
        if (eye.distanceTo(near) > reach) {
            distant = true;
            return null;
        }
        hit = visibleHit(mc, pos, eye, near.lerp(center, 0.0001), reach);
        if (hit == null) blocked = true;
        return hit;
    }

    private static BlockHitResult visibleHit(Minecraft mc, BlockPos pos, Vec3 eye, Vec3 end, double reach) {
        var hit = mc.level.clip(new ClipContext(eye, end,
                ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, mc.player));
        return hit.getType() == HitResult.Type.BLOCK && pos.equals(hit.getBlockPos())
                && eye.distanceTo(hit.getLocation()) <= reach ? hit : null;
    }

    static void begin(Minecraft mc, ItemStack[] items) {
        if (abandoned > 0) {
            Pocket.message("Waiting for previous storage request");
            return;
        }
        reset();
        var player = mc.player;
        if (mc.level == null || player == null || mc.gameMode == null) return;
        if (player.isShiftKeyDown() || player.isUsingItem()) {
            Pocket.message("Stop sneaking or using items to stack");
            return;
        }
        int radius = (int)Math.ceil(Math.min(8, player.blockInteractionRange())) + 1;
        var center = BlockPos.containing(player.getEyePosition());
        report = new Feedback(true);
        var candidates = new ArrayList<Target>();
        var visible = new HashSet<BlockPos>();
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-radius,-radius,-radius),
                center.offset(radius,radius,radius))) {
            if (visible.contains(pos)) continue;
            var candidate = identify(mc, pos);
            if (candidate == null) continue;
            if (candidate.partner() != null) {
                // Try the nearer half first. Fall back if only the far half is visible.
                var partner = candidate.partner();
                if (player.distanceToSqr(Vec3.atCenterOf(partner)) < player.distanceToSqr(Vec3.atCenterOf(pos))) {
                    var nearer = identify(mc, partner);
                    if (nearer != null && hit(mc, nearer) != null) {
                        visible.add(partner);
                        candidates.add(nearer);
                        continue;
                    }
                }
                if (hit(mc, candidate) == null) continue;
                visible.add(partner);
            } else if (hit(mc, candidate) == null) continue;
            candidates.add(candidate);
        }
        candidates.sort(Comparator.comparingDouble(t -> player.distanceToSqr(Vec3.atCenterOf(t.pos()))));
        queue.addAll(candidates);
        if (queue.isEmpty()) {
            finish();
            return;
        }
        if (mc.gui.screen() instanceof InventoryScreen || Actions.playerTab(mc.gui.screen())) mc.gui.screen().onClose();
        expected = items;
        level = mc.level;
    }

    public static void sync(int id) {
        if (id <= 0) return;
        abandoned = 0;
        if (target != null && (activeMenu == null || activeMenu.containerId == id)) synced = id;
    }

    // Avoid opening another container after the last eligible stack changed.
    private static boolean eligible(Minecraft mc) {
        boolean found = false;
        for (int i = 0; i < expected.length; ++i) {
            if (expected[i] == null) continue;
            if (Pocket.favorite(i) || (i < 9 && !Pocket.prefs().hotbar)
                    || !ItemStack.matches(mc.player.getInventory().getItem(i), expected[i])) {
                expected[i] = null;
                full.clear(i);
                changed = true;
            } else found = true;
        }
        return found;
    }

    private static boolean consistent(Minecraft mc) {
        var bag = mc.player.getInventory();
        for (int i = pendingSlots.nextSetBit(0); i >= 0; i = pendingSlots.nextSetBit(i + 1)) {
            var actual = bag.getItem(i);
            if (expected[i] == null ? !actual.isEmpty() : !ItemStack.matches(actual, expected[i])) return false;
        }
        return true;
    }

    private static void finish() {
        var result = report;
        for (int i = full.nextSetBit(0); i >= 0; i = full.nextSetBit(i + 1)) {
            if (expected[i] != null) result.left += expected[i].getCount();
        }
        if (result.moved == 0 && result.left == 0) {
            if (changed) result.reason("Items changed • Try again");
            else if (blocked && excluded) result.reason("Storage blocked or excluded • Check F8");
            else if (blocked) result.reason("Storage blocked • Check line of sight");
            else if (excluded) result.reason("Storage excluded • Aim at it and press F8");
            else if (inspected) result.reason("No matching items • Add a sample to storage");
            else if (distant) result.reason("Storage out of reach • Move closer");
            else result.reason("No storage nearby");
        }
        reset();
        result.show(Minecraft.getInstance());
    }

    private static void stop(String why) {
        var result = report;
        reset();
        result.reason(why).show(Minecraft.getInstance());
    }

    private static boolean remaining() {
        for (ItemStack stack : expected) if (stack != null && !stack.isEmpty()) return true;
        return false;
    }

    static void tick(Minecraft mc) {
        if (abandoned > 0) abandoned--;
        if (!busy()) return;
        var p = mc.player;
        if (mc.level != level || mc.gameMode == null || p == null || !p.isAlive() || p.isSpectator()
                || p.isShiftKeyDown() || p.isUsingItem() || !p.containerMenu.getCarried().isEmpty()
                || !Pocket.prefs().active) {
            manualInput();
            return;
        }
        if (target == null) {
            if (mc.gui.screen() != null || p.containerMenu != p.inventoryMenu) {
                reset();
                return;
            }
            if (delay-- > 0) return;
            if (!eligible(mc)) {
                finish();
                return;
            }
            while (!queue.isEmpty()) {
                var candidate = queue.removeFirst();
                if (!candidate.equals(identify(mc, candidate.pos()))) continue;
                var hit = hit(mc, candidate);
                if (hit == null) continue;
                target = candidate;
                wait = 100;
                synced = -1;
                next = 0;
                responseTicks = 0;
                mc.gameMode.useItemOn(p, InteractionHand.MAIN_HAND, hit);
                return;
            }
            finish();
            return;
        }
        if (--wait <= 0) {
            stop("Storage unavailable • Try again");
            return;
        }
        if (mc.gui.screen() == null && p.containerMenu == p.inventoryMenu && synced == -1 && activeMenu == null) {
            if (wait == 80) Pocket.message("Waiting for storage • Sneak to cancel");
            return;
        }
        if (!(mc.gui.screen() instanceof ContainerScreen screen) || !(p.containerMenu instanceof ChestMenu menu)
                || screen.getMenu() != menu || activeMenu != null && activeMenu != menu
                || menu.getRowCount() != (target.partner() == null ? 3 : 6)
                || !(screen.getTitle().getContents() instanceof TranslatableContents title)
                || !title.getKey().equals(target.title()) || !target.equals(identify(mc, target.pos()))
                || hit(mc, target) == null) {
            stop("Check the open container");
            return;
        }
        activeMenu = menu;
        if (synced != menu.containerId) return;
        // Approximate one round trip from the menu open, with a bounded wait.
        // A shared chest can send a legitimate full refresh. Check our own
        // source slots instead of treating every refresh as a rejection.
        if (responseTicks == 0) responseTicks = Math.min(14, 101 - wait);
        if (!consistent(mc)) {
            stop("Inventory corrected • Check storage");
            return;
        }
        inspected = true;
        int size = menu.getRowCount() * 9;
        // Limit bursts. Each tick reads fresh slots, including changes from other players.
        int clicks = 0;
        while (next < 36 && clicks < 4) {
            int id = size + next++;
            var source = menu.getSlot(id);
            int i = Actions.index(source);
            if (i < 0 || i >= 36 || expected[i] == null) continue;
            if (!source.hasItem() || !ItemStack.matches(source.getItem(), expected[i])
                    || Pocket.favorite(i) || (i < 9 && !Pocket.prefs().hotbar)) {
                changed = true;
                expected[i] = null;
                full.clear(i);
                continue;
            }
            boolean match = false, room = false;
            var stack = source.getItem();
            for (int j = 0; j < size; j++) {
                var destination = menu.getSlot(j);
                var current = destination.getItem();
                boolean same = !current.isEmpty() && ItemStack.isSameItemSameComponents(stack, current);
                match |= same;
                if ((current.isEmpty() || same && current.getCount() < destination.getMaxStackSize(stack))
                        && destination.mayPlace(stack)) room = true;
                if (match && room) break;
            }
            if (!match) continue;
            if (!room) {
                full.set(i);
                continue;
            }
            int n = stack.getCount();
            automatic = true;
            try {
                mc.gameMode.handleContainerInput(menu.containerId, id, 0, ContainerInput.QUICK_MOVE, p);
            } finally {
                automatic = false;
            }
            clicks++;
            if (!busy() || p.containerMenu != menu || !menu.getCarried().isEmpty()) {
                reset();
                return;
            }
            int sent = n - source.getItem().getCount();
            if (sent <= 0) {
                stop("Transfer unavailable");
                return;
            }
            pendingCount += sent;
            pendingSlots.set(i);
            settle = responseTicks;
            expected[i] = source.hasItem() ? source.getItem().copy() : null;
            full.set(i, source.hasItem());
        }
        if (next < 36 && remaining()) return;
        if (pendingCount > 0) {
            if (settle-- > 0) return;
            report.add(target.pos(), target.barrel(), pendingCount);
            pendingCount = 0;
            pendingSlots.clear();
        }
        activeMenu = null;
        target = null;
        p.closeContainer();
        if (queue.isEmpty() || !remaining()) finish();
        else delay = 1;
    }
}
