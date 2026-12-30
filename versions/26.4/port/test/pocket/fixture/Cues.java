package pocket.fixture;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pocket.Smoke;

// Count requests without overriding the user's audio or particle settings.
@Mixin(value=SimpleSoundInstance.class, remap=false)
abstract class PickupCue {
    @Inject(method="forUI(Lnet/minecraft/core/Holder;FF)Lnet/minecraft/client/resources/sounds/SimpleSoundInstance;",at=@At("HEAD"))
    private static void fixture$sound(net.minecraft.core.Holder<SoundEvent> sound,float pitch,float volume,CallbackInfoReturnable<SimpleSoundInstance> ci) {
        if (sound.value()==SoundEvents.AMETHYST_BLOCK_CHIME && pitch==1.08F) {
            Smoke.sounds++;
            Smoke.volume=volume;
        }
    }
}

@Mixin(value=ClientLevel.class, remap=false)
abstract class StorageSparks {
    @Inject(method="addParticle(Lnet/minecraft/core/particles/ParticleOptions;DDDDDD)V",at=@At("HEAD"))
    private void fixture$sparks(ParticleOptions effect,double x,double y,double z,double dx,double dy,double dz,CallbackInfo ci) {
        if (effect instanceof net.minecraft.core.particles.DustParticleOptions dust) {
            var color=dust.getColor();
            if (color.x()>color.y()) {
                Smoke.red++;
                Smoke.redMin=Math.min(Smoke.redMin,x);
                Smoke.redMax=Math.max(Smoke.redMax,x);
            } else if (color.y()>color.x()) Smoke.green++;
        }
        if (effect==ParticleTypes.HAPPY_VILLAGER && dy==0.025) Smoke.sparks++;
    }
}
