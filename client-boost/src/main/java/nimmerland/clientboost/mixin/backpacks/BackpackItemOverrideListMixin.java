package nimmerland.clientboost.mixin.backpacks;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.world.item.ItemStack;
import net.p3pp3rf1y.sophisticatedbackpacks.backpack.wrapper.BackpackRenderInfo;
import nimmerland.clientboost.backpacks.BackpackLooks;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(targets = "net.p3pp3rf1y.sophisticatedbackpacks.client.render.BackpackDynamicModel$BackpackItemOverrideList",
        remap = false)
abstract class BackpackItemOverrideListMixin {
    // The model of a backpack asks for its tanks and its battery, in every frame and for every place it is drawn in.
    @WrapOperation(method = "resolve", at = @At(value = "INVOKE",
            target = "Lnet/p3pp3rf1y/sophisticatedbackpacks/backpack/wrapper/BackpackRenderInfo;"
                    + "fromPhysicalStack(Lnet/minecraft/world/item/ItemStack;)"
                    + "Lnet/p3pp3rf1y/sophisticatedbackpacks/backpack/wrapper/BackpackRenderInfo;"),
            require = 1, allow = 1)
    private BackpackRenderInfo nimmerland$keepLook(ItemStack backpack, Operation<BackpackRenderInfo> read) {
        return BackpackLooks.of(backpack, read);
    }
}
