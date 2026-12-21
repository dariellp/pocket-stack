package pocket.mixin;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(value = RandomizableContainerBlockEntity.class, remap = false)
public interface LootTableAccess {
    @Accessor("f_59605_") ResourceLocation pocketstack$lootTable();
}
