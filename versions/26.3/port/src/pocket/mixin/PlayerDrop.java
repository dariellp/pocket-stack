package pocket.mixin;

import net.minecraft.client.player.LocalPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pocket.Pocket;

@Mixin(value = net.minecraft.client.multiplayer.MultiPlayerGameMode.class, remap = false)
abstract class PlayerDrop {
    @Inject(method = "dropItem", at = @At("HEAD"), cancellable = true)
    private void pocketstack$drop(LocalPlayer player, boolean full, CallbackInfo ci) {
        if (Pocket.protectedSlot(player.getInventory().getSelectedSlot())) ci.cancel();
    }
}
