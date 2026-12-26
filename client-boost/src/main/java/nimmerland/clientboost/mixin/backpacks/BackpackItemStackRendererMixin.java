package nimmerland.clientboost.mixin.backpacks;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.world.item.ItemStack;
import net.p3pp3rf1y.sophisticatedbackpacks.backpack.wrapper.BackpackRenderInfo;
import net.p3pp3rf1y.sophisticatedbackpacks.client.render.BackpackItemStackRenderer;
import nimmerland.clientboost.backpacks.BackpackLooks;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = BackpackItemStackRenderer.class, remap = false)
abstract class BackpackItemStackRendererMixin {
    // Asks for the item on the front of a backpack, in every frame and for every place it is drawn in.
    @WrapOperation(method = "renderByItem", at = @At(value = "INVOKE",
            target = "Lnet/p3pp3rf1y/sophisticatedbackpacks/backpack/wrapper/BackpackRenderInfo;"
                    + "fromPhysicalStack(Lnet/minecraft/world/item/ItemStack;)"
                    + "Lnet/p3pp3rf1y/sophisticatedbackpacks/backpack/wrapper/BackpackRenderInfo;"),
            require = 1, allow = 1)
    private BackpackRenderInfo nimmerland$keepLook(ItemStack backpack, Operation<BackpackRenderInfo> read) {
        return BackpackLooks.of(backpack, read);
    }
}
