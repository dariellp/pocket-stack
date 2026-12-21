package pocket;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.MouseButtonInfo;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.Difficulty;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;

/** Test-only entry point. Use a disposable game directory. */
public final class SurvivalCase {
    public static boolean alt;
    private static int phase, delay, ticks;
    private static CompletableFuture<Void> job;
    private static BlockPos chest;
    private static TestInventory ui;

    // Expose the actual layout and set hover for keyboard input without taking the OS cursor.
    private static final class TestInventory extends InventoryScreen {
        TestInventory(Minecraft mc) { super(mc.player); }
        void click(int x, int y, int button) {
            var event = new MouseButtonEvent(x, y, new MouseButtonInfo(button, alt ? InputConstants.MOD_ALT : 0)); mouseClicked(event, false); mouseReleased(event);
        }
        void stack() { click(leftPos + 148, topPos + 175, InputConstants.MOUSE_BUTTON_LEFT); }
        void shiftedStack() {
            click(leftPos + 148 + Pocket.prefs().offsetX, topPos + 175 + Pocket.prefs().offsetY, InputConstants.MOUSE_BUTTON_LEFT);
        }
        void split(int menuSlot) {
            var s = menu.getSlot(menuSlot);
            click(leftPos + s.x + 7, topPos + s.y + 7, InputConstants.MOUSE_BUTTON_RIGHT);
        }
        void slot(int menuSlot, boolean favorite) {
            var s = menu.getSlot(menuSlot);
            alt = favorite;
            try { click(leftPos + s.x + 7, topPos + s.y + 7, InputConstants.MOUSE_BUTTON_LEFT); }
            finally { alt = false; }
        }
        void drop(int menuSlot) {
            hoveredSlot = menu.getSlot(menuSlot);
            keyPressed(new KeyEvent(InputConstants.KEY_Q, 'q', 0));
        }
    }

    private static void check(boolean value, String label) {
        if (!value) throw new AssertionError(label);
        System.out.println("[PocketSmoke] PASS " + label);
    }

    private static void settingsClick(net.minecraft.client.gui.screens.Screen page, boolean right, int dx, int dy) {
        int x = page.width / 2 + (right ? 4 : -154) + dx;
        int y = Math.max(2, (page.height - 218) / 2) + dy;
        var ev = new MouseButtonEvent(x, y, new MouseButtonInfo(InputConstants.MOUSE_BUTTON_LEFT,0)); page.mouseClicked(ev, false); page.mouseReleased(ev);
    }

    private static void server(Minecraft mc, Consumer<ServerPlayer> action) {
        var host = mc.getSingleplayerServer();
        var id = mc.player.getUUID();
        job = CompletableFuture.runAsync(() -> action.accept(host.getPlayerList().getPlayer(id)), host);
    }

    private static void setup(ServerPlayer p) {
        var world = p.level();
        var base = new BlockPos(p.getBlockX(), 285, p.getBlockZ());
        world.setBlockAndUpdate(base.below(), Blocks.STONE.defaultBlockState());
        p.teleportTo(base.getX() + 0.5, base.getY(), base.getZ() + 0.5);
        chest = base.offset(18, 0, 0);
        world.setBlockAndUpdate(chest.above(), Blocks.AIR.defaultBlockState());
        world.setBlockAndUpdate(chest, Blocks.CHEST.defaultBlockState());
        var storage = (Container) world.getBlockEntity(chest);
        storage.setItem(0, new ItemStack(Items.STONE, 60));
        var bag = p.getInventory();
        bag.setItem(0, new ItemStack(Items.STONE, 7));
        bag.setItem(9, new ItemStack(Items.STONE, 13));
        bag.setItem(10, new ItemStack(Items.STONE, 5));
        bag.setItem(11, new ItemStack(Items.DIRT, 3));
        p.inventoryMenu.broadcastChanges();
    }

    private static void verify(ServerPlayer p, int total, int hand, int main, String label) {
        var storage = (Container) p.level().getBlockEntity(chest);
        var bag = p.getInventory();
        check(storage.countItem(Items.STONE) == total && storage.getItem(0).getCount() == Math.min(total, 64)
                && bag.getItem(0).getCount() == hand && bag.getItem(9).getCount() == main
                && bag.getItem(10).getCount() == 5 && bag.getItem(11).getCount() == 3
                && bag.countItem(Items.STONE) + total == 85 && p.inventoryMenu.getCarried().isEmpty(),
                label + " chest=" + storage.countItem(Items.STONE) + " hand=" + bag.getItem(0).getCount()
                        + " main=" + bag.getItem(9).getCount() + " favorite=" + bag.getItem(10).getCount());
    }

    private static void finish(Minecraft mc) {
        phase = -1;
        alt = false;
        try {
            if (mc.level != null) {
                mc.disconnectWithSavingScreen();
            }
        } finally {
            mc.stop();
        }
    }

    public static void tick(Minecraft mc) {
        if (phase < 0) return;
        try {
            if (++ticks > 4800) throw new AssertionError("Timeout in stage " + phase + " / " + mc.gui.screen());
            if (delay-- > 0) return;
            if (job != null) {
                if (!job.isDone()) return;
                job.join();
                job = null;
            }
            var p = mc.player;
            var bag = p == null ? null : p.getInventory();
            switch (phase) {
                case 0 -> {
                    if (!(mc.gui.screen() instanceof TitleScreen) || mc.gui.overlay() != null) return;
                    mc.options.pauseOnLostFocus = false;
                    phase = 1;
                    var name = "PocketSmoke-" + System.currentTimeMillis();
                    System.out.println("[PocketSmoke] Starting " + name);
                    var settings = new LevelSettings(name, GameType.SURVIVAL, new LevelSettings.DifficultySettings(Difficulty.PEACEFUL, false, false), false, WorldDataConfiguration.DEFAULT);
                    mc.createWorldOpenFlows().createFreshLevel(name, settings, new WorldOptions(2173L, false, false),
                            WorldPresets::createNormalWorldDimensions, mc.gui.screen());
                    return;
                }
                case 1 -> {
                    if (p == null || mc.gui.screen() != null || mc.getSingleplayerServer() == null || p.tickCount < 15) return;
                    server(mc, SurvivalCase::setup);
                }
                case 2 -> {
                    if (bag.getItem(9).getCount() != 13 || p.getBlockY() != 285 || mc.gui.screen() != null) return;
                    var prefs = Pocket.prefs();
                    prefs.range = 12;
                    prefs.hotbar = false;
                    prefs.active = prefs.button = prefs.favorites = prefs.guard = prefs.feedback = true;
                    prefs.offsetX = prefs.offsetY = 0;
                    ui = new TestInventory(mc);
                    mc.gui.setScreen(ui);
                }
                case 3 -> {
                    ui.slot(10, true);
                    check(Pocket.favorite(10) && p.inventoryMenu.getCarried().isEmpty()
                            && bag.getItem(10).getCount() == 5, "Alt+left marks one main stack without pickup");
                    ui.drop(10);
                    check(bag.getItem(10).getCount() == 5, "inventory Q blocked");
                }
                case 4 -> {
                    net.minecraft.client.Screenshot.grab(mc.gameDirectory, "inventory.png", mc.gameRenderer.mainRenderTarget(), 1, ignored -> {});
                    ui.slot(10, false);
                    check(p.inventoryMenu.getCarried().getCount() == 5 && Pocket.holdingFavorite(), "favorite pickup");
                    ui.click(1, 1, InputConstants.MOUSE_BUTTON_LEFT);
                    check(p.inventoryMenu.getCarried().isEmpty() && bag.getItem(10).getCount() == 5
                            && Pocket.favorite(10), "outside click returns favorite to origin");
                }
                case 5 -> {
                    ui.slot(10, false);
                    ui.slot(12, false);
                    check(!Pocket.favorite(10) && Pocket.favorite(12) && bag.getItem(12).getCount() == 5,
                            "favorite follows moved stack");
                }
                case 6 -> {
                    ui.slot(12, false);
                    ui.slot(10, false);
                    check(Pocket.favorite(10) && !Pocket.favorite(12), "favorite moved back");
                    ui.stack();
                }
                case 7 -> {
                    check(Pocket.status().contains("No matching"), "12-block button dispatched, excluded chest at 18");
                    server(mc, host -> verify(host, 60, 7, 13, "short range"));
                }
                case 8 -> {
                    Pocket.prefs().range = 22;
                    ui.stack();
                }
                case 9 -> {
                    server(mc, host -> verify(host, 73, 7, 0, "22-block button, hotbar excluded, overflow"));
                }
                case 10 -> {
                    check(bag.getItem(9).isEmpty() && bag.getItem(0).getCount() == 7, "client synchronized");
                    ui.slot(36, true);
                    check(Pocket.favorite(0) && p.inventoryMenu.getCarried().isEmpty(), "Alt+left on hotbar");
                    mc.gui.setScreen(null);
                    mc.gameMode.dropItem(p, false);
                    mc.gameMode.dropItem(p, true);
                    check(bag.getItem(0).getCount() == 7, "gameplay single and whole-stack drops blocked");
                    KeyMapping.click(InputConstants.Type.KEYBOARD.getOrCreate(InputConstants.KEY_F)); // F
                }
                case 11 -> {
                    check(bag.getItem(0).getCount() == 7 && p.getOffhandItem().isEmpty() && Pocket.favorite(0),
                            "gameplay offhand key retains selected favorite");
                    Pocket.prefs().hotbar = true;
                    ui = new TestInventory(mc);
                    mc.gui.setScreen(ui);
                }
                case 12 -> ui.stack();
                case 13 -> server(mc, host -> verify(host, 73, 7, 0, "hotbar enabled, favorite retained"));
                case 14 -> {
                    ui.slot(36, true);
                    check(!Pocket.favorite(0) && p.inventoryMenu.getCarried().isEmpty(), "Alt+left removes favorite");
                    ui.stack();
                }
                case 15 -> server(mc, host -> verify(host, 80, 0, 0, "hotbar enabled, unfavorited hand stored"));
                case 16 -> {
                    check(mc.gui.screen() == ui && bag.getItem(0).isEmpty() && Pocket.favorite(10), "inventory remains open");
                    ui.split(10);
                    check(bag.getItem(10).getCount() == 2 && Pocket.favorite(10) && Pocket.holdingFavorite()
                            && p.inventoryMenu.getCarried().getCount() == 3, "right-click split protects both halves");
                    ui.click(1, 1, InputConstants.MOUSE_BUTTON_LEFT);
                    check(bag.getItem(10).getCount() == 5 && Pocket.favorite(10) && p.inventoryMenu.getCarried().isEmpty(),
                            "outside click restores split to original stack");
                    mc.gui.setScreen(null);
                }
                case 17 -> {
                    var keys = mc.options.keyMappings.clone();
                    java.util.Arrays.sort(keys);
                    check(java.util.Arrays.asList(keys).containsAll(java.util.List.of(Pocket.STACK, Pocket.OPTIONS)),
                            "both shortcuts present in sorted Controls list");
                    KeyMapping.click(InputConstants.Type.KEYBOARD.getOrCreate(InputConstants.KEY_F8)); // F8
                }
                case 18 -> {
                    net.minecraft.client.Screenshot.grab(mc.gameDirectory, "settings.png", mc.gameRenderer.mainRenderTarget(), 1, ignored -> {});
                    check(mc.gui.screen() instanceof OptionsPage, "F8 opens settings");
                    var page = (OptionsPage) mc.gui.screen();
                    var prefs = Pocket.prefs();
                    settingsClick(page, true, 70, 39);
                    settingsClick(page, false, 70, 140);
                    check(!prefs.hotbar && !prefs.button, "toggle off hotbar and button");
                    settingsClick(page, true, 70, 39);
                    settingsClick(page, false, 70, 140);
                    settingsClick(page, true, 147, 63);
                    settingsClick(page, false, 53, 164);
                    settingsClick(page, true, 118, 164);
                    check(prefs.range == 24 && prefs.hotbar && prefs.button && prefs.offsetX < -38 && prefs.offsetY > 0,
                            "range and position sliders, toggles on");
                    settingsClick(page, true, 70, 207);
                    var saved = Prefs.read();
                    check(mc.gui.screen() == null && saved.range == 24 && saved.offsetX == prefs.offsetX
                            && saved.offsetY == prefs.offsetY && saved.hotbar && saved.button, "Done saves options");
                }
                case 19 -> server(mc, host -> {
                    var level = host.level();
                    var near = chest.offset(-12, 0, 0);
                    level.setBlockAndUpdate(near, Blocks.CHEST.defaultBlockState());
                    var a = (Container) level.getBlockEntity(near);
                    var b = (Container) level.getBlockEntity(chest);
                    b.clearContent();
                    a.setItem(0, new ItemStack(Items.STONE, 60));
                    b.setItem(0, new ItemStack(Items.STONE, 55));
                    var named = new ItemStack(Items.STONE, 6);
                    named.set(DataComponents.CUSTOM_NAME, Component.literal("Keepsake"));
                    host.getInventory().setItem(9, new ItemStack(Items.STONE, 13));
                    host.getInventory().setItem(12, named);
                    host.inventoryMenu.broadcastChanges();
                });
                case 20 -> {
                    if (bag.getItem(9).getCount() != 13 || bag.getItem(12).getCount() != 6) return;
                    check(mc.gui.screen() == null && Pocket.favorite(10), "ready for gameplay key");
                    KeyMapping.click(InputConstants.Type.KEYBOARD.getOrCreate(InputConstants.KEY_K)); // K
                }
                case 21 -> server(mc, host -> {
                    var level = host.level();
                    var a = (Container) level.getBlockEntity(chest.offset(-12, 0, 0));
                    var b = (Container) level.getBlockEntity(chest);
                    var inv = host.getInventory();
                    check(a.getItem(0).getCount() == 64 && b.getItem(0).getCount() == 64
                            && a.countItem(Items.STONE) == 64 && b.countItem(Items.STONE) == 64
                            && inv.getItem(9).isEmpty() && inv.getItem(10).getCount() == 5,
                            "K fills both partial chests before using empty slots");
                    check(inv.getItem(12).getCount() == 6 && inv.getItem(12).has(DataComponents.CUSTOM_NAME),
                            "custom-named stone stays in inventory");
                    b.clearContent();
                    a.setItem(0, new ItemStack(Items.STONE, 60));
                    for (int i = 1; i < a.getContainerSize(); i++) a.setItem(i, new ItemStack(Items.GRAVEL, 64));
                    inv.setItem(0, new ItemStack(Items.STONE, 7));
                    inv.setItem(9, new ItemStack(Items.STONE, 13));
                    host.inventoryMenu.broadcastChanges();
                });
                case 22 -> {
                    if (bag.getItem(0).getCount() != 7 || bag.getItem(9).getCount() != 13) return;
                    ui = new TestInventory(mc);
                    mc.gui.setScreen(ui);
                    ui.shiftedStack();
                }
                case 23 -> server(mc, host -> {
                    var level = host.level();
                    var a = (Container) level.getBlockEntity(chest.offset(-12, 0, 0));
                    var b = (Container) level.getBlockEntity(chest);
                    var inv = host.getInventory();
                    check(a.countItem(Items.STONE) == 64 && b.isEmpty() && inv.getItem(0).getCount() == 7
                            && inv.getItem(9).getCount() == 9 && inv.getItem(10).getCount() == 5,
                            "repositioned button fills four spaces from main before hand, skips empty chest");
                });
                case 24 -> {
                    mc.gui.setScreen(null);
                    server(mc, host -> {
                        var level = host.level();
                        var pos = chest.offset(-16, 0, 0);
                        level.setBlockAndUpdate(pos, Blocks.CHEST.defaultBlockState());
                        ((Container) level.getBlockEntity(pos)).setItem(0, new ItemStack(Items.STONE, 5));
                        host.getInventory().setItem(0, ItemStack.EMPTY);
                        host.getInventory().setItem(9, new ItemStack(Items.STONE, 3));
                        host.inventoryMenu.broadcastChanges();
                    });
                }
                case 25 -> {
                    if (bag.getItem(9).getCount() != 3 || !bag.getItem(0).isEmpty()
                            || !mc.level.getBlockState(chest.offset(-16, 0, 0)).is(Blocks.CHEST)) return;
                    check(mc.gui.screen() == null && !p.isShiftKeyDown() && Pocket.favorite(10), "ready for normal reach");
                    Remote.begin(mc, Pocket.snapshot());
                }
                case 26 -> {
                    if (Remote.busy()) return;
                }
                case 27 -> server(mc, host -> {
                    var c = (Container) host.level().getBlockEntity(chest.offset(-16, 0, 0));
                    var inv = host.getInventory();
                    check(c.countItem(Items.STONE) == 8 && inv.getItem(9).isEmpty()
                            && inv.getItem(10).getCount() == 5 && inv.getItem(12).getCount() == 6
                            && host.containerMenu == host.inventoryMenu && host.inventoryMenu.getCarried().isEmpty(),
                            "normal reach stored three at two blocks, kept favorite and named stone, closed menu"
                            + " chest=" + c.countItem(Items.STONE) + " bag=" + inv.getItem(9).getCount());
                });
                case 28 -> {
                    check(mc.gui.screen() == null && bag.getItem(9).isEmpty() && Pocket.favorite(10),
                            "normal reach synchronized back to gameplay");
                    server(mc, host -> {
                        var world = host.level();
                        var base = chest.offset(-18,0,0);
                        var block = base.offset(0,0,2);
                        world.setBlockAndUpdate(block, Blocks.CHEST.defaultBlockState());
                        world.setBlockAndUpdate(block.above(), Blocks.STONE.defaultBlockState());
                        ((Container)world.getBlockEntity(block)).setItem(0, new ItemStack(Items.DIRT, 5));
                        for (int z : new int[]{4,24,25}) {
                            var pos = base.offset(0,0,z);
                            world.setBlockAndUpdate(pos, Blocks.BARREL.defaultBlockState());
                            ((Container)world.getBlockEntity(pos)).setItem(0, new ItemStack(Items.DIRT, z == 4 ? 63 : 60));
                        }
                        var left = base.offset(-3,0,0);
                        var state = Blocks.CHEST.defaultBlockState()
                                .setValue(net.minecraft.world.level.block.ChestBlock.FACING, net.minecraft.core.Direction.NORTH);
                        var type = net.minecraft.world.level.block.ChestBlock.TYPE;
                        world.setBlock(left, state.setValue(type, net.minecraft.world.level.block.state.properties.ChestType.LEFT), 2);
                        world.setBlock(left.east(), state.setValue(type, net.minecraft.world.level.block.state.properties.ChestType.RIGHT), 2);
                        var side = (Container)world.getBlockEntity(left);
                        side.setItem(0, new ItemStack(Items.SAND, 63));
                        for (int i=1;i<27;i++) side.setItem(i,new ItemStack(Items.GRAVEL,64));
                        host.getInventory().setItem(9,new ItemStack(Items.SAND,8));
                        host.getInventory().setItem(11,new ItemStack(Items.DIRT,9));
                        host.inventoryMenu.broadcastChanges();
                    });
                }
                case 29 -> {
                    if (bag.getItem(9).getCount()!=8 || bag.getItem(11).getCount()!=9) return;
                    KeyMapping.click(InputConstants.Type.KEYBOARD.getOrCreate(InputConstants.KEY_K));
                }
                case 30 -> server(mc, host -> {
                    var world = host.level();
                    var base = chest.offset(-18,0,0);
                    var first = (Container)world.getBlockEntity(base.offset(-3,0,0));
                    var second = (Container)world.getBlockEntity(base.offset(-2,0,0));
                    check(first.countItem(Items.SAND)==64 && second.countItem(Items.SAND)==7
                            && host.getInventory().getItem(9).isEmpty(), "double chest accepts overflow in opposite half");
                    int[] counts = java.util.stream.IntStream.of(2,4,24,25).map(z ->
                            ((Container)world.getBlockEntity(base.offset(0,0,z))).countItem(Items.DIRT)).toArray();
                    check(java.util.Arrays.equals(counts,new int[]{5,68,64,60}) && host.getInventory().getItem(11).isEmpty(),
                            "blocked chest skipped, barrels at 4 and 24 used, 25 excluded " + java.util.Arrays.toString(counts));
                });
                case 31 -> {
                    ui = new TestInventory(mc);
                    mc.gui.setScreen(ui);
                }
                case 32 -> {
                    ui.slot(10,false);
                    ui.onClose();
                    check(mc.gui.screen()==null && p.inventoryMenu.getCarried().isEmpty() && bag.getItem(10).getCount()==5
                            && Pocket.favorite(10), "closing inventory restores held favorite");
                    server(mc, host -> {
                        check(host.getInventory().getItem(10).getCount()==5 && host.inventoryMenu.getCarried().isEmpty(),
                                "server confirms favorite after close");
                    });
                }
                case 33 -> {
                    System.out.println("[PocketSmoke] PASS ALL");
                    finish(mc);
                    return;
                }
                default -> throw new AssertionError("Invalid stage");
            }
            phase++;
            delay = 8;
        } catch (Throwable error) {
            System.out.println("[PocketSmoke] FAIL stage=" + phase + " " + error);
            error.printStackTrace(System.out);
            finish(mc);
        }
    }
}



