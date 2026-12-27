// SPDX-License-Identifier: GPL-3.0-only
// Based on MoreCulling 1.0.11 by FX - PR0CESS and 1Foxy2 (https://github.com/FxMorin/MoreCulling).
// Changed in December 2026 for Nimmerland: shapes are worked out later, when a block is first drawn.
package nimmerland.cullingboost.mixin;

import ca.fxco.moreculling.api.model.BakedOpacity;
import com.bawnorton.mixinsquared.TargetHandler;
import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import net.minecraft.client.Minecraft;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = Minecraft.class, priority = 2000)
abstract class MinecraftMixin {
    // MoreCulling 1.0.11 listens to reloads twice: first it calls moreculling$initShapeCache for every block state,
    // then it reads the textures of all blocks that are not solid. The second part is left out, BlockStateBaseMixin
    // does it later. The call is in a method that MoreCulling's own mixin adds. Only MixinSquared, which MoreCulling
    // brings along, can aim at such a method.
    @TargetHandler(
        mixin = "ca.fxco.moreculling.mixin.Minecraft_managersMixin",
        name = "lambda$moreculling$onBlockRenderManagerInitialized$2")
    @WrapWithCondition(
        method = "@MixinSquared:Handler",
        at = @At(
            value = "INVOKE",
            target = "Lca/fxco/moreculling/api/model/BakedOpacity;moreculling$resetTranslucencyCache"
                + "(Lnet/minecraft/world/level/block/state/BlockState;)V"),
        require = 1,
        allow = 1)
    private static boolean nimmerland$readTexturesLater(BakedOpacity model, BlockState state) {
        return false;
    }
}
