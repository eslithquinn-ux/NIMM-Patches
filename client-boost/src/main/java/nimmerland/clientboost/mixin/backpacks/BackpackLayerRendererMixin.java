package nimmerland.clientboost.mixin.backpacks;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.world.item.ItemStack;
import net.p3pp3rf1y.sophisticatedbackpacks.backpack.wrapper.BackpackRenderInfo;
import net.p3pp3rf1y.sophisticatedbackpacks.client.render.BackpackLayerRenderer;
import nimmerland.clientboost.backpacks.BackpackLooks;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = BackpackLayerRenderer.class, remap = false)
abstract class BackpackLayerRendererMixin {
    // A worn backpack is asked in every frame whether it cooks or plays music.
    @WrapOperation(method = "renderBackpack", at = @At(value = "INVOKE",
            target = "Lnet/p3pp3rf1y/sophisticatedbackpacks/backpack/wrapper/BackpackRenderInfo;"
                    + "fromPhysicalStack(Lnet/minecraft/world/item/ItemStack;)"
                    + "Lnet/p3pp3rf1y/sophisticatedbackpacks/backpack/wrapper/BackpackRenderInfo;"),
            require = 1, allow = 1)
    private static BackpackRenderInfo nimmerland$keepLook(ItemStack backpack, Operation<BackpackRenderInfo> read) {
        return BackpackLooks.of(backpack, read);
    }
}
