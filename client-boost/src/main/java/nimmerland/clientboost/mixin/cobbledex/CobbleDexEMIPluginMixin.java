package nimmerland.clientboost.mixin.cobbledex;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import nimmerland.clientboost.cobbledex.EmiRound;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Tells {@link EmiRound} what EMI gets. EMI calls both methods in every round of loading, on its own thread. */
@Mixin(targets = "com.cobbledex.emi.CobbleDexEMIPlugin", remap = false)
abstract class CobbleDexEMIPluginMixin {
    @Inject(method = "initialize", at = @At("HEAD"), require = 1, allow = 1)
    private void nimmerland$roundBegins(CallbackInfo callback) {
        EmiRound.begins();
    }

    // CobbleDex 2.32.18 reads the version three times. The first one is what it notes down for the pages.
    @ModifyExpressionValue(method = "register", at = @At(value = "INVOKE", ordinal = 0,
            target = "Lcom/cobbledex/SpawnDataIndex;getDataVersion()J"), require = 1, allow = 1)
    private long nimmerland$roundGetsPages(long version) {
        EmiRound.getsPages(version);
        return version;
    }

    // If CobbleDex fails in here, EMI goes on with the other mods and has no pages. Then a new request is right.
    @WrapMethod(method = "register", require = 1, allow = 1)
    private void nimmerland$noticeFailure(@Coerce Object registry, Operation<Void> original) {
        try {
            original.call(registry);
        } catch (Throwable e) {
            EmiRound.getsNothing();
            throw e;
        }
    }
}
