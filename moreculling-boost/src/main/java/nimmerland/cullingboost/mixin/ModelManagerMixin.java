// SPDX-License-Identifier: GPL-3.0-only
// Based on MoreCulling 1.0.11 by FX - PR0CESS and 1Foxy2 (https://github.com/FxMorin/MoreCulling).
// Changed in December 2026 for Nimmerland: shapes are worked out later, when a block is first drawn.
package nimmerland.cullingboost.mixin;

import net.minecraft.client.resources.model.ModelManager;
import nimmerland.cullingboost.ModelReload;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ModelManager.class)
abstract class ModelManagerMixin {
    // Both methods delete the block textures: "apply" before it puts the new models in place, "close" when the game
    // ends. A thread that reads a deleted texture crashes the game. If a reload fails in the middle, nothing is read
    // until the next one.
    @Inject(method = {"apply", "close"}, at = @At("HEAD"), require = 2, allow = 2)
    private void nimmerland$stopReading(CallbackInfo callback) {
        ModelReload.begin();
    }

    @Inject(method = "apply", at = @At("RETURN"), require = 1, allow = 1)
    private void nimmerland$readNewModels(CallbackInfo callback) {
        ModelReload.end();
    }
}
