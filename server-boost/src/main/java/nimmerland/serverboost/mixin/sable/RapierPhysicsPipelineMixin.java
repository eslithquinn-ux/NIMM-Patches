package nimmerland.serverboost.mixin.sable;

import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
import it.unimi.dsi.fastutil.objects.Object2ObjectMap;
import it.unimi.dsi.fastutil.objects.ReferenceList;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(targets = "dev.ryanhcode.sable.physics.impl.rapier.RapierPhysicsPipeline", remap = false)
abstract class RapierPhysicsPipelineMixin {
    /** For so long an empty world is still calculated, so that nothing of the last build stays behind. */
    @Unique private static final int nimmerland$STEPS_AFTER = 100;

    @Shadow @Final private Int2ObjectMap<?> activeSubLevels;
    @Shadow @Final private Object2ObjectMap<?, ?> activeContraptions;
    @Shadow @Final private ReferenceList<?> queuedWakeUps;
    /** Ropes and boxes tell only the engine when they are gone. A world that had one is always calculated. */
    @Unique private boolean nimmerland$hadRopeOrBox;
    @Unique private int nimmerland$emptySteps;

    // Sable calculates the physics of every world twice per tick, also where nothing flies. Each time it wakes up
    // the threads of the engine for nothing.
    @Inject(method = "physicsTick", at = @At("HEAD"), cancellable = true)
    private void nimmerland$nothingToMove(double seconds, CallbackInfo info) {
        if (nimmerland$hadRopeOrBox || !activeSubLevels.isEmpty() || !activeContraptions.isEmpty() || !queuedWakeUps.isEmpty()) {
            nimmerland$emptySteps = 0;
        } else if (nimmerland$emptySteps < nimmerland$STEPS_AFTER) {
            nimmerland$emptySteps++;
        } else {
            info.cancel();
        }
    }

    @Inject(method = {"addRope", "addBox"}, at = @At("HEAD"))
    private void nimmerland$ropeOrBox(CallbackInfoReturnable<?> info) {
        nimmerland$hadRopeOrBox = true;
    }
}
