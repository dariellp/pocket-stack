package pocket.mixin;

import net.minecraft.client.player.LocalPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import pocket.Pocket;

@Mixin(value = LocalPlayer.class, remap = false)
abstract class PlayerDrop {
    @Inject(method = "method_7290", at = @At("HEAD"), cancellable = true)
    private void pocketstack$drop(boolean full, CallbackInfoReturnable<Boolean> ci) {
        if (Pocket.protectedSlot(((LocalPlayer)(Object)this).getInventory().getSelectedSlot())) ci.setReturnValue(false);
    }
}

