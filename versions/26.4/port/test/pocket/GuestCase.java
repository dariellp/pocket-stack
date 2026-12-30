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
    private static final boolean shared = Boolean.getBoolean("pocketstack.shared");
    private static final boolean peer = Boolean.getBoolean("pocketstack.peer");
    private static final BlockPos left = new BlockPos(0,151,2);
    private static final BlockPos right = new BlockPos(1,151,2);
    private static GuestDelay latency;
    private static long go;
    private static Survival ui;
    private static Creative cu;
    private static final class Survival extends InventoryScreen {
        Survival(Minecraft mc){ super(mc.player); }
        void verifyOffhand(Minecraft mc, boolean expected, int cycle) {
            var menuSlot=menu.getSlot(45);
            var inventory=mc.player.getInventory();
            var before=inventory.getItem(Pocket.OFFHAND).copy();
            boolean prior=Pocket.favorite(Pocket.OFFHAND);
            toggle(45);
            if (prior==expected || Pocket.favorite(Pocket.OFFHAND)!=expected
                    || before.getCount()!=4 || !before.is(Items.STONE)
                    || !net.minecraft.world.item.ItemStack.matches(before,inventory.getItem(Pocket.OFFHAND))
                    || !menu.getCarried().isEmpty()) {
                var hover=getHoveredSlot();
                throw new AssertionError("offhand cycle="+cycle+" expected="+expected+" prior="+prior
                        +" activeScreen="+(mc.gui.screen()==this)+" before="+before+" now="+inventory.getItem(Pocket.OFFHAND)
                        +" slot="+menuSlot.getItem()+" hovered="+(hover==null ? -1 : Actions.index(hover.slot()))
                        +" cursor="+menu.getCarried()+" status="+Pocket.status());
            }
        }
        void click(int x,int y){ var event = new MouseButtonEvent(x, y, new MouseButtonInfo(InputConstants.MOUSE_BUTTON_LEFT, alt ? InputConstants.MOD_ALT : 0)); Smoke.hover(event.x(), event.y()); mouseClicked(event, false); mouseReleased(event); }
        void toggle(int id) {
            var s=menu.getSlot(id);
            alt=true;
            try{click(leftPos+s.x+7,topPos+s.y+7);}finally{alt=false;}
        }
        void stack(){ click(leftPos+148,topPos+175); }
        void slot(int id){var s=menu.getSlot(id);click(leftPos+s.x+7,topPos+s.y+7);}
        void shift(int id){
            var s=menu.getSlot(id);
            var event=new MouseButtonEvent(leftPos+s.x+7,topPos+s.y+7,
                    new MouseButtonInfo(InputConstants.MOUSE_BUTTON_LEFT,InputConstants.MOD_SHIFT));
            Smoke.hover(event.x(), event.y()); mouseClicked(event,false);
            mouseReleased(event);
        }
        void twice(int id){
            slot(id);
            var s=menu.getSlot(id);
            secondClick(this,leftPos+s.x+7,topPos+s.y+7);
        }
    }
    private static final class Creative extends CreativeModeInventoryScreen {
        Creative(Minecraft mc){ super(mc.player,mc.level.enabledFeatures(),false); }
        void click(int x,int y){var event = new MouseButtonEvent(x, y, new MouseButtonInfo(InputConstants.MOUSE_BUTTON_LEFT, alt ? InputConstants.MOD_ALT : 0)); Smoke.hover(event.x(), event.y()); mouseClicked(event, false); mouseReleased(event);}
        void inventoryTab(){click(leftPos+imageWidth-13,topPos+imageHeight+15);}
        void slot(int id){var s=Smoke.creativeSlot(menu, id);click(leftPos+s.x+7,topPos+s.y+7);}
        void stack(){click(leftPos+161,topPos+15);}
        void shift(int id){
            var s=Smoke.creativeSlot(menu, id);
            var event=new MouseButtonEvent(leftPos+s.x+7,topPos+s.y+7,
                    new MouseButtonInfo(InputConstants.MOUSE_BUTTON_LEFT,InputConstants.MOD_SHIFT));
            Smoke.hover(event.x(), event.y()); mouseClicked(event,false);
            mouseReleased(event);
        }
        void twice(int id){
            slot(id);
            var s=Smoke.creativeSlot(menu, id);
            secondClick(this,leftPos+s.x+7,topPos+s.y+7);
        }
        void toggle(int id){
            var s=Smoke.creativeSlot(menu, id);
            alt=true;
            try{click(leftPos+s.x+7,topPos+s.y+7);}finally{alt=false;}
        }
    }
    private static void secondClick(net.minecraft.client.gui.screens.Screen screen,int x,int y){
        var e=new MouseButtonEvent(x,y,new MouseButtonInfo(InputConstants.MOUSE_BUTTON_LEFT,0));
        Smoke.hover(e.x(), e.y());
        screen.mouseClicked(e,true);
        screen.mouseReleased(e);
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
            if(++ticks>(shared ? 9600 : 2100))throw new AssertionError("Timeout "+phase+" "+mc.gui.screen());
            if(delay-->0)return;
            var p=mc.player;
            var inv=p==null?null:p.getInventory();
            switch(phase){
            case 0 -> {
                if(p==null||mc.gui.screen()!=null||p.tickCount<12)return;
                check(mc.getSingleplayerServer()==null && !p.isCreative() && !p.permissions().hasPermission(net.minecraft.server.permissions.Permissions.COMMANDS_GAMEMASTER),"connected remotely in Survival without operator access");
                signal(mc,"ready");
                if(peer)phase=11;
            }
            case 1 -> {
                if(inv.getItem(9).getCount()!=13||inv.getItem(12).getCount()!=4||inv.getItem(20).getCount()!=16||p.getBlockY()!=151||
                   !mc.level.getBlockState(new BlockPos(0,151,2)).is(Blocks.CHEST))return;
                var prefs=Pocket.prefs();
                prefs.hotbar=false; prefs.range=24;
                ui=new Survival(mc);
                mc.gui.setScreen(ui);
            }
            case 2 -> {
                ui.toggle(36);
                ui.shift(36);
                check(Pocket.favorite(0)&&inv.getItem(0).getCount()==7&&inv.getItem(9).getCount()==13
                        &&p.inventoryMenu.getCarried().isEmpty(),"full backpack leaves marked hotbar stack separate");
                ui.toggle(36);
                ui.toggle(13);
                ui.shift(13);
                check(Pocket.favorite(13)&&inv.getItem(13).getCount()==32&&inv.getItem(2).getCount()==16
                        &&p.inventoryMenu.getCarried().isEmpty(),"full hotbar leaves marked torches separate");
                ui.twice(14);
                var cursor=p.inventoryMenu.getCarried();
                check(cursor.is(Items.TORCH)&&cursor.getCount()==32&&!Pocket.carrying()
                        &&Pocket.favorite(13)&&inv.getItem(13).getCount()==32
                        &&inv.getItem(15).isEmpty()&&inv.getItem(2).isEmpty(),
                        "ordinary double-click gathers 7+9+16 torches, leaves favorite 32, cursor="+cursor.getCount());
                ui.slot(14);
                ui.toggle(16);
                ui.toggle(17);
                ui.twice(18);
                check(p.inventoryMenu.getCarried().getCount()==64&&inv.getItem(19).getCount()==6
                        &&Pocket.favorite(16)&&Pocket.favorite(17)&&inv.getItem(16).getCount()==3&&inv.getItem(17).getCount()==4,
                        "overflow leaves six in donor and two favorites unchanged");
                ui.slot(18);
                ui.toggle(10);
                check(Pocket.favorite(10)&&inv.getItem(10).getCount()==5&&p.inventoryMenu.getCarried().isEmpty(),"Alt+left protects five stone without pickup");
                ui.shift(10);
                check(Pocket.favorite(2)&&!Pocket.favorite(10)&&inv.getItem(2).getCount()==5&&inv.getItem(10).isEmpty()
                        &&inv.getItem(0).getCount()==7&&p.inventoryMenu.getCarried().isEmpty(),"Shift moves favorite to empty hotbar slot without merging");
                ui.shift(38);
                check(!Pocket.favorite(2)&&Pocket.favorite(10)&&inv.getItem(10).getCount()==5&&inv.getItem(2).isEmpty(),
                        "Shift returns favorite to backpack");
                ui.toggle(36);
                check(Pocket.favorite(0),"marked hotbar");
                mc.gui.setScreen(null);
                mc.gameMode.dropItem(p,false);mc.gameMode.dropItem(p,true);
                check(inv.getItem(0).getCount()==7,"Q and Ctrl+Q kept seven in hand");
            }
            case 3 -> {
                check(Pocket.favorite(10)&&inv.getItem(10).getCount()==5,"Shift result survived sync");
                mc.gameMode.useItemOn(p,net.minecraft.world.InteractionHand.MAIN_HAND,
                    new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(left),
                            net.minecraft.core.Direction.NORTH,left,false));
                phase=19;
            }
            case 20 -> {
                if(!(p.containerMenu instanceof net.minecraft.world.inventory.ChestMenu chest)||!chest.getSlot(0).hasItem())return;
                var source=chest.slots.stream().filter(s->Actions.index(s)==10).findFirst().orElseThrow();
                mc.gameMode.handleContainerInput(chest.containerId,source.index,0,
                        net.minecraft.world.inventory.ContainerInput.QUICK_MOVE,p);
                check(Pocket.favorite(10)&&inv.getItem(10).getCount()==5&&chest.getSlot(0).getItem().getCount()==60,
                        "Shift into open chest blocked");
                p.closeContainer();
            }
            case 21 -> {
                phase=3;
                ui=new Survival(mc);mc.gui.setScreen(ui);
            }
            case 4 -> {
                ui.toggle(36);
                check(!Pocket.favorite(0)&&Pocket.favorite(10),"hotbar unmarked independently");
                var edge = new BlockPos(4,151,3);
                var eye = p.getEyePosition();
                var ray = mc.level.clip(new net.minecraft.world.level.ClipContext(eye,
                        net.minecraft.world.phys.Vec3.atCenterOf(edge),net.minecraft.world.level.ClipContext.Block.OUTLINE,
                        net.minecraft.world.level.ClipContext.Fluid.NONE,p));
                check(ray.getBlockPos().equals(edge) && eye.distanceTo(ray.getLocation())>p.blockInteractionRange()
                        && eye.distanceTo(new net.minecraft.world.phys.Vec3(4,152,3))<p.blockInteractionRange(),
                        "barrel edge in reach while center ray exceeds reach");
                ui.stack();
                check(Remote.busy(),"queued before interruption");
                Remote.manualInput();
                phase=21;
            }
            case 22 -> {
                check(!Remote.busy()&&inv.getItem(9).getCount()==13&&inv.getItem(12).getCount()==4
                        &&p.containerMenu==p.inventoryMenu,"manual interruption leaves inventory intact");
                ui=new Survival(mc);mc.gui.setScreen(ui);
                ui.stack();
                phase=4;
            }
            case 5 -> {
                if(Remote.busy())return;
                check(mc.gui.screen()==null&&p.containerMenu==p.inventoryMenu,"inventory button finished and closed the menu");
                check(inv.getItem(9).isEmpty()&&inv.getItem(12).isEmpty(),"13 stone and four gravel transferred");
                check(inv.getItem(0).getCount()==7&&inv.getItem(10).getCount()==5&&inv.getItem(11).getCount()==6,"kept hand, favorite and dirt beyond reach at radius 24");
                check(Pocket.status().equals("Sent 17 items • 2 containers"),"predicted mixed storage count: "+Pocket.status());
                Pocket.prefs().detailed=false;
                signal(mc,"first");
            }
            case 6 -> {
                if(!ack(mc,"first"))return;
                // Leave the dirt sample in an out-of-range chest. Nearby storage
                // has no matches. A distant chest must not dictate the message.
                Pocket.prefs().detailed=true;
                pressK();
                phase=22;
            }
            case 23 -> {
                if(Remote.busy())return;
                check(Pocket.status().startsWith("No matching items")&&!Pocket.status().contains("Move closer")
                        &&inv.getItem(11).getCount()==6,"reachable no-match wins over distant chest: "+Pocket.status());
                phase=6;
                Pocket.prefs().detailed=false;
                Pocket.prefs().hotbar=true;
                pressK();
            }
            case 7 -> {
                if(Remote.busy())return;
                check(inv.getItem(0).isEmpty()&&inv.getItem(10).getCount()==5&&Pocket.favorite(10),"K with hotbar enabled deposited only the unmarked hand");
                check(inv.getItem(11).getCount()==6&&p.inventoryMenu.getCarried().isEmpty(),"out-of-reach item remains after second scan");
                check(Pocket.status().equals("Sent 7 items"),"minimal hotbar count: "+Pocket.status());
                Pocket.prefs().detailed=true;
                signal(mc,"second");
            }
            case 8 -> {
                if(!p.isCreative()||inv.getItem(9).getCount()!=3||inv.getItem(0).getCount()!=4)return;
                cu=new Creative(mc);mc.gui.setScreen(cu);
            }
            case 9 -> {
                cu.inventoryTab();
                check(cu.isInventoryOpen()&&Pocket.favorite(10),"creative tab opens and existing favorite persists");
                cu.twice(20);
                check(p.inventoryMenu.getCarried().getCount()==48&&!Pocket.carrying()&&inv.getItem(14).isEmpty()
                        &&inv.getItem(13).getCount()==32&&Pocket.favorite(13),"Creative gathers loose torches only");
                cu.slot(20);
                cu.twice(13);
                check(p.inventoryMenu.getCarried().getCount()==64&&Pocket.carrying()&&inv.getItem(20).getCount()==16,
                        "favorite double-click still fills to 64");
                cu.slot(13);
                check(Pocket.favorite(13)&&!Pocket.favorite(20),"Creative favorite stays on collected stack");
                cu.toggle(36);
                check(Pocket.favorite(0)&&p.containerMenu.getCarried().isEmpty(),"Alt+left in remote Creative marked the held stack");
                cu.shift(10);
                check(Pocket.favorite(1)&&!Pocket.favorite(10)&&inv.getItem(1).getCount()==5&&inv.getItem(10).isEmpty(),
                        "Creative Shift to hotbar keeps favorite");
                cu.shift(37);
                check(Pocket.favorite(10)&&!Pocket.favorite(1)&&inv.getItem(10).getCount()==5&&inv.getItem(1).isEmpty(),
                        "Creative Shift to backpack keeps favorite");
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
                if(!shared) {
                    if(!ack(mc,"third"))return;
                    System.out.println("[PocketGuest] PASS ALL");
                    stop(mc);
                    return;
                }
                if(!ack(mc,"shared") || p.isCreative() || inv.getItem(9).getCount()!=(peer?17:13)
                        || inv.getItem(10).getCount()!=5 || inv.getItem(Pocket.OFFHAND).getCount()!=4
                        || !mc.level.getBlockState(right).is(Blocks.CHEST))return;
                Pocket.prefs().hotbar=true;
                Pocket.prefs().range=24;
                ui=new Survival(mc);
                mc.gui.setScreen(ui);
            }
            case 13 -> {
                ui.verifyOffhand(mc,true,0);
                for(int i=1;i<=20;i++){
                    ui.verifyOffhand(mc,false,i);
                    ui.verifyOffhand(mc,true,i);
                }
                System.out.println("[PocketGuest] PASS first offhand mark and 20 unmark/remark cycles");
                ui.toggle(10);
                check(Pocket.favorite(Pocket.OFFHAND)&&Pocket.favorite(10)&&p.inventoryMenu.getCarried().isEmpty(),
                        "offhand and inventory marked without pickup");
                var mode=net.minecraft.world.inventory.ContainerInput.PICKUP;
                mc.gameMode.handleContainerInput(p.inventoryMenu.containerId,10,1,mode,p);
                mc.gameMode.handleContainerInput(p.inventoryMenu.containerId,12,0,mode,p);
                check(Pocket.favorite(10)&&!Pocket.favorite(12)&&inv.getItem(10).getCount()==2&&inv.getItem(12).getCount()==3,
                        "right-click split leaves favorite only on remainder");
                mc.gameMode.handleContainerInput(p.inventoryMenu.containerId,12,0,mode,p);
                mc.gameMode.handleContainerInput(p.inventoryMenu.containerId,10,0,mode,p);
                check(Pocket.favorite(10)&&inv.getItem(10).getCount()==5&&p.inventoryMenu.getCarried().isEmpty(),
                        "rapid split and merge preserve original favorite");
                Exclusions.toggle(mc.level,left);
                check(Exclusions.contains(mc.level,right),"excluding one half protects both halves");
                ui.stack();
                check(!Remote.busy()&&mc.gui.screen()==ui&&Pocket.status().contains("excluded"),
                        "excluded double chest stays closed");
                Exclusions.toggle(mc.level,right);
                check(!Exclusions.contains(mc.level,left),"re-enable from opposite half");
                latency=GuestDelay.install(mc);
                signal(mc,"armed");
            }
            case 14 -> {
                if(!ack(mc,"go"))return;
                if(go==0){
                    String text=Files.readString(mc.gameDirectory.toPath().resolve("go.ack")).trim();
                    if(text.isEmpty())return;
                    go=Long.parseLong(text);
                }
                if(System.currentTimeMillis()<go){delay=0;return;}
                ui.stack();
                check(Remote.busy(),"concurrent stack request accepted");
            }
            case 15 -> {
                if(Remote.busy() || latency.closed==0)return;
                check(latency.opens==1&&latency.delivered-latency.opened>=GuestDelay.MILLIS-10,
                        "one double chest opened, inbound delay "+(latency.delivered-latency.opened)+" ms");
                check(mc.gui.screen()==null&&p.containerMenu==p.inventoryMenu&&inv.getItem(9).isEmpty()
                        &&p.inventoryMenu.getCarried().isEmpty(),"shared deposit completed and cursor clear");
                check(Pocket.favorite(Pocket.OFFHAND)&&Pocket.favorite(10)&&inv.getItem(Pocket.OFFHAND).getCount()==4
                        &&inv.getItem(10).getCount()==5,"shared deposit kept both protected stacks");
                Files.writeString(mc.gameDirectory.toPath().resolve("timing.txt"),
                        latency.opened+" "+latency.delivered+" "+latency.closed+" "+latency.opens);
                signal(mc,"sharedDone");
            }
            case 16 -> {
                if(!ack(mc,"verified"))return;
                check(inv.getItem(9).isEmpty()&&inv.getItem(10).getCount()==5&&inv.getItem(Pocket.OFFHAND).getCount()==4,
                        "delayed server updates kept inventory consistent");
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
