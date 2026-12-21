package pocket.fixture;

import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pocket.Smoke;

@Mixin(value=Minecraft.class, remap=false, priority=900)
abstract class Game {
    @Inject(method="method_1574",at=@At("TAIL"))
    private void fixture$tick(CallbackInfo ci) {
        if (Boolean.getBoolean("pocketstack.disposable")) Smoke.tick((Minecraft)(Object)this);
    }
}
