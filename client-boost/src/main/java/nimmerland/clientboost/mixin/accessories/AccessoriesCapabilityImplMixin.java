package nimmerland.clientboost.mixin.accessories;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

// Every question about the accessories of a player first makes Accessories check up to three times whether the slots
// are still the right ones, in one cache for all players. Sophisticated Backpacks alone asks dozens of times per player
// and frame. The last good answer is now kept right here, until Accessories throws all its answers away.
@Mixin(targets = "io.wispforest.accessories.impl.AccessoriesCapabilityImpl", remap = false)
abstract class AccessoriesCapabilityImplMixin {
    /** Goes up each time Accessories throws its answers away, which it does when the slots are loaded anew. */
    @Unique private static volatile int nimmerland$round;

    @Unique private Object nimmerland$checked;
    @Unique private int nimmerland$checkedIn;

    @Inject(method = "isEntitySlotsValid", at = @At("HEAD"), cancellable = true, require = 1, allow = 1)
    private void nimmerland$knownAnswer(@Coerce Object slots, CallbackInfoReturnable<Boolean> info) {
        if (nimmerland$checked == slots && nimmerland$checkedIn == nimmerland$round) info.setReturnValue(true);
    }

    @Inject(method = "isEntitySlotsValid", at = @At("RETURN"), require = 1)
    private void nimmerland$keepAnswer(@Coerce Object slots, CallbackInfoReturnable<Boolean> info) {
        nimmerland$checked = info.getReturnValue() ? slots : null;
        nimmerland$checkedIn = nimmerland$round;
    }

    @Inject(method = "clearValidationCache", at = @At("RETURN"), require = 1, allow = 1)
    private static void nimmerland$forgetAnswers(boolean ofClient, CallbackInfo info) {
        nimmerland$round++;
    }
}
