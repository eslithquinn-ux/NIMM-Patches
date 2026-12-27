package nimmerland.relicsboost.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import it.hurts.sskirillss.relics.items.relics.back.GlitchyMantleItem;
import it.hurts.sskirillss.relics.utils.RelicStacks;
import net.minecraft.world.entity.LivingEntity;
import nimmerland.relicsboost.MantleMemory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = GlitchyMantleItem.class, remap = false)
abstract class GlitchyMantleItemMixin {
    // Relics 0.12.13 asks these two questions for every block that a creature might touch, and searches
    // everything that the creature carries each time. After a search without a result the answer stays "no"
    // until the creature's next tick, so a mantle that was just put on can start to work one tick late.
    // A creature that wears a mantle is never remembered. Relics decides about it as before.
    @Inject(method = {"canWalkOnAir", "canPhase"}, at = @At("HEAD"), cancellable = true, require = 2, allow = 2)
    private static void nimmerland$useMemory(LivingEntity entity, CallbackInfoReturnable<Boolean> callback) {
        if (!(entity instanceof MantleMemory memory)) return;
        int tick = memory.nimmerland$noMantleTick();
        // 0 means "not searched yet". A creature that never ticks, like the player of a machine, stays at 0.
        if (tick > 0 && tick == entity.tickCount) callback.setReturnValue(false);
    }

    @ModifyExpressionValue(method = {"canWalkOnAir", "canPhase"}, at = @At(value = "INVOKE",
            target = "Lit/hurts/sskirillss/relics/utils/RelicStacks$Lookup;located()"
                    + "Lit/hurts/sskirillss/relics/utils/RelicStacks;"), require = 2, allow = 2)
    private static RelicStacks nimmerland$remember(RelicStacks found, @Local(argsOnly = true) LivingEntity entity) {
        if (found.isEmpty() && entity instanceof MantleMemory memory) {
            memory.nimmerland$setNoMantleTick(entity.tickCount);
        }
        return found;
    }
}
