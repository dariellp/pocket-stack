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

    private record Destination(Container inventory, BlockPos pos, boolean barrel) {}

    private static final class Scan {
        final List<Destination> destinations = new ArrayList<>();
        boolean excluded;
        boolean inaccessible;
    }

    private static Scan nearby(ServerPlayer player, int radius) {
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
        var scan = new Scan();
        var visited = new HashSet<BlockPos>();
        for (var target : candidates) {
            BlockPos pos = target.pos();
            if (!visited.add(pos)) continue;
            if (Exclusions.contains(level, pos)) {
                scan.excluded = true;
                continue;
            }
            if (!(level.getBlockEntity(pos) instanceof RandomizableContainerBlockEntity storage)
                    || !available(player, storage)) {
                scan.inaccessible = true;
                continue;
            }
            var state = storage.getBlockState();
            if (state.getBlock() instanceof ChestBlock chest) {
                boolean paired = state.getValue(ChestBlock.TYPE) != ChestType.SINGLE;
                if (paired) {
                    var other = pos.relative(ChestBlock.getConnectedDirection(state));
                    if (chunks.getChunkNow(other.getX() >> 4, other.getZ() >> 4) == null
                            || !(level.getBlockEntity(other) instanceof ChestBlockEntity partner)
                            || !available(player, partner)) {
                        scan.inaccessible = true;
                        continue;
                    }
                    visited.add(other);
                }
                Container joined = ChestBlock.getContainer(chest, state, level, pos, false);
                if (joined != null && (!paired || joined.getContainerSize() == 54)) scan.destinations.add(new Destination(joined, pos, false));
                else scan.inaccessible = true;
            } else {
                scan.destinations.add(new Destination(storage, pos, true));
            }
        }
        return scan;
    }

    // Work on the server thread. Verify each slot independently against the click-time snapshot.
    static Feedback run(ServerPlayer player, ItemStack[] snapshot, int radius) {
        var result = new Feedback(false);
        if (!player.isAlive() || player.isSpectator() || player.containerMenu != player.inventoryMenu
                || !player.containerMenu.getCarried().isEmpty()) return result.reason("Stack stopped • Inventory in use");
        var scan = nearby(player, radius);
        if (scan.destinations.isEmpty()) {
            if (scan.inaccessible && scan.excluded) return result.reason("Storage blocked or excluded");
            if (scan.inaccessible) return result.reason("Storage blocked or locked • Check access");
            if (scan.excluded) return result.reason("Storage excluded • Aim at it and press F8");
            return result.reason("No matching storage within " + radius + " blocks");
        }
        var inventory = player.getInventory();
        boolean changed = false;
        for (int index = 0; index < 36; index++) {
            // Give main inventory priority when only a few spaces remain.
            int slot = (index + 9) % 36;
            var stack = inventory.getItem(slot);
            if (snapshot[slot] == null) continue;
            if (stack.isEmpty() || !ItemStack.matches(stack, snapshot[slot])) {
                changed = true;
                continue;
            }
            if (distribute(stack, scan.destinations, result)) result.left += stack.getCount();
            if (stack.isEmpty()) inventory.setItem(slot, ItemStack.EMPTY);
        }
        if (result.moved > 0) {
            inventory.setChanged();
            player.inventoryMenu.broadcastChanges();
        }
        if (result.moved > 0 || result.left > 0) return result;
        if (changed) return result.reason("Items changed • Try again");
        if (scan.inaccessible && scan.excluded) return result.reason("No match \u2022 Some storage blocked or excluded");
        if (scan.inaccessible) return result.reason("No matching items • Some storage unavailable");
        if (scan.excluded) return result.reason("No matching items • Some storage excluded");
        return result.reason("No matching items • Add a sample to storage");
    }

    // Fill existing stacks across all matching containers before using any empty slot.
    private static boolean distribute(ItemStack source, List<Destination> destinations, Feedback result) {
        var seeded = new ArrayList<Destination>();
        for (Destination target : destinations) {
            Container destination = target.inventory();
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
                    result.add(target.pos(), target.barrel(), count);
                    if (source.isEmpty()) return true;
                }
            }
            if (matches) seeded.add(target);
        }
        for (Destination target : seeded) {
            Container destination = target.inventory();
            for (int i = 0; i < destination.getContainerSize(); i++) {
                if (!destination.getItem(i).isEmpty() || !destination.canPlaceItem(i, source)) continue;
                int count = Math.min(source.getCount(), Math.min(destination.getMaxStackSize(), source.getMaxStackSize()));
                if (count <= 0) continue;
                destination.setItem(i, source.split(count));
                destination.setChanged();
                result.add(target.pos(), target.barrel(), count);
                if (source.isEmpty()) return true;
            }
        }
        return !seeded.isEmpty();
    }
}
