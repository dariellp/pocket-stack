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
    private static int phase, delay, ticks, handWait;
    private static CompletableFuture<Void> job;
    private static BlockPos chest;
    private static TestInventory ui;

    // Expose the actual layout and set hover for keyboard input without taking the OS cursor.
    private static final class TestInventory extends InventoryScreen {
        TestInventory(Minecraft mc) { super(mc.player); }
        void click(int x, int y, int button) {
            var event = new MouseButtonEvent(x, y, new MouseButtonInfo(button, alt ? InputConstants.MOD_ALT : 0)); Smoke.hover(event.x(), event.y()); mouseClicked(event, false); mouseReleased(event);
        }
        void stack() { click(leftPos + 148, topPos + 175, InputConstants.MOUSE_BUTTON_LEFT); }
        void shiftedStack() {
            click(leftPos + 148 + Pocket.prefs().offsetX, topPos + 175 + Pocket.prefs().offsetY, InputConstants.MOUSE_BUTTON_LEFT);
        }
        int stackX() { return Actions.buttonX(this, leftPos, topPos); }
        int stackY() { return Actions.buttonY(this, leftPos, topPos); }
        void book() { click(leftPos+113, height/2-13, InputConstants.MOUSE_BUTTON_LEFT); }

        void openBookTest() {
            var prefs=Pocket.prefs();
            prefs.compact=true;
            prefs.offsetX=-160;
            prefs.offsetY=-90;
            int original=leftPos;
            check(stackX()+20<=leftPos,"compact button starts to left of inventory");
            book();
            check(leftPos>original,"recipe book moved inventory");
            check(stackX()>=leftPos+178 && stackX()+20<=width && stackY()==topPos+79,
                    "compact button clears book and grid at "+width+"x"+height);
            check(!Actions.click(this,leftPos,topPos,leftPos-12,stackY()+5,null,false),
                    "covered position is not clickable");
            click(stackX()+7,stackY()+7,InputConstants.MOUSE_BUTTON_LEFT);
        }
        void closeBookTest() {
            var prefs=Pocket.prefs();
            prefs.compact=false;
            check((stackX()>=leftPos+178 || stackY()>=topPos+166)
                    && stackX()+48<=width && stackY()+16<=height,"full button has safe fallback");
            prefs.compact=true;
            book();
            check(stackX()+20<=leftPos && prefs.offsetX==-160 && prefs.offsetY==-90,
                    "closing book restores left position without changing settings");
            prefs.compact=false;
            prefs.offsetX=prefs.offsetY=0;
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
            var s = menu.getSlot(menuSlot);
            Smoke.hover(leftPos+s.x+7, topPos+s.y+7);
            keyPressed(new KeyEvent(InputConstants.KEY_Q, 'q', 0, false));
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
                    if (Boolean.getBoolean("pocketstack.testModMenu")) {
                        var title=mc.gui.screen();
                        var type=Class.forName("com.terraformersmc.modmenu.gui.ModsScreen");
                        var parent=(net.minecraft.client.gui.screens.Screen)type.getConstructor(
                                net.minecraft.client.gui.screens.Screen.class).newInstance(title);
                        mc.gui.setScreen(parent);
                        type.getMethod("safelyOpenConfigScreen",String.class).invoke(parent,"pocketstack");
                        check(mc.gui.screen() instanceof OptionsPage,"Mod Menu opens Pocket Stack from title screen");
                        mc.gui.screen().onClose();
                        check(mc.gui.screen()==parent,"closing settings returns to Mod Menu");
                        mc.gui.setScreen(title);
                    }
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
                    check(new Feedback(true).reason("No matching items • Add a sample to storage").text(false)
                            .equals("No matching items"),"minimal feedback skips extra hint");
                    ui.openBookTest();
                    phase=59;
                }
                case 60 -> {
                    check(Pocket.status().contains("No matching"),"relocated button dispatches stack");
                    net.minecraft.client.Screenshot.grab(mc.gameDirectory, "book-open.png", mc.gameRenderer.mainRenderTarget(), 1, ignored -> {});
                    ui.closeBookTest();
                    phase=61;
                }
                case 62 -> {
                    phase=3;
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
                    // The two slot updates and the client mark can land on separate ticks.
                    // Log any intermediate state and keep the final assertion bounded.
                    if ((p.getOffhandItem().isEmpty() || !bag.getItem(0).isEmpty()
                            || !Pocket.favorite(40) || Pocket.favorite(0)) && handWait++ < 10) {
                        System.out.println("[PocketSmoke] F waiting tick="+handWait+" main="+bag.getItem(0)
                                +" off="+p.getOffhandItem()+" marks="+Pocket.favorite(0)+"/"+Pocket.favorite(40));
                        return;
                    }
                    handWait=0;
                    check(bag.getItem(0).isEmpty() && p.getOffhandItem().getCount() == 7
                            && Pocket.favorite(40) && !Pocket.favorite(0), "F moves favorite to offhand");
                    KeyMapping.click(InputConstants.Type.KEYBOARD.getOrCreate(InputConstants.KEY_F));
                }
                case 12 -> {
                    if ((bag.getItem(0).isEmpty() || !p.getOffhandItem().isEmpty()
                            || !Pocket.favorite(0) || Pocket.favorite(40)) && handWait++ < 10) return;
                    check(bag.getItem(0).getCount()==7 && p.getOffhandItem().isEmpty()
                            && Pocket.favorite(0) && !Pocket.favorite(40), "F returns marker to main hand");
                    Pocket.prefs().hotbar = true;
                    ui = new TestInventory(mc);
                    mc.gui.setScreen(ui);
                    ui.stack();
                }
                case 13 -> server(mc, host -> verify(host, 73, 7, 0, "hotbar enabled, favorite retained"));
                case 14 -> {
                    ui.slot(36, true);
                    check(!Pocket.favorite(0) && p.inventoryMenu.getCarried().isEmpty(), "Alt+left removes favorite");
                    ui.stack();
                }
                case 15 -> server(mc, host -> verify(host, 80, 0, 0, "hotbar enabled, unfavorited hand stored"));
                case 16 -> {
                    check(mc.gui.screen() == ui && bag.getItem(0).isEmpty() && Pocket.favorite(10), "inventory remains open");
                    ui.slot(10, false);
                    for (int step = 0; step < 3; step++)
                        mc.gameMode.handleContainerInput(p.containerMenu.containerId, step == 1 ? 13 : -999, step,
                                net.minecraft.world.inventory.ContainerInput.QUICK_CRAFT, p);
                    check(Pocket.favorite(13) && bag.getItem(13).getCount() == 5 && !Pocket.favorite(10)
                            && p.inventoryMenu.getCarried().isEmpty(), "drag placement retains original favorite");
                    ui.slot(13, false);
                    ui.slot(10, false);
                    ui.split(10);
                    check(bag.getItem(10).getCount() == 2 && Pocket.favorite(10) && !Pocket.carrying()
                            && p.inventoryMenu.getCarried().getCount() == 3, "split leaves only original marked");
                    ui.slot(10, false);
                    check(bag.getItem(10).getCount() == 5 && Pocket.favorite(10) && p.inventoryMenu.getCarried().isEmpty(),
                            "merged portion leaves original marked");
                    ui.slot(10, false);
                    ui.split(13);
                    check(bag.getItem(13).getCount() == 1 && !Pocket.favorite(13)
                            && Pocket.carrying() && p.inventoryMenu.getCarried().getCount() == 4,
                            "placing one leaves only cursor marked");
                    ui.slot(45, false);
                    check(Pocket.favorite(40) && p.getOffhandItem().getCount() == 4, "place favorite in offhand");
                    ui.slot(45, true);
                    check(!Pocket.favorite(40) && p.inventoryMenu.getCarried().isEmpty(), "unmark offhand");
                    ui.slot(45, true);
                    ui.drop(45);
                    check(Pocket.favorite(40) && p.getOffhandItem().getCount() == 4, "Alt-click offhand protects Q");
                    ui.slot(45, false);
                    ui.slot(10, false);
                    ui.slot(13, false);
                    ui.slot(10, false);
                    check(Pocket.favorite(10) && bag.getItem(10).getCount() == 5 && !Pocket.favorite(40)
                            && p.inventoryMenu.getCarried().isEmpty(), "rapid favorite moves conserve count and marker");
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
                    settingsClick(page, true, 70, 73);
                    check(!prefs.hotbar,"toggle off hotbar");
                    settingsClick(page, true, 70, 73);
                    settingsClick(page, true, 147, 97);
                    settingsClick(page, false, 145, 30);
                    settingsClick(page, false, 95, 73);
                    check(prefs.feedback && !prefs.detailed,"minimal notifications");
                    settingsClick(page, false, 95, 73);
                    Smoke.sounds=Smoke.sparks=0;
                    var silent=new Feedback(false);
                    silent.add(chest,false,1);
                    silent.show(mc);
                    check(!prefs.feedback && Pocket.status().isEmpty() && Smoke.sounds==0 && Smoke.sparks==0,"notifications off");
                    settingsClick(page, false, 95, 73);
                    settingsClick(page, false, 66, 97);
                    settingsClick(page, true, 66, 97);
                    check(prefs.feedback && prefs.detailed && !prefs.sound && !prefs.highlights,"detailed text without effects");
                    settingsClick(page, false, 66, 97);
                    settingsClick(page, true, 66, 97);
                    check(prefs.volume==55 && prefs.outlines && prefs.aimLabel,"new feedback defaults");
                    settingsClick(page, false, 75, 121);
                    settingsClick(page, true, 70, 121);
                    check(prefs.volume==50 && Smoke.sounds==1 && Smoke.volume==0.5F,"preview uses 50 percent chime");
                    settingsClick(page,false,2,121);
                    settingsClick(page,true,70,121);
                    check(prefs.volume==0 && Smoke.sounds==1,"zero volume silences preview");
                    settingsClick(page,false,75,121);
                    settingsClick(page,false,65,145);
                    settingsClick(page,true,65,145);
                    check(!prefs.outlines&&!prefs.aimLabel,"outline and aim icon can be disabled");
                    settingsClick(page,false,65,145);
                    settingsClick(page,true,65,145);
                    phase=49;
                }
                case 50 -> {
                    net.minecraft.client.Screenshot.grab(mc.gameDirectory, "feedback.png", mc.gameRenderer.mainRenderTarget(), 1, ignored -> {});
                    var page=(OptionsPage)mc.gui.screen();
                    var prefs=Pocket.prefs();
                    settingsClick(page, true, 80, 30);
                    settingsClick(page, false, 70, 73);
                    settingsClick(page, true, 70, 73);
                    check(!prefs.button && prefs.compact,"button hidden and compact mode enabled");
                    settingsClick(page, false, 70, 73);
                    settingsClick(page, false, 140, 121);
                    check(prefs.offsetX==-78 && prefs.offsetY==0,"compact button centered");
                    settingsClick(page, true, 70, 73);
                    settingsClick(page, false, 53, 97);
                    settingsClick(page, true, 118, 97);
                }
                case 51 -> {
                    net.minecraft.client.Screenshot.grab(mc.gameDirectory, "button.png", mc.gameRenderer.mainRenderTarget(), 1, ignored -> {});
                    var page=(OptionsPage)mc.gui.screen();
                    var prefs=Pocket.prefs();
                    phase=18;
                    check(prefs.range == 24 && prefs.hotbar && prefs.button && prefs.offsetX < -38 && prefs.offsetY > 0,
                            "range and position sliders, toggles on");
                    settingsClick(page, true, 70, 207);
                    var saved = Prefs.read();
                    check(mc.gui.screen() == null && saved.range == 24 && saved.offsetX == prefs.offsetX
                            && saved.offsetY == prefs.offsetY && saved.hotbar && saved.button && saved.detailed && saved.sound && saved.volume==50 && saved.outlines && saved.aimLabel && saved.highlights && !saved.compact, "Done saves options");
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
                    Smoke.sounds=Smoke.sparks=0;
                    KeyMapping.click(InputConstants.Type.KEYBOARD.getOrCreate(InputConstants.KEY_K)); // K
                }
                case 21 -> {
                    check(Pocket.status().equals("Stored 13 items • 2 chests"),"unique destinations: "+Pocket.status());
                    check(Smoke.sounds==1 && Smoke.volume==0.5F && Smoke.sparks==8, "one sound and four sparks per destination: "+Smoke.sounds+"/"+Smoke.sparks);
                    server(mc, host -> {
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
                }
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
                    var blocked = new ItemStack[36];
                    blocked[9]=inv.getItem(9).copy();
                    var full = Deposit.run(host,blocked,24);
                    check(full.moved==0 && full.left==9 && full.targets.isEmpty()
                            && full.text(true).equals("Matching storage full • 9 left"), "full storage counts only eligible items");
                });
                case 24 -> {
                    check(Pocket.status().equals("Stored 4 items • 1 chest • 16 left (full)"),
                            "only matching leftovers counted: " + Pocket.status());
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
                    Smoke.sounds=Smoke.sparks=0;
                    Remote.begin(mc, Pocket.snapshot());
                    phase=26; delay=0; return;
                }
                case 26 -> {
                    // Inject a client-side correction during the confirmation window.
                    // No fabricated inventory packets go to the server.
                    if (!bag.getItem(9).isEmpty() && Remote.busy()) return;
                    check(Remote.busy() && p.containerMenu!=p.inventoryMenu,"transfer awaiting confirmation");
                    var saved=bag.getItem(9);
                    try {
                        bag.setItem(9,new net.minecraft.world.item.ItemStack(Items.STONE,3));
                        Remote.sync(p.containerMenu.containerId);
                        Remote.tick(mc);
                        check(!Remote.busy() && Pocket.status().contains("corrected")
                                && Smoke.sounds==0 && Smoke.sparks==0,"correction stops without false success");
                    } finally {
                        bag.setItem(9,saved);
                        if(p.containerMenu!=p.inventoryMenu)p.closeContainer();
                    }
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
                    var left = chest.offset(-21,0,0);
                    var right = chest.offset(-20,0,0);
                    if (!mc.level.getBlockState(left).is(Blocks.CHEST)) return;
                    if (!Pocket.status().isEmpty()) return;
                    // Look toward the seam of the two chests without moving the desktop cursor.
                    p.setYRot(90F);
                    p.setXRot(25F);
                    Smoke.red=Smoke.green=0;
                    Exclusions.toggle(mc.level, left);
                    check(Smoke.red==0,"outline waits until the next gameplay tick");
                    check(Exclusions.contains(mc.level, left) && Exclusions.contains(mc.level, right),
                            "excluding one half protects both");
                    check(!Prefs.read().excluded.isEmpty(), "exclusion saved");
                    server(mc, host -> {
                        ItemStack[] onlySand = new ItemStack[36];
                        onlySand[9] = host.getInventory().getItem(9).copy();
                        String result = Deposit.run(host, onlySand, 24).text(true);
                        check(host.getInventory().getItem(9).getCount() == 8 && result.contains("excluded"),
                                "excluded storage skipped with feedback, sand=" + host.getInventory().getItem(9).getCount() + ", " + result);
                    });
                }
                case 30 -> {
                    var right = chest.offset(-20,0,0);
                    check(Smoke.red>0 && Smoke.redMin < right.getX() && Smoke.redMax > right.getX()+0.9,
                            "red outline spans both chest halves, particles="+Smoke.red);
                    check(Exclusions.aimIconVisible(mc) && Pocket.status().isEmpty(),
                            "excluded aim shows an icon without sending a notification");
                    net.minecraft.client.Screenshot.grab(mc.gameDirectory,"excluded.png",mc.gameRenderer.mainRenderTarget(),1,ignored->{});
                    var savedHit = mc.hitResult;
                    try {
                        mc.hitResult = null;
                        check(!Exclusions.aimIconVisible(mc),"look away hides icon before next tick");
                    } finally { mc.hitResult = savedHit; }
                    Exclusions.toggle(mc.level, right);
                    check(!Exclusions.aimIconVisible(mc) && Pocket.status().isEmpty(),"rapid include clears icon silently");
                    Smoke.red=0;
                    Exclusions.toggle(mc.level, right);
                    check(Pocket.status().isEmpty(),"rapid exclude stays silent");
                    phase=69; delay=65; return;
                }
                case 69 -> {
                    check(Smoke.red==288,"red outline fades after three seconds");
                    check(Exclusions.aimIconVisible(mc) && Pocket.status().isEmpty(),"aim icon remains when particles fade");
                    net.minecraft.client.Screenshot.grab(mc.gameDirectory,"aim-icon.png",mc.gameRenderer.mainRenderTarget(),1,ignored->{});
                    Pocket.prefs().aimLabel=false;
                    Exclusions.tick(mc);
                    check(!Exclusions.aimIconVisible(mc), "aim icon setting hides marker");
                    Pocket.prefs().aimLabel=true;
                    var right = chest.offset(-20,0,0);
                    Exclusions.toggle(mc.level, right);
                    check(!Exclusions.contains(mc.level, right) && !Exclusions.contains(mc.level, chest.offset(-21,0,0)),
                            "include from opposite half");
                    phase=70; delay=10; return;
                }
                case 70 -> {
                    check(!Exclusions.aimIconVisible(mc) && Pocket.status().isEmpty(),"included chest has no icon or reminder");
                    net.minecraft.client.Screenshot.grab(mc.gameDirectory,"included.png",mc.gameRenderer.mainRenderTarget(),1,ignored->{});
                    phase=30;
                    KeyMapping.click(InputConstants.Type.KEYBOARD.getOrCreate(InputConstants.KEY_K));
                }
                case 31 -> server(mc, host -> {
                    check(Smoke.green>0,"green outline after inclusion");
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
                case 32 -> {
                    check(Pocket.status().equals("Stored 17 items • 3 containers"),
                            "double chest counted once with two barrels: "+Pocket.status());
                    ui = new TestInventory(mc);
                    mc.gui.setScreen(ui);
                }
                case 33 -> {
                    ui.slot(10,false);
                    ui.onClose();
                    check(mc.gui.screen()==null && p.inventoryMenu.getCarried().isEmpty() && bag.getItem(10).getCount()==5
                            && Pocket.favorite(10), "closing inventory restores held favorite");
                    server(mc, host -> {
                        check(host.getInventory().getItem(10).getCount()==5 && host.inventoryMenu.getCarried().isEmpty(),
                                "server confirms favorite after close");
                    });
                }
                case 34 -> {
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



