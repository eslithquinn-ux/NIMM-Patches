package nimmerland.clientboost.mixin.voxy;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import me.cortex.voxy.client.core.gl.Capabilities;
import nimmerland.clientboost.voxy.FarTerrainMemory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(targets = "me.cortex.voxy.client.core.RenderResourceReuse", remap = false)
abstract class RenderResourceReuseMixin {
    // Voxy reserves up to 4 GB of graphics memory at once. Only where the driver has NVIDIA's way to ask does it look
    // at the free memory first. On an AMD card with 4 GB nothing was left for the rest of the game.
    @ModifyReturnValue(method = "getGeometryBufferSize", at = @At("RETURN"), require = 1, allow = 1)
    private static long nimmerland$leaveRoom(long size) {
        boolean chosenByPlayer = !System.getProperty("voxy.geometryBufferSizeOverrideMB", "").isEmpty();
        return chosenByPlayer || Capabilities.INSTANCE.canQueryGpuMemory ? size : FarTerrainMemory.limit(size);
    }
}
