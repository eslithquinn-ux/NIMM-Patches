package nimmerland.clientboost.mixin.cobbledex;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.client.Minecraft;
import nimmerland.clientboost.cobbledex.EmiRound;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(targets = "com.cobbledex.RecipeViewerReloader", remap = false)
abstract class RecipeViewerReloaderMixin {
    @Shadow private static volatile long targetDataVersion;

    // When CobbleDex 2.32.18 has new data, it asks EMI to load again until EMI has it, up to six times. It also
    // does that while EMI is already loading this very data, and EMI then starts all over. Such a request is left
    // out and does not count. The second call of isStale stays as it is, it decides whether CobbleDex is done.
    @ModifyExpressionValue(method = "tick", at = @At(value = "INVOKE", ordinal = 0,
            target = "Lcom/cobbledex/RecipeViewerReloader$Viewer;isStale()Z"), require = 1, allow = 1)
    private boolean nimmerland$needsRequest(boolean stale) {
        return stale && EmiRound.needsRequest(targetDataVersion);
    }

    // CobbleDex cuts its pages to the height of the window and asks EMI to load again when that has changed. Some
    // screens change the scale of the interface while they are open, those of Relics for example. That is no new
    // window size, and it would cost two rounds: one with the screen open and one after it is closed.
    @WrapMethod(method = "checkPageBudgets", require = 1, allow = 1)
    private void nimmerland$checkWithoutScreen(Operation<Void> original) {
        if (Minecraft.getInstance().screen == null) original.call();
    }

    @Inject(method = "checkEmiPageBudget", at = @At(value = "INVOKE",
            target = "Lcom/cobbledex/RecipeViewerReloader;scheduleReload()V"), require = 1, allow = 1)
    private void nimmerland$pagesNoLongerFit(CallbackInfo callback) {
        EmiRound.heightChanged();
    }
}
