package nimmerland.relicsboost.mixin;

import net.minecraft.world.entity.LivingEntity;
import nimmerland.relicsboost.MantleMemory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(LivingEntity.class)
abstract class LivingEntityMixin implements MantleMemory {
    @Unique private int nimmerland$noMantleTick;

    @Override
    public int nimmerland$noMantleTick() {
        return nimmerland$noMantleTick;
    }

    @Override
    public void nimmerland$setNoMantleTick(int tick) {
        nimmerland$noMantleTick = tick;
    }
}
