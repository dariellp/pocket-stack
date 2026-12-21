package pocket.mixin;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.inventory.Slot;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.gen.Invoker;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;
import pocket.Actions;

@Mixin(value = AbstractContainerScreen.class, remap = false)
abstract class InventoryInput {
    @Shadow protected int leftPos;
    @Shadow protected int topPos;
    @Invoker("getHoveredSlot") protected abstract Slot pocketstack$find(double x, double y);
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

    @Inject(method = "extractSlot", at = @At("TAIL"))
    private void pocketstack$drawMark(GuiGraphicsExtractor g, Slot slot, int mx, int my, CallbackInfo ci) {
        Actions.drawMark(g, slot);
    }

    @Inject(method = "extractContents", at = @At("TAIL"))
    private void pocketstack$draw(GuiGraphicsExtractor g, int x, int y, float delta, CallbackInfo ci) {
        Actions.drawButton((AbstractContainerScreen<?>)(Object)this, g, leftPos, topPos, x, y);
    }
}


