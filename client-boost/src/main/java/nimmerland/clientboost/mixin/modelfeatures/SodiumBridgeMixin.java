package nimmerland.clientboost.mixin.modelfeatures;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

@Mixin(targets = "traben.entity_model_features.models.parts.EMFSodiumVertexWriter$Bridge", remap = false)
abstract class SodiumBridgeMixin {
    // Entity Model Features hands its models to Sodium in one go, but it looks for "sodium$tryOf" with "sodium$push" or
    // for "tryOf" with "push". Sodium 0.8.15 has "tryOf" with "sodium$push". So nothing was found, and every corner of
    // every animal, monster and player took the slow way through Minecraft.
    @ModifyConstant(method = "<clinit>", constant = @Constant(stringValue = "push"), require = 1, allow = 1)
    private static String nimmerland$nameInSodium(String name) {
        return "sodium$push";
    }
}
