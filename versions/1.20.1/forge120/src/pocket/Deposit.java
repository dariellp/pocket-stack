package pocket;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.state.properties.ChestType;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;

final class Deposit {
    private record Target(BlockPos pos, double distance) {}

    static boolean supported(net.minecraft.world.level.block.state.BlockState state) {
        return state.is(Blocks.CHEST) || state.is(Blocks.TRAPPED_CHEST) || state.is(Blocks.BARREL);
    }

    private static boolean available(ServerPlayer player, RandomizableContainerBlockEntity storage) {
        return ((pocket.mixin.LootTableAccess)storage).pocketstack$lootTable() == null && !storage.isRemoved()
                && player.serverLevel().getWorldBorder().isWithinBounds(storage.getBlockPos())
                && storage.canOpen(player);
    }

    private static List<Container> nearby(ServerPlayer player, int radius) {
        var level = player.serverLevel();
        var origin = player.blockPosition();
        var candidates = new ArrayList<Target>();
        var chunks = level.getChunkSource();
        for (int x = (origin.getX() - radius) >> 4; x <= (origin.getX() + radius) >> 4; x++) {
            for (int z = (origin.getZ() - radius) >> 4; z <= (origin.getZ() + radius) >> 4; z++) {
                var chunk = chunks.getChunkNow(x, z);
                if (chunk == null) continue;
                for (var entity : chunk.getBlockEntities().values()) {
                    if (!supported(entity.getBlockState())) continue;
                    var pos = entity.getBlockPos();
                    // Compare block positions so a same-level chest exactly N blocks away is included.
                    double distance = origin.distSqr(pos);
                    if (distance <= radius * radius) candidates.add(new Target(pos, distance));
                }
            }
        }
        candidates.sort(Comparator.comparingDouble(Target::distance).thenComparing(Target::pos));
        var result = new ArrayList<Container>();
        var visited = new HashSet<BlockPos>();
        for (var target : candidates) {
            BlockPos pos = target.pos();
            if (!visited.add(pos) || !(level.getBlockEntity(pos) instanceof RandomizableContainerBlockEntity storage)
                    || !available(player, storage)) continue;
            var state = storage.getBlockState();
            if (state.getBlock() instanceof ChestBlock chest) {
                boolean paired = state.getValue(ChestBlock.TYPE) != ChestType.SINGLE;
                if (paired) {
                    var other = pos.relative(ChestBlock.getConnectedDirection(state));
                    if (chunks.getChunkNow(other.getX() >> 4, other.getZ() >> 4) == null
                            || !(level.getBlockEntity(other) instanceof ChestBlockEntity partner)
                            || !available(player, partner)) continue;
                    visited.add(other);
                }
                Container joined = ChestBlock.getContainer(chest, state, level, pos, false);
                if (joined != null && (!paired || joined.getContainerSize() == 54)) result.add(joined);
            } else {
                result.add(storage);
            }
        }
        return result;
    }

    // Work on the server thread. Verify each slot independently against the click-time snapshot.
    static int run(ServerPlayer player, ItemStack[] snapshot, int radius) {
        if (!player.isAlive() || player.isSpectator() || player.containerMenu != player.inventoryMenu
                || !player.containerMenu.getCarried().isEmpty()) return 0;
        var destinations = nearby(player, radius);
        var inventory = player.getInventory();
        int moved = 0;
        for (int index = 0; index < snapshot.length; index++) {
            // Give main inventory priority when only a few spaces remain.
            int slot = (index + 9) % 36;
            var stack = inventory.getItem(slot);
            if (snapshot[slot] == null || stack.isEmpty() || !ItemStack.matches(stack, snapshot[slot])) continue;
            int original = stack.getCount();
            distribute(stack, destinations);
            moved += original - stack.getCount();
            if (stack.isEmpty()) inventory.setItem(slot, ItemStack.EMPTY);
        }
        if (moved > 0) {
            inventory.setChanged();
            player.inventoryMenu.broadcastChanges();
        }
        return moved;
    }

    // Fill existing stacks across all matching containers before using any empty slot.
    static void distribute(ItemStack source, List<Container> destinations) {
        var seeded = new ArrayList<Container>();
        for (Container destination : destinations) {
            boolean matches = false;
            for (int i = 0; i < destination.getContainerSize(); i++) {
                var current = destination.getItem(i);
                if (current.isEmpty() || !ItemStack.isSameItemSameTags(current, source)) continue;
                matches = true;
                int room = Math.min(destination.getMaxStackSize(), current.getMaxStackSize()) - current.getCount();
                if (room > 0 && destination.canPlaceItem(i, source)) {
                    int count = Math.min(room, source.getCount());
                    current.grow(count);
                    source.shrink(count);
                    destination.setChanged();
                    if (source.isEmpty()) return;
                }
            }
            if (matches) seeded.add(destination);
        }
        for (Container destination : seeded) {
            for (int i = 0; i < destination.getContainerSize(); i++) {
                if (!destination.getItem(i).isEmpty() || !destination.canPlaceItem(i, source)) continue;
                int count = Math.min(source.getCount(), Math.min(destination.getMaxStackSize(), source.getMaxStackSize()));
                if (count <= 0) continue;
                destination.setItem(i, source.split(count));
                destination.setChanged();
                if (source.isEmpty()) return;
            }
        }
    }
}
