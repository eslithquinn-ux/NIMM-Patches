package nimmerland.guard.mixin;

import io.wispforest.accessories.menu.AccessoriesMenuData;
import io.wispforest.accessories.menu.variants.AccessoriesMenuBase;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import nimmerland.guard.AccessoriesGuard;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = AccessoriesMenuData.class, remap = false)
abstract class MenuDataMixin {
    // NeoForge calls this writer after the previous menu closes and the new slots
    // are built, but before sending AdvancedOpenScreenPayload. Open events fire too late.
    @Inject(method = "of", at = @At("HEAD"), require = 1, allow = 1)
    private static void nimmerland$beforeOpen(LivingEntity target, AccessoriesMenuBase menu,
                                              CallbackInfoReturnable<AccessoriesMenuData> callback) {
        if (menu.owner() instanceof ServerPlayer player && (target == null || target == player)
                && (menu.targetEntity() == null || menu.targetEntity() == player)) {
            AccessoriesGuard.beforeOpen(player, menu.slotAmountAdded());
        }
    }
}
