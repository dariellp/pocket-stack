package pocket;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;

@Mod(value = "pocketstack", dist = Dist.CLIENT)
public final class PocketStackMod {
    public PocketStackMod(IEventBus bus) {
        bus.addListener(PocketStackMod::registerKeys);
    }

    private static void registerKeys(RegisterKeyMappingsEvent event) {
        event.register(Pocket.STACK);
        event.register(Pocket.OPTIONS);
    }
}
