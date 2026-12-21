package pocket.mixin;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.inventory.Slot;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.gen.Invoker;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;
import pocket.Actions;

@Mixin(value = AbstractContainerScreen.class, remap = false)
abstract class InventoryInput {
    @Shadow protected int field_2776;
    @Shadow protected int field_2800;
    @Invoker("method_2386") protected abstract Slot pocketstack$find(double x, double y);
    @Unique private boolean pocketstack$consumed;

    @Inject(method = "method_25419", at = @At("HEAD"), cancellable = true)
    private void pocketstack$close(CallbackInfo ci) {
        var menu = ((AbstractContainerScreen<?>)(Object)this).getMenu();
        Actions.restore(menu);
        if (pocket.Pocket.holdingFavorite() && !menu.getCarried().isEmpty()) {
            pocket.Pocket.message("Place the favorite in your inventory first");
            ci.cancel();
        }
    }

    @Inject(method = "method_25402", at = @At("HEAD"), cancellable = true)
    private void pocketstack$down(double x, double y, int button, CallbackInfoReturnable<Boolean> cir) {
        if (button != 0) return;
        var screen = (AbstractContainerScreen<?>)(Object)this;
        pocketstack$consumed = Actions.click(screen, field_2776, field_2800, x, y, pocketstack$find(x, y));
        if (pocketstack$consumed) cir.setReturnValue(true);
    }

    @Inject(method = "method_25406", at = @At("HEAD"), cancellable = true)
    private void pocketstack$up(double x, double y, int button, CallbackInfoReturnable<Boolean> cir) {
        if (button == 0 && pocketstack$consumed) {
            pocketstack$consumed = false;
            cir.setReturnValue(true);
        }
    }

    @Inject(method = "method_2385", at = @At("TAIL"))
    private void pocketstack$drawMark(GuiGraphics g, Slot slot, CallbackInfo ci) {
        Actions.drawMark(g, slot);
    }

    @Inject(method = "method_25394", at = @At("TAIL"))
    private void pocketstack$draw(GuiGraphics g, int x, int y, float delta, CallbackInfo ci) {
        Actions.drawButton((AbstractContainerScreen<?>)(Object)this, g, field_2776, field_2800, x, y);
    }
}
