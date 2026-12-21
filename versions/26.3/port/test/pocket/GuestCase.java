package pocket;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.MouseButtonInfo;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.item.Items;
import java.nio.file.Files;
import java.io.IOException;

public final class GuestCase {
    public static boolean alt;
    private static int phase, ticks, delay;
    private static Survival ui;
    private static Creative cu;
    private static final class Survival extends InventoryScreen {
        Survival(Minecraft mc){ super(mc.player); }
        void click(int x,int y){ var event = new MouseButtonEvent(x, y, new MouseButtonInfo(InputConstants.MOUSE_BUTTON_LEFT, alt ? InputConstants.MOD_ALT : 0)); mouseClicked(event, false); mouseReleased(event); }
        void toggle(int id) {
            var s=menu.getSlot(id);
            alt=true;
            try{click(leftPos+s.x+7,topPos+s.y+7);}finally{alt=false;}
        }
        void stack(){ click(leftPos+148,topPos+175); }
    }
    private static final class Creative extends CreativeModeInventoryScreen {
        Creative(Minecraft mc){ super(mc.player,mc.level.enabledFeatures(),false); }
        void click(int x,int y){var event = new MouseButtonEvent(x, y, new MouseButtonInfo(InputConstants.MOUSE_BUTTON_LEFT, alt ? InputConstants.MOD_ALT : 0)); mouseClicked(event, false); mouseReleased(event);}
        void inventoryTab(){click(leftPos+imageWidth-13,topPos+imageHeight+15);}
        void slot(int id){var s=menu.getSlot(id);click(leftPos+s.x+7,topPos+s.y+7);}
        void stack(){click(leftPos+161,topPos+15);}
        void toggle(int id){
            var s=menu.getSlot(id);
            alt=true;
            try{click(leftPos+s.x+7,topPos+s.y+7);}finally{alt=false;}
        }
    }
    static void check(boolean ok,String what){
        if(!ok)throw new AssertionError(what);
        System.out.println("[PocketGuest] PASS "+what);
    }
    static void pressK(){ KeyMapping.click(InputConstants.Type.KEYBOARD.getOrCreate(InputConstants.KEY_K)); }
    static void signal(Minecraft mc,String what) throws IOException {
        Files.writeString(mc.gameDirectory.toPath().resolve(what+".signal"),"ready");
    }
    static boolean ack(Minecraft mc,String what){
        return Files.isRegularFile(mc.gameDirectory.toPath().resolve(what+".ack"));
    }
    static void stop(Minecraft mc){
        phase=-1;
        try{if(mc.level!=null){mc.level.disconnect(net.minecraft.client.multiplayer.ClientLevel.DEFAULT_QUIT_MESSAGE);mc.disconnectWithSavingScreen();}}finally{mc.stop();}
    }
    public static void tick(Minecraft mc){
        if(phase<0)return;
        try{
            if(++ticks>2100)throw new AssertionError("Timeout "+phase+" "+mc.gui.screen());
            if(delay-->0)return;
            var p=mc.player;
            var inv=p==null?null:p.getInventory();
            switch(phase){
            case 0 -> {
                if(p==null||mc.gui.screen()!=null||p.tickCount<12)return;
                check(mc.getSingleplayerServer()==null && !p.isCreative() && !p.permissions().hasPermission(net.minecraft.server.permissions.Permissions.COMMANDS_GAMEMASTER),"connected remotely in Survival without operator access");
                signal(mc,"ready");
            }
            case 1 -> {
                if(inv.getItem(9).getCount()!=13||inv.getItem(12).getCount()!=4||p.getBlockY()!=151||
                   !mc.level.getBlockState(new BlockPos(0,151,2)).is(Blocks.CHEST))return;
                var prefs=Pocket.prefs();
                prefs.hotbar=false; prefs.range=24;
                ui=new Survival(mc);
                mc.gui.setScreen(ui);
            }
            case 2 -> {
                ui.toggle(10);
                check(Pocket.favorite(10)&&inv.getItem(10).getCount()==5&&p.inventoryMenu.getCarried().isEmpty(),"Alt+left protects five stone without pickup");
                ui.toggle(36);
                check(Pocket.favorite(0),"marked hotbar");
                mc.gui.setScreen(null);
                mc.gameMode.dropItem(p,false);mc.gameMode.dropItem(p,true);
                check(inv.getItem(0).getCount()==7,"Q and Ctrl+Q kept seven in hand");
            }
            case 3 -> {
                ui=new Survival(mc);mc.gui.setScreen(ui);
            }
            case 4 -> {
                ui.toggle(36);
                check(!Pocket.favorite(0)&&Pocket.favorite(10),"hotbar unmarked independently");
                ui.stack();
            }
            case 5 -> {
                if(Remote.busy())return;
                check(mc.gui.screen()==null&&p.containerMenu==p.inventoryMenu,"inventory button finished and closed the menu");
                check(inv.getItem(9).isEmpty()&&inv.getItem(12).isEmpty(),"13 stone and four gravel transferred");
                check(inv.getItem(0).getCount()==7&&inv.getItem(10).getCount()==5&&inv.getItem(11).getCount()==6,"kept hand, favorite and dirt beyond reach at radius 24");
                signal(mc,"first");
            }
            case 6 -> {
                if(!ack(mc,"first"))return;
                Pocket.prefs().hotbar=true;
                pressK();
            }
            case 7 -> {
                if(Remote.busy())return;
                check(inv.getItem(0).isEmpty()&&inv.getItem(10).getCount()==5&&Pocket.favorite(10),"K with hotbar enabled deposited only the unmarked hand");
                check(inv.getItem(11).getCount()==6&&p.inventoryMenu.getCarried().isEmpty(),"out-of-reach item remains after second scan");
                signal(mc,"second");
            }
            case 8 -> {
                if(!p.isCreative()||inv.getItem(9).getCount()!=3||inv.getItem(0).getCount()!=4)return;
                cu=new Creative(mc);mc.gui.setScreen(cu);
            }
            case 9 -> {
                cu.inventoryTab();
                check(cu.isInventoryOpen()&&Pocket.favorite(10),"creative tab opens and existing favorite persists");
                cu.toggle(36);
                check(Pocket.favorite(0)&&p.containerMenu.getCarried().isEmpty(),"Alt+left in remote Creative marked the held stack");
                cu.slot(10);
                cu.slot(37);
                check(Pocket.favorite(1)&&!Pocket.favorite(10)&&inv.getItem(1).getCount()==5&&inv.getItem(10).isEmpty(),
                      "remote Creative favorite moved to second hotbar slot");
            }
            case 10 -> {
                net.minecraft.client.Screenshot.grab(mc.gameDirectory,"creative.png",mc.gameRenderer.mainRenderTarget(),1,ignored->{});
                cu.slot(37);
                cu.click(1,1);
                check(Pocket.favorite(1)&&inv.getItem(1).getCount()==5&&p.containerMenu.getCarried().isEmpty(),
                      "outside click restored moved favorite on server client");
                cu.stack();
            }
            case 11 -> {
                if(Remote.busy())return;
                check(inv.getItem(9).isEmpty()&&inv.getItem(0).getCount()==4&&inv.getItem(1).getCount()==5&&inv.getItem(10).isEmpty()&&inv.getItem(11).getCount()==6,"Creative button deposited three, retained both favorites and distant match");
                check(mc.gui.screen()==null&&p.containerMenu==p.inventoryMenu&&p.containerMenu.getCarried().isEmpty(),"Creative returned to gameplay with clear cursor");
                mc.gameMode.dropItem(p,false);mc.gameMode.dropItem(p,true);
                check(inv.getItem(0).getCount()==4,"Creative gameplay drop protection");
                signal(mc,"third");
            }
            case 12 -> {
                if(!ack(mc,"third"))return;
                System.out.println("[PocketGuest] PASS ALL");
                stop(mc);
                return;
            }
            default -> throw new IllegalStateException();
            }
            phase++;
            delay=10;
        }catch(Throwable t){
            System.out.println("[PocketGuest] FAIL "+phase+" "+t+" status="+Pocket.status());
            t.printStackTrace(System.out);
            stop(mc);
        }
    }
}

