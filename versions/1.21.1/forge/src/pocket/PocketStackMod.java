package pocket;

import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;

@Mod("pocketstack")
public final class PocketStackMod {
    @Mod.EventBusSubscriber(modid = "pocketstack", bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
    public static final class ClientEvents {
        @SubscribeEvent
        public static void registerKeys(RegisterKeyMappingsEvent event) {
            event.register(Pocket.STACK);
            event.register(Pocket.OPTIONS);
        }
    }
}
