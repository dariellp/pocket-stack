package pocket.mixin;

import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ClickType;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pocket.Actions;

@Mixin(value = MultiPlayerGameMode.class, remap = false)
abstract class Clicks {
    @Unique private Actions.Move pocketstack$move;

    @Inject(method = "handleInventoryMouseClick", at = @At("HEAD"), cancellable = true)
    private void pocketstack$before(int sync, int id, int button, ClickType type, Player player, CallbackInfo ci) {
        pocketstack$move = null;
        if (sync != player.containerMenu.containerId) return;
        var move = Actions.before(player.containerMenu, id, button, type);
        if (move == Actions.BLOCK) ci.cancel();
        else pocketstack$move = move;
    }

    @Inject(method = "handleInventoryMouseClick", at = @At("RETURN"))
    private void pocketstack$after(int sync, int id, int button, ClickType type, Player player, CallbackInfo ci) {
        Actions.after(pocketstack$move, player.containerMenu);
        pocketstack$move = null;
    }
}


