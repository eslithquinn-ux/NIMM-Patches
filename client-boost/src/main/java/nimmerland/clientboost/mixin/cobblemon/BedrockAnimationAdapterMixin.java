package nimmerland.clientboost.mixin.cobblemon;

import com.bedrockk.molang.Expression;
import com.bedrockk.molang.parser.MoLangParser;
import com.cobblemon.mod.common.client.render.models.blockbench.bedrock.animation.BedrockAnimationAdapter;
import com.cobblemon.mod.common.client.render.models.blockbench.bedrock.animation.MolangBoneValue;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalRef;
import nimmerland.clientboost.cobblemon.SharedFormulas;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

// This method makes one movement of three texts, for x, y and z. Cobblemon still does all of it. Only a formula or a
// movement that is there already takes the place of the new one. A wrong formula fails exactly as before.
@Mixin(value = BedrockAnimationAdapter.class, remap = false)
abstract class BedrockAnimationAdapterMixin {
    @WrapOperation(method = "deserializeMolangBoneValue", at = @At(value = "INVOKE",
            target = "Lcom/bedrockk/molang/MoLang;createParser(Ljava/lang/String;)"
                    + "Lcom/bedrockk/molang/parser/MoLangParser;"),
            require = 3, allow = 3)
    private MoLangParser nimmerland$rememberText(String text, Operation<MoLangParser> create,
            @Share("text") LocalRef<String> lastText) {
        lastText.set(text);
        return create.call(text);
    }

    @WrapOperation(method = "deserializeMolangBoneValue", at = @At(value = "INVOKE",
            target = "Lcom/bedrockk/molang/parser/MoLangParser;parseExpression()Lcom/bedrockk/molang/Expression;"),
            require = 3, allow = 3)
    private Expression nimmerland$sameFormula(MoLangParser parser, Operation<Expression> parse,
            @Share("text") LocalRef<String> lastText) {
        return SharedFormulas.formula(lastText.get(), () -> parse.call(parser));
    }

    @ModifyReturnValue(method = "deserializeMolangBoneValue", at = @At("RETURN"), require = 1, allow = 1)
    private MolangBoneValue nimmerland$sameMovement(MolangBoneValue parsed) {
        return SharedFormulas.movement(parsed);
    }
}
