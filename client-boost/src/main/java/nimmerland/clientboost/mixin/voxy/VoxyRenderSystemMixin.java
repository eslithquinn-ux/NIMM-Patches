package nimmerland.clientboost.mixin.voxy;

import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(targets = "me.cortex.voxy.client.core.VoxyRenderSystem", remap = false)
abstract class VoxyRenderSystemMixin {
    // Voxy forces a full garbage collection before it builds a renderer, and the game stands still for it. Nothing
    // needs that: Voxy frees its graphics memory itself, and Java's own collections free what the last renderer and
    // ended threads leave behind. The big part of that, the copy of the block atlas, is used again by voxy-textures.
    @WrapWithCondition(method = "<init>", at = @At(value = "INVOKE", target = "Ljava/lang/System;gc()V"),
            require = 1, allow = 1)
    private static boolean nimmerland$collectNow() {
        return false;
    }
}
