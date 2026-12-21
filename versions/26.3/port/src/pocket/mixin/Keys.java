package pocket.mixin;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.Options;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pocket.Pocket;

@Mixin(value = Options.class, remap = false)
abstract class Keys {
    @Shadow @Mutable @Final public KeyMapping[] keyMappings;

    @Inject(method = "load", at = @At("HEAD"))
    private void pocketstack$register(CallbackInfo ci) {
        for (KeyMapping key : keyMappings) if (key == Pocket.STACK) return;
        int n = keyMappings.length;
        keyMappings = java.util.Arrays.copyOf(keyMappings, n + 2);
        keyMappings[n] = Pocket.STACK;
        keyMappings[n + 1] = Pocket.OPTIONS;
    }
}
