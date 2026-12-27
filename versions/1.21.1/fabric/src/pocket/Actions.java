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

    private static boolean recipeBookOpen(Screen screen) {
        if (screen instanceof InventoryScreen) {
            for (var child : screen.children()) {
                if (child instanceof net.minecraft.client.gui.screens.recipebook.RecipeBookComponent book)
                    return book.isVisible();
            }
        }
        return false;
    }

    static boolean visible(Screen screen) {
        if (!Pocket.prefs().button || !Pocket.prefs().active) return false;
        // In the narrow layout the book replaces the inventory. No hidden clicks.
        if (screen instanceof InventoryScreen) return screen.width >= 379 || !recipeBookOpen(screen);
        return playerTab(screen);
    }

    static int buttonWidth() { return Pocket.prefs().compact ? 20 : 48; }

    // Never write temporary layout changes back to the player's offsets.
    // Drawing, tooltips and clicks all use the same coordinates.
    static int buttonX(Screen screen, int left, int top) {
        int w = buttonWidth();
        int dx = Pocket.prefs().offsetX;
        if (playerTab(screen)) return left + net.minecraft.util.Mth.clamp(185 - w + dx, 128, 190 - w);
        int wanted = left + 176 - w + dx;
        int y = buttonY(screen, left, top);
        if (y < top + 166 && y + 16 > top) {
            boolean fitsRight = left + 178 + w < screen.width;
            boolean preferLeft = wanted + w / 2 < left + 88 && left > w + 2 && !recipeBookOpen(screen);
            wanted = preferLeft || !fitsRight ? Math.min(wanted, left - w - 2) : Math.max(wanted, left + 178);
        }
        return net.minecraft.util.Mth.clamp(wanted, 1, screen.width - w - 1);
    }

    static int buttonY(Screen screen, int left, int top) {
        if (playerTab(screen)) return top + net.minecraft.util.Mth.clamp(8 + Pocket.prefs().offsetY, 5, 35);
        int y = top + 169 + Pocket.prefs().offsetY;
        if (left + 178 + buttonWidth() >= screen.width && (left <= buttonWidth()+2 || recipeBookOpen(screen)))
            y = Math.max(y, top + 169);
        return net.minecraft.util.Mth.clamp(y, 1, screen.height - 17);
    }

    private static boolean inside(double mx, double my, int x, int y) {
        return mx >= x && mx < x + buttonWidth() && my >= y && my < y + 16;
    }

    // A miniature chest and a minus badge, outside the reticle and attack meter.
    // This never writes to Minecraft's action bar or to the quick-stack result.
    public static void drawAimIcon(GuiGraphics g) {
        if (!Exclusions.aimIconVisible(Minecraft.getInstance())) return;
        int x = g.guiWidth()/2 + 11, y = g.guiHeight()/2 - 4;
        g.fill(x, y, x+8, y+7, 0xd51e1710);
        g.fill(x+1, y+1, x+7, y+3, 0xe6efb866);
        g.fill(x+1, y+4, x+7, y+6, 0xe6ae6a35);
        g.fill(x+3, y+2, x+5, y+5, 0xf5fff0c9);
        g.fill(x+4, y+3, x+11, y+8, 0xf5261113);
        g.fill(x+5, y+4, x+10, y+7, 0xffc84341);
        g.fill(x+6, y+5, x+9, y+6, 0xfffff7ed);
    }

    static void drawStack(GuiGraphics g, int x, int y, boolean hover) {
        int w = buttonWidth();
        g.fill(x,y,x+w,y+16,hover ? 0xffffffff : 0xff10171a);
        g.fill(x+1,y+1,x+w-1,y+15,hover ? 0xff36766b : 0xff23413e);
        g.fill(x+1,y+1,x+w-1,y+2,hover ? 0xffc5ffe4 : 0xff82bba2);
        g.fill(x+1,y+14,x+w-1,y+15,0xff162b2a);
        int a = x + (Pocket.prefs().compact ? 4 : 3);
        g.fill(a,y+3,a+12,y+13,0xff261c19);
        g.fill(a+1,y+4,a+11,y+7,0xfff9bc53);
        g.fill(a+1,y+8,a+11,y+12,0xffc47635);
        g.fill(a+5,y+6,a+7,y+10,0xfff9f0ba);
        if (!Pocket.prefs().compact) g.drawCenteredString(Minecraft.getInstance().font,"Stack",x+31,y+4,0xffffffff);
    }

    public static boolean click(AbstractContainerScreen<?> screen, int left, int top, double mx, double my, Slot slot) {
        int index = index(slot);
        if (Screen.hasAltDown() && Pocket.prefs().favorites && Pocket.playerSlot(index)
                && slot.hasItem() && screen.getMenu().getCarried().isEmpty()) {
            Remote.manualInput();
            boolean now = !Pocket.favorite(index);
            Pocket.mark(index, now);
            Pocket.message(now ? "Favorite added" : "Favorite removed");
            return true;
        }
        if (visible(screen) && inside(mx, my, buttonX(screen, left, top), buttonY(screen, left, top))) {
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
        int x = buttonX(screen, left, top), y = buttonY(screen, left, top);
        boolean hover = inside(mx, my, x, y);
        g.pose().pushPose();
        g.pose().translate(0, 0, 320);
        drawStack(g, x, y, hover);
        String result = Pocket.status();
        if (!result.isEmpty()) {
            int width = mc.font.width(result);
            int sx = net.minecraft.util.Mth.clamp((screen.width-width)/2, 3, Math.max(3,screen.width-width-3));
            int sy = top >= 16 ? top - 14 : screen.height - 13;
            if (playerTab(screen)) sy = Math.min(screen.height - 13, top + 172);
            g.fill(sx-2,sy-2,sx+width+2,sy+10,0xed131919);
            g.drawString(mc.font, result, sx, sy, 0xfff9eaba);
        } else if (hover) {
            g.renderTooltip(mc.font, Component.literal("Quick stack"), mx, my);
        }
        g.pose().popPose();
    }

    public record Move(int slot, int other, boolean marked, boolean otherMarked, boolean held,
                       int origin, ItemStack before, ItemStack cursor, int[] dragCounts) {}

    public static Move before(AbstractContainerMenu menu, int id, int button, ClickType type) {
        Remote.manualInput();
        Slot slot = id >= 0 && id < menu.slots.size() ? menu.getSlot(id) : null;
        int i = index(slot);
        boolean favorite = Pocket.favorite(i);
        boolean held = Pocket.carrying() && !menu.getCarried().isEmpty();
        if (type == ClickType.SWAP) {
            boolean other = Pocket.favorite(button);
            if (!favorite && !other) return null;
            if (!Pocket.playerSlot(i) || (button != Pocket.OFFHAND && (button < 0 || button > 8))) return BLOCK;
            return new Move(i,button,favorite,other,false,-1,slot.getItem().copy(),ItemStack.EMPTY,null);
        }
        if (type == ClickType.PICKUP_ALL && Pocket.prefs().favorites) {
            for (Slot s : menu.slots) if (Pocket.favorite(index(s)) &&
                    ItemStack.isSameItemSameComponents(s.getItem(), menu.getCarried())) {
                collectLoose(menu, slot, button);
                return BLOCK;
            }
        }
        if (!favorite && !held) return null;
        if (type == ClickType.THROW && Pocket.prefs().guard) return BLOCK;
        // A tiny mouse movement while placing a stack can turn a click into a
        // start/add/end drag. Keep vanilla's sequence, ignoring non-player targets.
        if (type == ClickType.QUICK_CRAFT && held) {
            int phase = button & 3;
            if (phase == 1 && !Pocket.playerSlot(i)) return BLOCK;
            if (phase != 2) return null;
            int[] counts = new int[Pocket.OFFHAND + 1];
            var bag = Minecraft.getInstance().player.getInventory();
            for (int n = 0; n < counts.length; n++) {
                if (Pocket.playerSlot(n)) counts[n] = bag.getItem(n).getCount();
            }
            return new Move(-1,-1,false,false,true,Pocket.origin(),ItemStack.EMPTY,
                    menu.getCarried().copy(),counts);
        }
        if (type == ClickType.QUICK_MOVE) {
            if (favorite) shiftFavorite(menu, i);
            return BLOCK;
        }
        if (type != ClickType.PICKUP) return null;
        if (id == -999 && held) {
            if (!Pocket.holdingFavorite()) return null;
            restore(menu);
            return BLOCK;
        }
        if (!Pocket.playerSlot(i)) {
            Pocket.message("Place the favorite in a player slot");
            return BLOCK;
        }
        return new Move(i,-1,favorite,false,held,Pocket.origin(),slot.getItem().copy(),menu.getCarried().copy(),null);
    }

    // PICKUP_ALL has no server-side filter for client favorites. Use the vacated
    // player slot as the merge target and return the finished stack to the cursor.
    private static void collectLoose(AbstractContainerMenu menu, Slot target, int button) {
        var mc = Minecraft.getInstance();
        if (mc.player == null || mc.gameMode == null || !Pocket.playerSlot(index(target))) return;
        boolean creative = mc.screen instanceof CreativeModeInventoryScreen;
        if (creative) {
            if (!playerTab(mc.screen) || !(target instanceof CreativeSlot wrapper)) return;
            target = wrapper.pocketstack$target();
            menu = mc.player.inventoryMenu;
        }
        var item = menu.getCarried().copy();
        int limit = item.getMaxStackSize();
        if (item.isEmpty() || item.getCount() >= limit || target.hasItem()
                || !target.mayPickup(mc.player) || !target.mayPlace(item) || target.getMaxStackSize(item) < limit) return;

        boolean started = false;
        // Like vanilla, take partial stacks first, then full ones.
        for (int pass = 0; pass < 2; pass++) {
            for (int n = 0; n < menu.slots.size(); n++) {
                Slot donor = menu.getSlot(button == 0 ? n : menu.slots.size() - 1 - n);
                int i = index(donor);
                if (donor == target || !Pocket.playerSlot(i) || Pocket.favorite(i)
                        || !ItemStack.isSameItemSameComponents(item, donor.getItem())
                        || (donor.getItem().getCount() >= limit) != (pass == 1)
                        || !donor.mayPickup(mc.player) || !donor.mayPlace(item)
                        || !menu.canTakeItemForPickAll(item, donor)) continue;
                if (!started) {
                    pickup(menu, target, creative);
                    started = true;
                }
                if (!menu.getCarried().isEmpty() || !ItemStack.isSameItemSameComponents(item, target.getItem())) return;
                pickup(menu, donor, creative);
                if (!ItemStack.isSameItemSameComponents(item, menu.getCarried())) return;
                pickup(menu, target, creative);
                // Leave overflow in the same donor slot. Stop on an unexpected menu result.
                if (!menu.getCarried().isEmpty()) {
                    if (donor.hasItem() || !ItemStack.isSameItemSameComponents(item, menu.getCarried())) return;
                    pickup(menu, donor, creative);
                    if (!menu.getCarried().isEmpty()) return;
                }
                if (target.getItem().getCount() >= limit) {
                    pickup(menu, target, creative);
                    return;
                }
            }
        }
        if (started) pickup(menu, target, creative);
    }

    // A number-key swap into an empty slot moves one whole stack. Vanilla
    // quick-move can merge it, equip it or send it into an open container.
    private static void shiftFavorite(AbstractContainerMenu menu, int source) {
        var mc = Minecraft.getInstance();
        if (mc.player == null || mc.gameMode == null || !menu.getCarried().isEmpty()) return;
        boolean creative = playerTab(mc.screen);
        if (source < 0 || source >= 36 || !(creative || menu == mc.player.inventoryMenu)
                || (mc.screen instanceof CreativeModeInventoryScreen && !creative)) {
            Pocket.message("Favorite kept • Move it in your inventory");
            return;
        }
        var inventory = mc.player.inventoryMenu;
        boolean toHotbar = source >= 9;
        var from = inventory.getSlot(toHotbar ? source : 36 + source);
        if (index(from) != source || !from.mayPickup(mc.player)) return;
        for (int n = toHotbar ? 36 : 9; n < (toHotbar ? 45 : 36); n++) {
            var target = inventory.getSlot(n);
            if (target.hasItem() || !target.mayPlace(from.getItem())
                    || target.getMaxStackSize(from.getItem()) < from.getItem().getCount()) continue;
            var backpack = toHotbar ? from : target;
            int hotbar = toHotbar ? index(target) : source;
            playerClick(inventory, backpack, hotbar, ClickType.SWAP, creative);
            return;
        }
        Pocket.message(toHotbar ? "Favorite kept • Hotbar full" : "Favorite kept • Inventory full");
    }


    private static void pickup(AbstractContainerMenu menu, Slot slot, boolean creative) {
        playerClick(menu, slot, 0, ClickType.PICKUP, creative);
    }

    private static void playerClick(AbstractContainerMenu menu, Slot slot, int button, ClickType type, boolean creative) {
        var mc = Minecraft.getInstance();
        if (creative) {
            Move move = before(menu, slot.index, button, type);
            if (move == BLOCK) return;
            menu.clicked(slot.index, button, type, mc.player);
            menu.broadcastChanges();
            after(move, menu);
        } else {
            mc.gameMode.handleInventoryMouseClick(menu.containerId, slot.index, button, type, mc.player);
        }
    }


    public static final Move BLOCK = new Move(-1,-1,false,false,false,-1,ItemStack.EMPTY,ItemStack.EMPTY,null);

    public static boolean anyProtected() {
        for (int i = 0; i < 36; i++) if (Pocket.protectedSlot(i)) return true;
        return Pocket.protectedSlot(Pocket.OFFHAND);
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
            if (!Pocket.playerSlot(i) || !s.mayPlace(menu.getCarried())) continue;
            if (i == Pocket.origin() && (!s.hasItem() ||
                    (ItemStack.isSameItemSameComponents(s.getItem(),menu.getCarried())
                    && s.getItem().getCount()+menu.getCarried().getCount() <= s.getMaxStackSize(menu.getCarried())))) {
                empty = s;
                break;
            }
            if (i != Pocket.OFFHAND && !s.hasItem() && empty == null) empty = s;
        }
        if (empty == null) return;
        pickup(menu, empty, creative);
    }

    public static void after(Move move, AbstractContainerMenu menu) {
        if (move == null || move == BLOCK) return;
        var bag = Minecraft.getInstance().player.getInventory();
        var cursor = menu.getCarried();
        if (move.dragCounts() != null) {
            // Splitting off individual items leaves the favorite on the cursor.
            // When the drag empties it, retain one mark on the largest portion.
            if (!cursor.isEmpty()) return;
            int best = -1, largest = 0;
            for (int i = 0; i < move.dragCounts().length; i++) {
                if (!Pocket.playerSlot(i)) continue;
                var stack = bag.getItem(i);
                int added = stack.getCount() - move.dragCounts()[i];
                if (added <= 0 || !ItemStack.isSameItemSameComponents(stack, move.cursor())) continue;
                if (added > largest || (added == largest && i == move.origin())) {
                    best = i;
                    largest = added;
                }
            }
            if (best >= 0) Pocket.mark(best, true);
            Pocket.picked(-1, false);
            return;
        }
        var current = bag.getItem(move.slot());
        if (move.other() != -1) {
            if (!ItemStack.matches(move.before(),current) || ItemStack.isSameItemSameComponents(move.before(),current)) {
                Pocket.mark(move.slot(),move.otherMarked());
                Pocket.mark(move.other(),move.marked());
            }
            return;
        }
        // Let vanilla decide counts first. A split leaves the mark on the remainder.
        // Only a complete move (including a swap or the last item) transfers it.
        boolean slotKept = !current.isEmpty() && ItemStack.isSameItemSameComponents(current, move.before());
        boolean cursorKept = !cursor.isEmpty() && ItemStack.isSameItemSameComponents(cursor, move.cursor());
        boolean received = !current.isEmpty() && !cursorKept && ItemStack.isSameItemSameComponents(current, move.cursor());
        boolean picked = !cursor.isEmpty() && !slotKept && ItemStack.isSameItemSameComponents(cursor, move.before());
        Pocket.mark(move.slot(), slotKept && move.marked() || received && move.held());
        if (cursorKept) Pocket.picked(move.origin(), move.held());
        else Pocket.picked(move.slot(), picked && move.marked());
    }
}
