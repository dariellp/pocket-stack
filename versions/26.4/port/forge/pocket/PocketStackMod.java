package pocket;

import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;

@Mod("pocketstack")
public final class PocketStackMod {
    public PocketStackMod() {
        if (FMLEnvironment.dist == Dist.CLIENT) RegisterKeyMappingsEvent.BUS.addListener(PocketStackMod::registerKeys);
    }
    private static void registerKeys(RegisterKeyMappingsEvent event) {
        event.register(Pocket.STACK);
        event.register(Pocket.OPTIONS);
    }
}
