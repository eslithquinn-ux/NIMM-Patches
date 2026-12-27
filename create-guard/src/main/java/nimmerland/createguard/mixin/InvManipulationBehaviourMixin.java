package nimmerland.createguard.mixin;

import java.util.function.Predicate;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.IItemHandler;
import nimmerland.createguard.WantedItems;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(targets = "com.simibubi.create.foundation.blockEntity.behaviour.inventory.InvManipulationBehaviour", remap = false)
abstract class InvManipulationBehaviourMixin {
    @Unique private static final Predicate<ItemStack> nimmerland$anything = stack -> true;

    @Shadow protected abstract Predicate<ItemStack> getFilterTest(Predicate<ItemStack> other);

    // Create pretends to take the items out of every slot and asks the filter afterwards. For big storages that is
    // slow, and a funnel does it for all slots as long as nothing fits. Now the filter is asked first.
    @ModifyArg(
            method = "extract(Lcom/simibubi/create/foundation/item/ItemHelper$ExtractionCountMode;ILjava/util/function/Predicate;)Lnet/minecraft/world/item/ItemStack;",
            at = @At(value = "INVOKE", target = "Lcom/simibubi/create/foundation/item/ItemHelper;extract(Lnet/neoforged/neoforge/items/IItemHandler;Ljava/util/function/Predicate;Lcom/simibubi/create/foundation/item/ItemHelper$ExtractionCountMode;IZ)Lnet/minecraft/world/item/ItemStack;"),
            index = 0, require = 1, allow = 1)
    private IItemHandler nimmerland$askFilterFirst(IItemHandler storage) {
        var filter = getFilterTest(nimmerland$anything);
        return filter == nimmerland$anything ? storage : new WantedItems(storage, filter);
    }
}
