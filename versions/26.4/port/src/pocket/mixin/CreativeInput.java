package pocket.mixin;

import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;
import net.minecraft.client.gui.components.inventory.SlotWidget;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pocket.Actions;
import pocket.Pocket;

// Creative performs inventory clicks itself, bypassing MultiPlayerGameMode's Survival hook.
@Mixin(value = CreativeModeInventoryScreen.class, remap = false)
abstract class CreativeInput {
    @Shadow private Slot destroyItemSlot;
    @Unique private Actions.Move pocketstack$creativeMove;

    @Inject(method = "slotClicked", at = @At("HEAD"), cancellable = true)
    private void pocketstack$before(SlotWidget widget, int id, int button, ContainerInput type, CallbackInfo ci) {
        pocketstack$creativeMove = null;
        Slot slot = widget == null ? null : widget.slot();
        var screen = (CreativeModeInventoryScreen)(Object)this;
        var menu = screen.getMenu();
        boolean trash = slot != null && slot == destroyItemSlot;
        if (trash && type == ContainerInput.QUICK_MOVE && (Actions.anyProtected() || Pocket.holdingFavorite())) {
            Pocket.message("Unmark favorites before clearing your inventory");
            ci.cancel();
            return;
        }
        if (Pocket.holdingFavorite() && type != ContainerInput.QUICK_CRAFT && (trash || id == -999 || type == ContainerInput.THROW)) {
            Actions.restore(menu);
            ci.cancel();
            return;
        }
        // Catalog slots can replace or erase the cursor without a normal inventory click.
        if (Pocket.holdingFavorite() && type != ContainerInput.QUICK_CRAFT && (Actions.index(slot) < 0 || type == ContainerInput.CLONE)) {
            ci.cancel();
            return;
        }
        // Picker wrappers are inserted directly and do not have reliable Slot.index values.
        var move = Actions.before(menu, slot != null ? menu.slots.indexOf(slot) : id, button, type);
        if (move == Actions.BLOCK) ci.cancel();
        else pocketstack$creativeMove = move;
    }

    @Inject(method = "slotClicked", at = @At("RETURN"))
    private void pocketstack$after(SlotWidget widget, int id, int button, ContainerInput type, CallbackInfo ci) {
        Actions.after(pocketstack$creativeMove, ((CreativeModeInventoryScreen)(Object)this).getMenu());
        pocketstack$creativeMove = null;
    }
}
