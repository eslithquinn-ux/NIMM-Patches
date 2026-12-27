package nimmerland.clientboost.mixin.softimprints;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.sugar.Local;
import com.nine.softimprints.core.contact.model.capture.ModelContactCapturePolicy;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.client.Minecraft;
import nimmerland.clientboost.softimprints.MeasuringTurns;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = ModelContactCapturePolicy.class, remap = false)
abstract class ModelContactCapturePolicyMixin implements MeasuringTurns {
    @Shadow @Final private Set<Integer> immediateRequests;

    /** The creatures that were measured in the air in the game tick nimmerland$airTick. */
    @Unique private final Set<Integer> nimmerland$inAir = ConcurrentHashMap.newKeySet();
    @Unique private long nimmerland$airTick;

    @Shadow public abstract boolean shouldCaptureThisFrame(int creature, long frame);

    /** The same two questions, in the same order, as in ModelContactSnapshotCache.tryBeginLivingCapture. */
    @Override
    public boolean nimmerland$isDue(int creature, long frame) {
        return immediateRequests.contains(creature) || shouldCaptureThisFrame(creature, frame);
    }

    @Override
    public void nimmerland$measuredInAir(int creature) {
        long tick = nimmerland$tick();
        if (tick != nimmerland$airTick) nimmerland$inAir.clear();
        nimmerland$airTick = tick;
        nimmerland$inAir.add(creature);
    }

    @Unique
    private static long nimmerland$tick() {
        var level = Minecraft.getInstance().level;
        return level == null ? -1 : level.getGameTime();
    }

    // Soft Imprints 2.8.0 measures a creature on request, which happens after game ticks, and also in every 12th frame
    // (a setting), then all creatures at once. The added number gives each its own turn. It never changes for a
    // creature, so the time between two turns stays the same. The mask keeps a negative id from leading to frame 0,
    // in which nothing is measured.
    @ModifyVariable(method = "shouldCaptureThisFrame", at = @At("HEAD"), argsOnly = true, require = 1, allow = 1)
    private long nimmerland$ownFrame(long frame, @Local(argsOnly = true) int creature) {
        return frame + (creature & 0xFFFF);
    }

    // A creature in the air that Soft Imprints tracks would be measured in every frame. Once per game tick is enough,
    // because footprints are only made in ticks. A landing is not missed: Soft Imprints then forgets what it measured
    // in the air and requests a new measurement. Requests do not come through here, and the footprint waits until
    // there is a result.
    @ModifyReturnValue(method = "shouldCaptureThisFrame", at = @At("TAIL"), require = 1, allow = 1)
    private boolean nimmerland$oncePerTickInAir(boolean due, @Local(argsOnly = true) int creature) {
        return due && !(nimmerland$inAir.contains(creature) && nimmerland$airTick == nimmerland$tick());
    }

    @Inject(method = "forget", at = @At("HEAD"), require = 1, allow = 1)
    private void nimmerland$forget(int creature, CallbackInfo callback) {
        nimmerland$inAir.remove(creature);
    }

    @Inject(method = "clear", at = @At("HEAD"), require = 1, allow = 1)
    private void nimmerland$forgetAll(CallbackInfo callback) {
        nimmerland$inAir.clear();
    }
}
