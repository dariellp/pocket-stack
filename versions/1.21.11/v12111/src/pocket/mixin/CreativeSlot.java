package pocket.mixin;

import net.minecraft.world.inventory.Slot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(targets = "net.minecraft.class_481$class_484", remap = false)
public interface CreativeSlot {
    @Accessor("field_2898") Slot pocketstack$target();
}

