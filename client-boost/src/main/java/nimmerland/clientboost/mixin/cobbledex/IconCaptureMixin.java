package nimmerland.clientboost.mixin.cobbledex;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import java.awt.image.BufferedImage;
import nimmerland.clientboost.cobbledex.DirectImage;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(targets = "com.cobbledex.IconCapture", remap = false)
abstract class IconCaptureMixin {
    // CobbleDex 2.32.18 fills this picture of a Pokemon pixel by pixel, and then goes through all of its pixels once
    // more to find the edges of the Pokemon. The slow access to them is a large part of the work.
    @WrapOperation(method = "renderFrame", at = @At(value = "NEW", target = "(III)Ljava/awt/image/BufferedImage;"),
            require = 1, allow = 1)
    private BufferedImage nimmerland$useDirectImage(int width, int height, int type,
            Operation<BufferedImage> original) {
        if (type != BufferedImage.TYPE_INT_ARGB) return original.call(width, height, type);
        return new DirectImage(width, height);
    }
}
