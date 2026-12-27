package nimmerland.clientboost.mixin.cobblemon;

import com.cobblemon.mod.common.client.render.models.blockbench.bedrock.animation.BedrockAnimationRepository;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import java.util.List;
import net.minecraft.server.packs.resources.ResourceManager;
import nimmerland.clientboost.cobblemon.SharedFormulas;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(value = BedrockAnimationRepository.class, remap = false)
abstract class BedrockAnimationRepositoryFormulasMixin {
    // Afterwards the animations themselves hold everything they need.
    @WrapMethod(method = "loadAnimations", require = 1, allow = 1)
    private void nimmerland$shareFormulas(ResourceManager resources, List<String> folders, Operation<Void> load) {
        SharedFormulas.start();
        try {
            load.call(resources, folders);
        } finally {
            SharedFormulas.stop();
        }
    }
}
