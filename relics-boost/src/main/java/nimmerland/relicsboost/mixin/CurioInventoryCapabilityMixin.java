package nimmerland.relicsboost.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(targets = "top.theillusivec4.curios.common.capability.CurioInventoryCapability", remap = false)
abstract class CurioInventoryCapabilityMixin {
    // Curios 9.6.1 remembers for the rest of a tick where an item is worn. Its key holds all data of a new stack.
    // Relics gives every new stack random values, so each question about a relic is a full search. That search
    // compares only the item, so its id is enough as the key, and no stack is needed. As with other items, a relic
    // that was just put on or taken off can now be noticed one tick late, or up to a second during "/tick freeze".
    @WrapOperation(method = {
            "findCurios(Lnet/minecraft/world/item/Item;)Ljava/util/List;",
            "findFirstCurio(Lnet/minecraft/world/item/Item;)Ljava/util/Optional;"
    }, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/item/Item;getDefaultInstance()Lnet/minecraft/world/item/ItemStack;"),
            require = 2, allow = 2)
    private ItemStack nimmerland$makeNoStack(Item item, Operation<ItemStack> original) {
        return ItemStack.EMPTY;
    }

    // Other mods can hand their own keys to Curios. The prefix keeps the two kinds apart.
    @WrapOperation(method = {
            "findCurios(Lnet/minecraft/world/item/Item;)Ljava/util/List;",
            "findFirstCurio(Lnet/minecraft/world/item/Item;)Ljava/util/Optional;"
    }, at = @At(value = "INVOKE", target = "Ltop/theillusivec4/curios/Curios;itemCacheKey("
            + "Lnet/minecraft/world/item/ItemStack;)Ljava/lang/String;"), require = 2, allow = 2)
    private String nimmerland$useItemId(ItemStack unused, Operation<String> original,
            @Local(argsOnly = true) Item item) {
        return "nimmerland_relics_boost:" + BuiltInRegistries.ITEM.getKey(item);
    }
}
