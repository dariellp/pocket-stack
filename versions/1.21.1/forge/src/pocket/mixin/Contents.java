package pocket.mixin;

import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.game.ClientboundContainerSetContentPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pocket.Remote;

@Mixin(value=ClientPacketListener.class, remap=false)
abstract class Contents {
    @Inject(method="handleContainerContent",at=@At("TAIL"))
    private void pocketstack$sync(ClientboundContainerSetContentPacket packet, CallbackInfo ci) {
        Remote.sync(packet.getContainerId());
    }
}
