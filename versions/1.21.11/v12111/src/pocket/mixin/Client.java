package pocket.mixin;

import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pocket.Pocket;

@Mixin(value = Minecraft.class, remap = false)
abstract class Client {
    @Inject(method = "method_1508", at = @At("HEAD"))
    private void pocketstack$hands(CallbackInfo ci) {
        var mc = (Minecraft)(Object)this;
        if (mc.player != null && Pocket.favorite(mc.player.getInventory().getSelectedSlot())) {
            while (mc.options.keySwapOffhand.consumeClick()) Pocket.message("Unmark the favorite before swapping hands");
        }
    }

    @Inject(method = "method_1574", at = @At("TAIL"))
    private void pocketstack$tick(CallbackInfo ci) { Pocket.tick((Minecraft)(Object)this); }

    @Inject(method = "close", at = @At("HEAD"))
    private void pocketstack$save(CallbackInfo ci) { Pocket.flush(); }
}

