package nimmerland.clientboost.mixin.accessories;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;

// Accessories catches the error of an accessory that cannot be drawn, but not the positions it had already moved to.
// Everything after it was then drawn far off: in the Accessories screen all slots, items and buttons were gone.
@Mixin(targets = "io.wispforest.accessories.client.AccessoriesRenderLayer", remap = false)
abstract class AccessoriesRenderLayerMixin {
    @WrapOperation(method = "render", at = @At(value = "INVOKE", target = "Lio/wispforest/accessories/api/client/AccessoryRenderer;render(Lnet/minecraft/world/item/ItemStack;Lio/wispforest/accessories/api/slot/SlotReference;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/model/EntityModel;Lnet/minecraft/client/renderer/MultiBufferSource;IFFFFFF)V"), require = 1, allow = 1)
    private void nimmerland$backToStart(@Coerce Object renderer, ItemStack stack, @Coerce Object slot, PoseStack poses,
                                        EntityModel<?> model, MultiBufferSource buffers, int light, float limbSwing,
                                        float limbSwingAmount, float partialTick, float age, float yaw, float pitch,
                                        Operation<Void> original) {
        var start = poses.last();
        try {
            original.call(renderer, stack, slot, poses, model, buffers, light, limbSwing, limbSwingAmount, partialTick,
                    age, yaw, pitch);
        } catch (Throwable error) {
            while (poses.last() != start && !poses.clear()) poses.popPose();
            throw error;
        }
    }
}
