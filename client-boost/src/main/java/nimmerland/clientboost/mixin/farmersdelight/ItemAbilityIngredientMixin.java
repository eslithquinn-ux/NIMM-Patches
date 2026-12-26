package nimmerland.clientboost.mixin.farmersdelight;

import java.util.stream.Stream;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.common.ItemAbility;
import nimmerland.clientboost.farmersdelight.ToolItems;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(targets = "vectorwing.farmersdelight.common.crafting.ingredient.ItemAbilityIngredient", remap = false)
abstract class ItemAbilityIngredientMixin {
    @Shadow @Final protected ItemAbility itemAbility;

    // For every recipe with a tool, Farmer's Delight 1.3.4 asks all items in the game whether they can be used as
    // that tool. The answer is the same for all recipes with this tool until the tags change, so one search is
    // enough. Every ingredient still gets stacks of its own: Minecraft keeps them and hands them on to whoever asks.
    @Inject(method = "getItems", at = @At("HEAD"), cancellable = true, require = 1, allow = 1)
    private void nimmerland$askOncePerTool(CallbackInfoReturnable<Stream<ItemStack>> callback) {
        callback.setReturnValue(ToolItems.with(itemAbility).stream());
    }
}
