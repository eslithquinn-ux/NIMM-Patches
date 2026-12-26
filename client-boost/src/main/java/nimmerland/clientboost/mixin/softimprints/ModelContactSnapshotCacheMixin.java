package nimmerland.clientboost.mixin.softimprints;

import com.nine.softimprints.core.contact.model.ModelContactSnapshotCache;
import com.nine.softimprints.core.contact.model.capture.ModelContactCapturePolicy;
import net.minecraft.world.entity.Entity;
import nimmerland.clientboost.softimprints.MeasuringTurns;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = ModelContactSnapshotCache.class, remap = false)
abstract class ModelContactSnapshotCacheMixin {
    @Shadow @Final private static ModelContactCapturePolicy POLICY;

    // The last return is the only one that says yes: the creature is measured now. The policy itself cannot note this,
    // because it does not know whether the creature is in the air.
    @Inject(method = "tryBeginLivingCapture", at = @At("TAIL"), require = 1, allow = 1)
    private static void nimmerland$noteMeasuredInAir(Entity creature, CallbackInfoReturnable<Boolean> callback) {
        if (!creature.onGround()) ((MeasuringTurns) (Object) POLICY).nimmerland$measuredInAir(creature.getId());
    }
}
