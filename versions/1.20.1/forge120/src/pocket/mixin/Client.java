package pocket.mixin;

import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pocket.Pocket;

@Mixin(value = Minecraft.class, remap = false)
abstract class Client {
    @Inject(method = "m_91279_", at = @At(value = "NEW", target = "net/minecraft/network/protocol/game/ServerboundPlayerActionPacket"))
    private void pocketstack$hands(CallbackInfo ci) {
        var mc = (Minecraft)(Object)this;
        if (mc.player != null) Pocket.watchHands(mc.player.getInventory().selected);
    }

    @Inject(method = "m_91398_", at = @At("TAIL"))
    private void pocketstack$tick(CallbackInfo ci) { Pocket.tick((Minecraft)(Object)this); }

    @Inject(method = "m_91393_", at = @At("HEAD"))
    private void pocketstack$save(CallbackInfo ci) { Pocket.shutdown(); }
}
