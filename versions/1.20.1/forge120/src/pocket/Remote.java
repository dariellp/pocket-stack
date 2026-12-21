package pocket;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ClickType;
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
    private static final Deque<BlockPos> queue = new ArrayDeque<>();
    private static ItemStack[] expected;
    private static BlockPos target;
    private static int wait, synced, delay, moved;
    private static boolean barrel;

    static void reset() {
        queue.clear();
        expected = null;
        target = null;
        wait = delay = moved = 0;
        synced = -1;
    }

    static boolean busy() { return expected != null; }

    private static BlockHitResult hit(Minecraft mc, BlockPos pos) {
        var p = mc.player;
        if (mc.gameMode == null || !mc.level.getWorldBorder().isWithinBounds(pos)
                || !mc.level.hasChunkAt(pos)) return null;
        var state = mc.level.getBlockState(pos);
        if (!state.is(Blocks.CHEST) && !state.is(Blocks.BARREL)) return null;
        if (state.is(Blocks.CHEST) && ChestBlock.isChestBlockedAt(mc.level, pos)) return null;
        var result = mc.level.clip(new ClipContext(p.getEyePosition(), Vec3.atCenterOf(pos),
                ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, p));
        return result.getType() == HitResult.Type.BLOCK && result.getBlockPos().equals(pos)
                && p.getEyePosition().distanceTo(result.getLocation()) <= mc.gameMode.getPickRange() ? result : null;
    }

    static void begin(Minecraft mc, ItemStack[] items) {
        reset();
        var player = mc.player;
        if (player.isShiftKeyDown() || player.isUsingItem()) {
            Pocket.message("Stop sneaking or using items to stack");
            return;
        }
        if (mc.gameMode == null) return;
        int radius = (int)Math.ceil(Math.min(8, mc.gameMode.getPickRange())) + 1;
        var center = BlockPos.containing(player.getEyePosition());
        var seen = new HashSet<BlockPos>();
        var candidates = new ArrayList<BlockPos>();
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-radius,-radius,-radius),
                center.offset(radius,radius,radius))) {
            if (seen.contains(pos) || hit(mc,pos) == null) continue;
            candidates.add(pos.immutable());
            var state = mc.level.getBlockState(pos);
            if (state.is(Blocks.CHEST) && state.getValue(ChestBlock.TYPE) != ChestType.SINGLE)
                seen.add(pos.relative(ChestBlock.getConnectedDirection(state)));
        }
        candidates.sort(Comparator.comparingDouble(pos -> player.distanceToSqr(Vec3.atCenterOf(pos))));
        queue.addAll(candidates);
        if (queue.isEmpty()) {
            Pocket.message("No visible chest or barrel in reach");
            return;
        }
        if (mc.screen instanceof InventoryScreen || Actions.playerTab(mc.screen)) mc.screen.onClose();
        expected = items;
    }

    public static void sync(int id) {
        if (target != null && id > 0) synced = id;
    }

    static void tick(Minecraft mc) {
        if (!busy()) return;
        var p = mc.player;
        if (mc.gameMode == null || !p.isAlive() || p.isSpectator() || p.isShiftKeyDown() || p.isUsingItem()
                || !p.containerMenu.getCarried().isEmpty() || !Pocket.prefs().active) {
            reset();
            return;
        }
        if (target == null) {
            if (mc.screen != null || p.containerMenu != p.inventoryMenu) {
                reset();
                return;
            }
            if (delay-- > 0) return;
            while (!queue.isEmpty()) {
                var pos = queue.removeFirst();
                var hit = hit(mc,pos);
                if (hit == null) continue;
                target = pos;
                barrel = mc.level.getBlockState(pos).is(Blocks.BARREL);
                wait = 60;
                synced = -1;
                mc.gameMode.useItemOn(p,InteractionHand.MAIN_HAND,hit);
                return;
            }
            Pocket.message(moved > 0 ? "Sent " + moved + " items to storage" : "No matching storage with room");
            reset();
            return;
        }
        if (--wait <= 0) {
            reset();
            Pocket.message("Stack stopped • Storage did not open");
            return;
        }
        if (mc.screen == null && p.containerMenu == p.inventoryMenu && synced == -1) return;
        if (!(mc.screen instanceof ContainerScreen screen) || !(p.containerMenu instanceof ChestMenu menu)
                || menu.getRowCount() != 3 && menu.getRowCount() != 6
                || !(screen.getTitle().getContents() instanceof TranslatableContents title)
                || !(barrel ? title.getKey().equals("container.barrel") :
                        title.getKey().equals("container.chest") || title.getKey().equals("container.chestDouble"))
                || hit(mc,target) == null) {
            reset();
            Pocket.message("Stack stopped • Check the open container");
            return;
        }
        if (synced != menu.containerId) return;
        int size = menu.getRowCount() * 9;
        for (int id = size; id < size+36; id++) {
            var source = menu.getSlot(id);
            int i = Actions.index(source);
            if (i < 0 || i >= 36 || expected[i] == null || !source.hasItem() ||
                    !ItemStack.matches(source.getItem(),expected[i]) || Pocket.favorite(i)
                    || (i < 9 && !Pocket.prefs().hotbar)) continue;
            boolean match = false;
            for (int j = 0; j < size; j++) {
                if (ItemStack.isSameItemSameTags(source.getItem(), menu.getSlot(j).getItem())) {
                    match = true;
                    break;
                }
            }
            if (!match) continue;
            int n = source.getItem().getCount();
            mc.gameMode.handleInventoryMouseClick(menu.containerId,id,0,ClickType.QUICK_MOVE,p);
            moved += n - source.getItem().getCount();
            expected[i] = source.getItem().copy();
        }
        target = null;
        delay = 5;
        p.closeContainer();
    }
}
