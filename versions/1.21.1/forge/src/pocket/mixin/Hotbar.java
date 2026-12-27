package pocket.mixin;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pocket.Pocket;

@Mixin(value = Gui.class, remap = false)
abstract class Hotbar {
    @Inject(method = "renderCrosshair", at = @At("TAIL"), require = 0)
    private void pocketstack$aim(GuiGraphics g, DeltaTracker delta, CallbackInfo ci) {
        pocket.Actions.drawAimIcon(g);
    }

    @Inject(method = "renderSlot", at = @At("TAIL"))
    private void pocketstack$badge(GuiGraphics g, int x, int y, DeltaTracker delta, Player player,
                                    ItemStack stack, int seed, CallbackInfo ci) {
        if (stack.isEmpty() || player != net.minecraft.client.Minecraft.getInstance().player) return;
        int i = player.getOffhandItem() == stack ? Pocket.OFFHAND : seed - 1;
        if ((i < 0 || i > 8 && i != Pocket.OFFHAND) || player.getInventory().getItem(i) != stack || !Pocket.favorite(i)) return;
        g.pose().pushPose();
        g.pose().translate(0,0,300);
        g.fill(x-1,y-1,x+5,y+5,0xaa382507);
        g.fill(x,y,x+4,y+3,0xffffc83e);
        g.fill(x,y+3,x+1,y+4,0xffffc83e);
        g.fill(x+3,y+3,x+4,y+4,0xffffc83e);
        g.pose().popPose();
    }
}
