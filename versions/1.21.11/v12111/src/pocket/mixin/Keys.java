package pocket.mixin;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.Options;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pocket.Pocket;

@Mixin(value = Options.class, remap = false)
abstract class Keys {
    @Shadow @Mutable @Final public KeyMapping[] field_1839;

    @Inject(method = "method_1636", at = @At("HEAD"))
    private void pocketstack$register(CallbackInfo ci) {
        for (KeyMapping key : field_1839) if (key == Pocket.STACK) return;
        int n = field_1839.length;
        field_1839 = java.util.Arrays.copyOf(field_1839, n + 2);
        field_1839[n] = Pocket.STACK;
        field_1839[n + 1] = Pocket.OPTIONS;
    }
}

