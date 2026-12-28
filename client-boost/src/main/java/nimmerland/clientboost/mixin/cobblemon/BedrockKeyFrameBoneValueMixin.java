package nimmerland.clientboost.mixin.cobblemon;

import com.bedrockk.molang.runtime.MoLangRuntime;
import com.cobblemon.mod.common.client.render.models.blockbench.bedrock.animation.BedrockAnimationKeyFrame;
import com.cobblemon.mod.common.client.render.models.blockbench.bedrock.animation.BedrockKeyFrameBoneValue;
import java.util.TreeMap;
import net.minecraft.world.phys.Vec3;
import nimmerland.clientboost.cobblemon.KeyFrames;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = BedrockKeyFrameBoneValue.class, remap = false)
abstract class BedrockKeyFrameBoneValueMixin extends TreeMap<Double, BedrockAnimationKeyFrame> {
    @Unique private KeyFrames nimmerland$frames;

    // Cobblemon only adds key frames while it reads the file. The size is compared anyway, it costs nothing.
    @Inject(method = "resolve", at = @At("HEAD"), cancellable = true, require = 1, allow = 1)
    private void nimmerland$fromLists(double time, MoLangRuntime runtime, CallbackInfoReturnable<Vec3> info) {
        var frames = nimmerland$frames;
        if (frames == null || frames.size() != size()) nimmerland$frames = frames = new KeyFrames(this);
        info.setReturnValue(frames.at(time, runtime));
    }
}
