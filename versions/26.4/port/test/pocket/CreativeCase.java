package pocket;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.MouseButtonInfo;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.Difficulty;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;

/** Isolated Creative test. Never bundled in release builds. */
public final class CreativeCase {
    public static boolean alt;
    private static int phase, delay, ticks;
    private static CompletableFuture<Void> job;
    private static BlockPos chest;
    private static Creative ui;

    private static final class Creative extends CreativeModeInventoryScreen {
        Creative(Minecraft mc) { super(mc.player, mc.level.enabledFeatures(), false); }
        void click(int x, int y) { var event = new MouseButtonEvent(x, y, new MouseButtonInfo(InputConstants.MOUSE_BUTTON_LEFT, alt ? InputConstants.MOD_ALT : 0)); Smoke.hover(event.x(), event.y()); mouseClicked(event, false); mouseReleased(event); }
        void stack(){click(leftPos+158,topPos+15);}
        void movedButton(){click(leftPos+135,topPos+42);}
        void split(int id){
            var s=Smoke.creativeSlot(menu, id);
            var event = new MouseButtonEvent(leftPos+s.x+7, topPos+s.y+7, new MouseButtonInfo(InputConstants.MOUSE_BUTTON_RIGHT, alt ? InputConstants.MOD_ALT : 0)); Smoke.hover(event.x(), event.y()); mouseClicked(event, false); mouseReleased(event);
        }
        void inventoryTab() {
            click(leftPos + imageWidth - 13, topPos + imageHeight + 15);
            check(isInventoryOpen(), "opened Creative inventory tab");
        }
        void slot(int id, boolean toggle) {
            var s = Smoke.creativeSlot(menu, id);
            alt = toggle;
            try { click(leftPos + s.x + 7, topPos + s.y + 7); }
            finally { alt = false; }
        }
        void guard(int id, int count) {
            var s = Smoke.creativeSlot(menu, id);
            Smoke.hover(leftPos+s.x+7, topPos+s.y+7);
            keyPressed(new KeyEvent(InputConstants.KEY_Q, 'q', 0, false));
            check(s.getItem().getCount() == count, "Creative Q protected slot " + id);
            slot(id, false);
            check(menu.getCarried().getCount()==count && Pocket.holdingFavorite(), "Creative favorite pickup " + id);
            click(1, 1);
            check(Smoke.creativeSlot(menu, id).getItem().getCount() == count && menu.getCarried().isEmpty(),
                    "outside click retained slot " + id);
        }
    }

    private static void check(boolean ok, String label) {
        if (!ok) throw new AssertionError(label);
        System.out.println("[PocketSmoke] PASS " + label);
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
        p.teleportTo(base.getX() + .5, 285, base.getZ() + .5);
        chest = base.offset(18, 0, 0);
        world.setBlockAndUpdate(chest, Blocks.CHEST.defaultBlockState());
        ((Container) world.getBlockEntity(chest)).setItem(0, new ItemStack(Items.STONE, 60));
        var inv = p.getInventory();
        inv.setItem(0, new ItemStack(Items.STONE, 7));
        inv.setItem(1, new ItemStack(Items.STONE, 3));
        inv.setItem(9, new ItemStack(Items.STONE, 13));
        inv.setItem(10, new ItemStack(Items.STONE, 5));
        p.inventoryMenu.broadcastChanges();
    }

    private static void verify(ServerPlayer p, int stored, int hand, int main) {
        var inv = p.getInventory();
        var c = (Container) p.level().getBlockEntity(chest);
        check(p.isCreative() && c.countItem(Items.STONE) == stored && inv.countItem(Items.STONE) + stored == 88
                && inv.getItem(0).getCount() == hand && inv.getItem(1).getCount() == 3
                && inv.getItem(9).getCount() == main && inv.getItem(10).getCount() == 5,
                "Creative server chest=" + c.countItem(Items.STONE) + " expected=" + stored
                        + " hand=" + inv.getItem(0).getCount() + " main=" + inv.getItem(9).getCount()
                        + " favorite=" + inv.getItem(10).getCount() + " total=" + (inv.countItem(Items.STONE)+stored));
    }

    private static void finish(Minecraft mc) {
        phase = -1;
        alt = false;
        try {
            if (mc.level != null) {
                mc.disconnectWithSavingScreen();
            }
        } finally { mc.stop(); }
    }

    public static void tick(Minecraft mc) {
        if (phase < 0) return;
        try {
            if (++ticks > 4800) throw new AssertionError("Timeout " + mc.gui.screen());
            if (delay-- > 0) return;
            if (job != null) {
                if (!job.isDone()) return;
                job.join();
                job = null;
            }
            var p = mc.player;
            switch (phase) {
                case 0 -> {
                    if (!(mc.gui.screen() instanceof TitleScreen) || mc.gui.overlay() != null) return;
                    mc.options.pauseOnLostFocus = false;
                    phase = 1;
                    var name = "PocketCreative-" + System.currentTimeMillis();
                    var settings = new LevelSettings(name, GameType.CREATIVE, new LevelSettings.DifficultySettings(Difficulty.PEACEFUL, false, false), true, WorldDataConfiguration.DEFAULT);
                    mc.createWorldOpenFlows().createFreshLevel(name, settings, new WorldOptions(2173L, false, false),
                            WorldPresets::createNormalWorldDimensions, mc.gui.screen());
                    return;
                }
                case 1 -> {
                    if (p == null || mc.gui.screen() != null || mc.getSingleplayerServer() == null || p.tickCount < 15) return;
                    server(mc, CreativeCase::setup);
                }
                case 2 -> {
                    if (p.getBlockY() != 285 || p.getInventory().getItem(9).getCount() != 13) return;
                    var prefs = Pocket.prefs();
                    prefs.hotbar = false;
                    prefs.range = 22;
                    prefs.active = prefs.guard = prefs.favorites = prefs.hotkey = true;
                    ui = new Creative(mc);
                    mc.gui.setScreen(ui);
                    ui.inventoryTab();
                }
                case 3 -> {
                    ui.slot(10, true);
                    ui.slot(36, true);
                    ui.slot(37, true);
                    check(Pocket.favorite(10) && Pocket.favorite(0) && Pocket.favorite(1)
                            && p.containerMenu.getCarried().isEmpty(), "Creative Alt+left main and hotbar");
                    ui.guard(10, 5);
                    ui.guard(36, 7);
                }
                case 4 -> {
                    ui.slot(10,false);
                    ui.slot(38,false);
                    check(Pocket.favorite(2)&&!Pocket.favorite(10)&&p.getInventory().getItem(2).getCount()==5
                          && p.containerMenu.getCarried().isEmpty(),"favorite followed backpack to hotbar");
                    ui.guard(38,5);
                }
                case 5 -> {
                    server(mc,host->check(host.getInventory().getItem(10).isEmpty() && host.getInventory().getItem(2).getCount()==5,
                           "server confirmed hotbar move, source="+host.getInventory().getItem(10).getCount()+" target="+host.getInventory().getItem(2).getCount()));
                }
                case 6 -> {
                    ui.slot(38,false);
                    ui.slot(12,false);
                    check(Pocket.favorite(12)&&!Pocket.favorite(2)&&p.getInventory().getItem(12).getCount()==5,
                          "favorite followed hotbar to another backpack slot");
                    ui.slot(12,false);
                    ui.slot(46,false);
                    check(Pocket.favorite(12)&&p.getInventory().getItem(12).getCount()==5&&p.containerMenu.getCarried().isEmpty(),
                          "trash click restored favorite");
                    ui.split(12);
                    check(Pocket.favorite(12)&&!Pocket.carrying()&&p.containerMenu.getCarried().getCount()==3,
                          "Creative split portion is unmarked");
                    ui.slot(12,false);
                    check(Pocket.favorite(12)&&p.getInventory().getItem(12).getCount()==5,"Creative recombined original");
                    ui.slot(12,false);
                    ui.slot(45,false);
                    check(Pocket.favorite(40) && p.getOffhandItem().getCount()==5, "Creative favorite moved into offhand");
                    ui.slot(45,true);
                    check(!Pocket.favorite(40) && p.containerMenu.getCarried().isEmpty(),"Creative unmark offhand");
                    ui.slot(45,true);
                    ui.slot(45,false);
                    ui.slot(10,false);
                    check(Pocket.favorite(10)&&!Pocket.favorite(12),"moved back with marker");
                    ui.slot(10,false);
                    ui.onClose();
                    check(Pocket.favorite(10)&&p.getInventory().getItem(10).getCount()==5&&p.inventoryMenu.getCarried().isEmpty(),
                          "close restores favorite");
                    mc.gameMode.dropItem(p, false);
                    mc.gameMode.dropItem(p, true);
                    check(p.getInventory().getItem(0).getCount() == 7, "Creative gameplay single and full drops blocked");
                }
                case 7 -> {
                    server(mc, host -> verify(host, 60, 7, 13));
                }
                case 8 -> {
                    ui = new Creative(mc);
                    mc.gui.setScreen(ui);
                    if (!ui.isInventoryOpen()) ui.inventoryTab();
                    ui.slot(36, true);
                    check(!Pocket.favorite(0) && Pocket.favorite(1) && Pocket.favorite(10), "Creative unmark selected only");
                    Pocket.prefs().hotbar=false;
                    Pocket.prefs().range=12;
                    Pocket.prefs().offsetX=-160;
                    Pocket.prefs().offsetY=50;
                    ui.movedButton();
                }
                case 9 -> {
                    check(mc.gui.screen()==ui && Pocket.status().contains("No matching"),"Creative Stack button dispatched at 12 blocks");
                    server(mc,host->verify(host,60,7,13));
                }
                case 10 -> {
                    Pocket.prefs().offsetX=0;
                    Pocket.prefs().offsetY=0;
                    Pocket.prefs().range=22;
                    ui.stack();
                }
                case 11 -> {
                    check(mc.gui.screen()==ui && ui.isInventoryOpen() && p.getInventory().getItem(9).isEmpty(),"Creative Stack at range 22 kept inventory open");
                    net.minecraft.client.Screenshot.grab(mc.gameDirectory,"creative-stack.png",mc.gameRenderer.mainRenderTarget(), 1, ignored->{});
                    server(mc,host->verify(host,73,7,0));
                }
                case 12 -> {
                    ui.onClose();
                    check(mc.gui.screen() == null && p.containerMenu == p.inventoryMenu, "Creative K after button");
                    Pocket.prefs().hotbar = true;
                    KeyMapping.click(InputConstants.Type.KEYBOARD.getOrCreate(InputConstants.KEY_K));
                }
                case 13 -> server(mc, host -> verify(host, 80, 0, 0));
                case 14 -> {
                    check(Pocket.favorite(1) && Pocket.favorite(10) && p.getInventory().getItem(0).isEmpty(),
                            "Creative favorites retained and hand synchronized");
                    System.out.println("[PocketSmoke] PASS ALL");
                    finish(mc);
                    return;
                }
                default -> throw new AssertionError();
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



