package nimmerland.clientboost.mixin.voxy;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import nimmerland.clientboost.voxy.AtlasHolder;
import nimmerland.clientboost.voxy.BlockAtlasCopy;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(targets = "me.cortex.voxy.client.core.model.bakery.SoftwareModelTextureBakery", remap = false)
abstract class SoftwareModelTextureBakeryMixin {
    // Voxy builds a new renderer at every join and change of dimension, and each time Roxy 0.4.2.1 reads the whole
    // block atlas back from the graphics card. Apart from the frames of animated textures the atlas only changes
    // when the game loads its resources, so the last copy is right until then. TextureAtlasMixin drops it then.
    @WrapOperation(method = "setupTexture", at = @At(value = "INVOKE",
            target = "Lnet/rasanovum/roxy/bridge/RoxyTextureBridge;setupBlockAtlas(Ljava/lang/Object;)V"),
            require = 1, allow = 1)
    private void nimmerland$readAtlasOnce(Object rasterizer, Operation<Void> read) {
        var holder = (AtlasHolder) rasterizer;
        if (BlockAtlasCopy.giveTo(holder)) return;
        read.call(rasterizer);
        BlockAtlasCopy.takeFrom(holder);
    }

    // A renderer ends here. From now on nothing else holds the copy, and the next renderer usually comes at once.
    @Inject(method = "free", at = @At("HEAD"), require = 1, allow = 1)
    private void nimmerland$keepForNextRenderer(CallbackInfo callback) {
        BlockAtlasCopy.stillWanted();
    }
}
