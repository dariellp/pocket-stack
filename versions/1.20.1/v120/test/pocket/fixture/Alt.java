package pocket.fixture;

import com.mojang.blaze3d.platform.InputConstants;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import pocket.Smoke;

@Mixin(value=InputConstants.class, remap=false)
abstract class Alt {
    @Inject(method="method_15987",at=@At("HEAD"),cancellable=true)
    private static void fixture$alt(long window, int key, CallbackInfoReturnable<Boolean> cir) {
        if (Smoke.alt && key == 342) cir.setReturnValue(true);
    }
}
