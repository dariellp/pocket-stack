package pocket;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.ItemStack;
import pocket.mixin.CreativeSlot;

public final class Actions {
    public static int index(Slot slot) {
        var player = Minecraft.getInstance().player;
        if (slot instanceof CreativeSlot wrapper) slot = wrapper.pocketstack$target();
        if (slot == null || player == null || slot.container != player.getInventory()) return -1;
        return slot.getContainerSlot();
    }

    static boolean playerTab(Screen screen) {
        return screen instanceof CreativeModeInventoryScreen creative && creative.isInventoryOpen();
    }

    static boolean visible(Screen screen) {
        return (screen instanceof InventoryScreen || playerTab(screen)) && Pocket.prefs().button && Pocket.prefs().active;
    }

    private static int x(Screen screen, int left) {
        // Keep the Creative control inside the empty panel above the backpack, clear of tabs.
        if (playerTab(screen)) return left + net.minecraft.util.Mth.clamp(147 + Pocket.prefs().offsetX, 128, 152);
        return net.minecraft.util.Mth.clamp(left + 138 + Pocket.prefs().offsetX, 1, screen.width - 39);
    }

    private static int y(Screen screen, int top) {
        if (playerTab(screen)) return top + net.minecraft.util.Mth.clamp(8 + Pocket.prefs().offsetY, 5, 35);
        return net.minecraft.util.Mth.clamp(top + 169 + Pocket.prefs().offsetY, 1, screen.height - 17);
    }

    private static boolean inside(double mx, double my, int x, int y) {
        return mx >= x && mx < x + 38 && my >= y && my < y + 16;
    }

    public static boolean click(AbstractContainerScreen<?> screen, int left, int top, double mx, double my, Slot slot) {
        int index = index(slot);
        if (Screen.hasAltDown() && Pocket.prefs().favorites && index >= 0 && index < 36) {
            if (slot.hasItem() && screen.getMenu().getCarried().isEmpty()) {
                boolean now = !Pocket.favorite(index);
                Pocket.mark(index, now);
                Pocket.message(now ? "Favorite added" : "Favorite removed");
            }
            return true;
        }
        if (visible(screen) && inside(mx, my, x(screen, left), y(screen, top))) {
            Pocket.request();
            return true;
        }
        return false;
    }

    public static void drawMark(GuiGraphics g, Slot slot) {
        if (!slot.hasItem() || !Pocket.favorite(index(slot))) return;
        int x = slot.x, y = slot.y;
        g.pose().pushPose();
        g.pose().translate(0, 0, 300);
        g.renderOutline(x - 1, y - 1, 18, 18, 0xffffc83e);
        g.fill(x, y, x+6, y+4, 0xffffc83e);
        g.fill(x, y+4, x+2, y+6, 0xffffc83e);
        g.fill(x+4, y+4, x+6, y+6, 0xffffc83e);
        g.pose().popPose();
    }

    public static void drawButton(AbstractContainerScreen<?> screen, GuiGraphics g, int left, int top, int mx, int my) {
        if (!visible(screen)) return;
        var mc = Minecraft.getInstance();
        int x = x(screen, left), y = y(screen, top);
        boolean hover = inside(mx, my, x, y);
        g.pose().pushPose();
        g.pose().translate(0, 0, 320);
        g.fill(x, y, x+38, y+16, hover ? 0xff346652 : 0xff233533);
        g.renderOutline(x, y, 38, 16, hover ? 0xffffffff : 0xff8bc7a8);
        g.drawCenteredString(mc.font, "Stack", x+19, y+4, 0xffffffff);
        String result = Pocket.status();
        if (!result.isEmpty()) {
            int width = mc.font.width(result);
            int sx = net.minecraft.util.Mth.clamp(playerTab(screen) ? (screen.width-width)/2 : x-5-width, 3, Math.max(3,screen.width-width-3));
            int sy = playerTab(screen) ? Math.min(screen.height-11,top+170)
                    : sx+width < x ? y+4 : y >= 16 ? y-12 : y+19;
            g.fill(sx-2,sy-2,sx+width+2,sy+10,0xed131919);
            g.drawString(mc.font, result, sx, sy, 0xfff9eaba);
        } else if (hover) {
            String range = mc.getSingleplayerServer() == null ? "server reach" : Pocket.prefs().range+" blocks";
            g.renderTooltip(mc.font, Component.literal("Quick stack • "+range), mx, my);
        }
        g.pose().popPose();
    }

    public record Move(int slot, int other, boolean marked, boolean otherMarked, boolean held,
                       int origin, ItemStack before, ItemStack cursor) {}

    public static Move before(AbstractContainerMenu menu, int id, int button, ClickType type) {
        Slot slot = id >= 0 && id < menu.slots.size() ? menu.getSlot(id) : null;
        int i = index(slot);
        boolean favorite = Pocket.favorite(i);
        boolean held = Pocket.carrying();
        if (type == ClickType.SWAP) {
            boolean other = Pocket.favorite(button);
            if (!favorite && !other) return null;
            if (i < 0 || i > 35 || button < 0 || button > 8) return BLOCK;
            return new Move(i,button,favorite,other,false,-1,slot.getItem().copy(),ItemStack.EMPTY);
        }
        if (type == ClickType.PICKUP_ALL && Pocket.prefs().favorites) {
            for (Slot s : menu.slots) if (Pocket.favorite(index(s)) &&
                    ItemStack.isSameItemSameTags(s.getItem(), menu.getCarried())) return BLOCK;
        }
        if (!favorite && !held) return null;
        if (type == ClickType.THROW && Pocket.prefs().guard) return BLOCK;
        if (type == ClickType.QUICK_CRAFT || type == ClickType.QUICK_MOVE || type == ClickType.PICKUP_ALL) return BLOCK;
        if (type != ClickType.PICKUP) return null;
        if (id == -999 && held) {
            if (!Pocket.holdingFavorite()) return null;
            restore(menu);
            return BLOCK;
        }
        if (i < 0 || i > 35) return BLOCK;
        return new Move(i,-1,favorite,false,held,Pocket.origin(),slot.getItem().copy(),menu.getCarried().copy());
    }

    public static final Move BLOCK = new Move(-1,-1,false,false,false,-1,ItemStack.EMPTY,ItemStack.EMPTY);

    public static boolean anyProtected() {
        for (int i = 0; i < 36; i++) if (Pocket.protectedSlot(i)) return true;
        return false;
    }

    public static void restore(AbstractContainerMenu menu) {
        var mc = Minecraft.getInstance();
        if (!Pocket.holdingFavorite() || menu.getCarried().isEmpty() || mc.gameMode == null) return;
        // The Creative picker delegates the cursor to the player's inventory menu.
        // Use the real inventory slots even if the player has since changed tabs.
        boolean creative = mc.screen instanceof CreativeModeInventoryScreen;
        if (creative) menu = mc.player.inventoryMenu;
        Slot empty = null;
        for (Slot s : menu.slots) {
            int i = index(s);
            if (i < 0 || i > 35 || !s.mayPlace(menu.getCarried())) continue;
            if (i == Pocket.origin() && (!s.hasItem() ||
                    (ItemStack.isSameItemSameTags(s.getItem(),menu.getCarried())
                    && s.getItem().getCount()+menu.getCarried().getCount() <= s.getMaxStackSize(menu.getCarried())))) {
                empty = s;
                break;
            }
            if (!s.hasItem() && empty == null) empty = s;
        }
        if (empty == null) return;
        if (creative) {
            // Match vanilla Creative's local inventory click and listener-based slot sync.
            Move move = before(menu, empty.index, 0, ClickType.PICKUP);
            if (move == BLOCK) return;
            menu.clicked(empty.index, 0, ClickType.PICKUP, mc.player);
            menu.broadcastChanges();
            after(move, menu);
        } else {
            mc.gameMode.handleInventoryMouseClick(menu.containerId,empty.index,0,ClickType.PICKUP,mc.player);
        }
    }

    public static void after(Move move, AbstractContainerMenu menu) {
        if (move == null || move == BLOCK) return;
        var current = Minecraft.getInstance().player.getInventory().getItem(move.slot());
        var cursor = menu.getCarried();
        if (move.other() != -1) {
            if (!ItemStack.matches(move.before(),current) || ItemStack.isSameItemSameTags(move.before(),current)) {
                Pocket.mark(move.slot(),move.otherMarked());
                Pocket.mark(move.other(),move.marked());
            }
            return;
        }
        boolean merged = !move.cursor().isEmpty() && !move.before().isEmpty()
                && ItemStack.isSameItemSameTags(move.before(),move.cursor());
        boolean placed = !current.isEmpty() && ItemStack.isSameItemSameTags(current,move.cursor());
        boolean picked = !cursor.isEmpty() && ItemStack.isSameItemSameTags(cursor,move.before());
        boolean transfer = merged && current.getCount() > move.before().getCount();
        Pocket.mark(move.slot(), (!placed || merged) && move.marked() ||
                placed && move.held() && (!merged || transfer));
        if (cursor.isEmpty()) Pocket.picked(-1,false);
        else if (picked && !merged) Pocket.picked(move.slot(),move.marked());
        else Pocket.picked(move.origin(),move.held());
    }
}
