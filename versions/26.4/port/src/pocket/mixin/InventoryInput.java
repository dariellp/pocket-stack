package pocket.mixin;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.inventory.Slot;
import org.spongepowered.asm.mixin.*;
import net.minecraft.client.gui.components.inventory.SlotGroup;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;
import pocket.Actions;

@Mixin(value = AbstractContainerScreen.class, remap = false)
abstract class InventoryInput {
    @Shadow protected int leftPos;
    @Shadow protected int topPos;
    @Shadow @Final private java.util.List<SlotGroup> slotGroups;

    // Use the event coordinates, including for clicks between render frames.
    @Unique private Slot pocketstack$find(double x, double y) {
        for (var group : slotGroups) for (var widget : group.children()) {
            if (widget.isMouseOver(x, y)) return widget.slot();
        }
        return null;
    }
    @Unique private boolean pocketstack$consumed;

    @Inject(method = "onClose", at = @At("HEAD"), cancellable = true)
    private void pocketstack$close(CallbackInfo ci) {
        var menu = ((AbstractContainerScreen<?>)(Object)this).getMenu();
        Actions.restore(menu);
        if (pocket.Pocket.holdingFavorite() && !menu.getCarried().isEmpty()) {
            pocket.Pocket.message("Place the favorite in your inventory first");
            ci.cancel();
        }
    }

    @Inject(method = "mouseClicked", at = @At("HEAD"), cancellable = true)
    private void pocketstack$down(net.minecraft.client.input.MouseButtonEvent event, boolean doubleClick, CallbackInfoReturnable<Boolean> cir) {
        if (event.button() != com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT) return;
        double x = event.x(), y = event.y();
        var screen = (AbstractContainerScreen<?>)(Object)this;
        pocketstack$consumed = Actions.click(screen, leftPos, topPos, x, y, pocketstack$find(x, y), event.hasAltDown());
        if (pocketstack$consumed) cir.setReturnValue(true);
    }

    @Inject(method = "mouseReleased", at = @At("HEAD"), cancellable = true)
    private void pocketstack$up(net.minecraft.client.input.MouseButtonEvent event, CallbackInfoReturnable<Boolean> cir) {
        if (event.button() == com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT && pocketstack$consumed) {
            pocketstack$consumed = false;
            cir.setReturnValue(true);
        }
    }

    @Inject(method = "extractSlots", at = @At("TAIL"))
    private void pocketstack$drawMark(GuiGraphicsExtractor g, CallbackInfo ci) {
        for (var group : slotGroups) for (var widget : group.children()) {
            if (widget.isVisible() && widget.slot().isActive())
                Actions.drawMark(g, widget.slot(), widget.getX() + 1, widget.getY() + 1);
        }
    }

    @Inject(method = "extractContents", at = @At("TAIL"))
    private void pocketstack$draw(GuiGraphicsExtractor g, CallbackInfo ci) {
        Actions.drawButton((AbstractContainerScreen<?>)(Object)this, g, leftPos, topPos, g.mouseX(), g.mouseY());
    }
}


