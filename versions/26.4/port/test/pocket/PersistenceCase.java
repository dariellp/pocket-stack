package pocket;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.world.Container;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;

/** Three separate client processes, one disposable game directory, two worlds. */
final class PersistenceCase {
    static final String pass = System.getProperty("pocketstack.pass", "");
    static final BlockPos chest = new BlockPos(0, 285, 2);
    static int step, ticks, wait;
    static java.util.concurrent.CompletableFuture<Void> task;

    static void check(boolean ok, String label) {
        if (!ok) throw new AssertionError(pass + " " + label);
        System.out.println("[PocketSmoke] PASS " + pass + " " + label);
    }

    static void server(Minecraft mc, java.util.function.Consumer<net.minecraft.server.level.ServerPlayer> action) {
        var host = mc.getSingleplayerServer();
        var id = mc.player.getUUID();
        task = java.util.concurrent.CompletableFuture.runAsync(
                () -> action.accept(host.getPlayerList().getPlayer(id)), host);
    }

    static void stop(Minecraft mc) {
        step = -1;
        try { if (mc.level != null) mc.disconnectWithSavingScreen(); }
        finally { mc.stop(); }
    }

    static void tick(Minecraft mc) {
        if (step < 0) return;
        try {
            if (++ticks > 2400) throw new AssertionError(pass + " timeout " + step + " " + mc.gui.screen());
            if (wait-- > 0) return;
            if (task != null) {
                if (!task.isDone()) return;
                task.join();
                task = null;
            }
            boolean restore = pass.equals("restore");
            var p = mc.player;
            var bag = p == null ? null : p.getInventory();
            switch (step) {
                case 0 -> {
                    if (restore) break;
                    if (!(mc.gui.screen() instanceof TitleScreen) || mc.gui.overlay() != null) return;
                    var name = pass.equals("seed") ? "Pocket-A" : "Pocket-B";
                    var settings = new LevelSettings(name, GameType.SURVIVAL,
                            new LevelSettings.DifficultySettings(Difficulty.PEACEFUL, false, false), false, WorldDataConfiguration.DEFAULT);
                    mc.createWorldOpenFlows().createFreshLevel(name, settings, new WorldOptions(2173L, false, false),
                            WorldPresets::createNormalWorldDimensions, mc.gui.screen());
                }
                case 1 -> {
                    if (p == null || mc.getSingleplayerServer() == null || mc.gui.screen() != null || p.tickCount < 12) return;
                    String world = mc.getSingleplayerServer().getWorldData().getLevelName();
                    check(world.equals(pass.equals("isolated") ? "Pocket-B" : "Pocket-A"), "correct world");
                    if (!restore) server(mc, host -> {
                        var level = host.level();
                        level.setBlockAndUpdate(new BlockPos(0,284,0), Blocks.STONE.defaultBlockState());
                        host.teleportTo(0.5,285,0.5);
                        level.setBlockAndUpdate(chest, Blocks.CHEST.defaultBlockState());
                        ((Container)level.getBlockEntity(chest)).setItem(0,new ItemStack(Items.TORCH,1));
                        host.getInventory().setItem(9,new ItemStack(Items.TORCH,2));
                        host.getInventory().setItem(40,new ItemStack(Items.SHIELD));
                        host.inventoryMenu.broadcastChanges();
                    });
                }
                case 2 -> {
                    if (p.tickCount < 75 || bag.getItem(9).getCount()!=2 || !bag.getItem(40).is(Items.SHIELD)
                            || !mc.level.getBlockState(chest).is(Blocks.CHEST)) return;
                    check(Pocket.favorite(9)==restore && Pocket.favorite(40)==restore, "inventory and offhand marks");
                    check(Exclusions.contains(mc.level,chest)==restore,"chest exclusion");
                    if (!restore) {
                        if (pass.equals("seed")) {
                            Pocket.mark(9,true);
                            Pocket.mark(40,true);
                            Exclusions.toggle(mc.level,chest);
                            check(Pocket.favorite(9)&&Pocket.favorite(40)&&Exclusions.contains(mc.level,chest),"saved choices");
                        }
                        System.out.println("[PocketSmoke] PASS ALL");
                        stop(mc);
                        return;
                    }
                    server(mc,host -> {
                        host.getInventory().getItem(9).consume(1,host);
                        host.inventoryMenu.broadcastChanges();
                    });
                }
                case 3 -> {
                    if (bag.getItem(9).getCount()!=1) return;
                    check(Pocket.favorite(9),"partly used stack still marked");
                    server(mc,host -> {
                        host.getInventory().getItem(9).consume(1,host);
                        host.getOffhandItem().hurtAndBreak(500,host,InteractionHand.OFF_HAND);
                        host.inventoryMenu.broadcastChanges();
                    });
                }
                case 4 -> {
                    if (!bag.getItem(9).isEmpty() || !bag.getItem(40).isEmpty()) return;
                    wait=4;
                }
                case 5 -> server(mc,host -> {
                    host.getInventory().setItem(9,new ItemStack(Items.TORCH,2));
                    host.getInventory().setItem(40,new ItemStack(Items.SHIELD));
                    host.inventoryMenu.broadcastChanges();
                });
                case 6 -> {
                    if (bag.getItem(9).getCount()!=2 || !bag.getItem(40).is(Items.SHIELD)) return;
                    check(!Pocket.favorite(9)&&!Pocket.favorite(40),"consumed and broken replacements unmarked");
                    System.out.println("[PocketSmoke] PASS ALL");
                    stop(mc);
                    return;
                }
            }
            step++;
        } catch (Throwable failure) {
            System.out.println("[PocketSmoke] FAIL " + failure);
            failure.printStackTrace(System.out);
            stop(mc);
        }
    }
}
