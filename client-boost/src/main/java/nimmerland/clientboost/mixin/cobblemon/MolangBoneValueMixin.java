package nimmerland.clientboost.mixin.cobblemon;

import com.bedrockk.molang.Expression;
import com.bedrockk.molang.ast.NumberExpression;
import com.bedrockk.molang.ast.UnaryMinusExpression;
import com.bedrockk.molang.runtime.MoLangRuntime;
import com.cobblemon.mod.common.client.render.models.blockbench.bedrock.animation.MolangBoneValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import java.util.Map;
import net.minecraft.world.phys.Vec3;
import nimmerland.clientboost.cobblemon.PlainNumbers;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = MolangBoneValue.class, remap = false)
abstract class MolangBoneValueMixin implements PlainNumbers {
    @Shadow @Final private Expression x;
    @Shadow @Final private Expression y;
    @Shadow @Final private Expression z;
    @Shadow @Final private int yMul;

    /** Looked up when the movement is first used, because most animations never play. */
    @Unique private Vec3 nimmerland$numbers;
    @Unique private boolean nimmerland$isFormula;

    @Override
    public Vec3 nimmerland$numbers() {
        var numbers = nimmerland$numbers;
        if (numbers != null || nimmerland$isFormula) return numbers;
        if (isNumber(x) && isNumber(y) && isNumber(z)) {
            // A number needs neither a scope nor an environment to be evaluated.
            numbers = new Vec3(x.evaluate(null, null).asDouble(), y.evaluate(null, null).asDouble() * yMul,
                    z.evaluate(null, null).asDouble());
            nimmerland$numbers = numbers;
        } else {
            nimmerland$isFormula = true;
        }
        return numbers;
    }

    // Cobblemon starts its formula engine three times for each movement of each bone in every frame, also for "0".
    @Inject(method = "resolve", at = @At("HEAD"), cancellable = true, require = 1, allow = 1)
    private void nimmerland$knownNumbers(double time, MoLangRuntime runtime, CallbackInfoReturnable<Vec3> info) {
        var numbers = nimmerland$numbers();
        if (numbers != null) info.setReturnValue(numbers);
    }

    // Often only one of the three is a formula, such as a swing around one axis.
    @WrapOperation(method = "resolve", at = @At(value = "INVOKE",
            target = "Lcom/cobblemon/mod/common/util/MoLangExtensionsKt;resolveDouble$default(Lcom/bedrockk/molang/runtime/MoLangRuntime;Lcom/bedrockk/molang/Expression;Ljava/util/Map;ILjava/lang/Object;)D"),
            require = 3, allow = 3)
    private double nimmerland$onlyFormulas(MoLangRuntime runtime, Expression formula, Map<String, ?> context, int defaults,
            Object marker, Operation<Double> original) {
        return isNumber(formula) ? formula.evaluate(null, null).asDouble() : original.call(runtime, formula, context, defaults, marker);
    }

    @Unique
    private static boolean isNumber(Expression formula) {
        return formula instanceof NumberExpression
                || formula instanceof UnaryMinusExpression minus && minus.getExpression() instanceof NumberExpression;
    }
}
