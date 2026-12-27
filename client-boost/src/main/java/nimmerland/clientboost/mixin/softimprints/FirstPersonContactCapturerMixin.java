package nimmerland.clientboost.mixin.softimprints;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.nine.softimprints.core.contact.model.render.FirstPersonContactCapturer;
import net.minecraft.world.entity.Entity;
import nimmerland.clientboost.softimprints.MeasuringTurns;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = FirstPersonContactCapturer.class, remap = false)
abstract class FirstPersonContactCapturerMixin {
    // In first person, Soft Imprints 2.8.0 draws the player into nowhere after every frame to measure the feet. Only
    // then ModelContactSnapshotCache.tryBeginLivingCapture decides whether it measures in this frame, and mostly it
    // does not. Its two questions are now asked before the drawing, so only drawings without a result are left out.
    @WrapOperation(method = "captureIfApplicable", at = @At(value = "INVOKE",
            target = "Lcom/nine/softimprints/core/contact/model/ModelContactSupport;"
                    + "shouldCapture(Lnet/minecraft/world/entity/Entity;)Z"),
            require = 1, allow = 1)
    private static boolean nimmerland$drawOnlyToMeasure(Entity player, Operation<Boolean> shouldCapture) {
        if (!shouldCapture.call(player)) return false;
        var turns = (MeasuringTurns) (Object) ModelContactSnapshotCacheAccessor.nimmerland$policy();
        return turns.nimmerland$isDue(player.getId(), ModelContactSnapshotCacheAccessor.nimmerland$frame());
    }
}
