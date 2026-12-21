package pocket.fixture;

import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import pocket.Smoke;

@Mixin(value = Minecraft.class, remap = false, priority = 900)
abstract class Game {
    @Inject(method = "method_1574", at = @At("TAIL"))
    private void fixture$tick(CallbackInfo ci) { Smoke.tick((Minecraft)(Object)this); }

    @Inject(method = "method_74189", at = @At("HEAD"), cancellable = true)
    private void fixture$alt(CallbackInfoReturnable<Boolean> cir) {
        if (Smoke.alt()) cir.setReturnValue(true);
    }
}

