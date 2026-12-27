package nimmerland.clientboost.mixin.integrations;

import com.arcaryx.cobblemonintegrations.data.EvoItem;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import java.util.Iterator;
import java.util.List;
import net.minecraft.world.item.Item;
import nimmerland.clientboost.integrations.EvolutionItems;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(targets = "com.arcaryx.cobblemonintegrations.jei.EvoItemsJeiCategory$EvoItemWrapper", remap = false)
abstract class EvoItemWrapperMixin {
    @Shadow @Final private EvoItem evoItem;

    // JEI asks each evolution for all items that meet its condition. The same as in ClientCacheMixin: only the named
    // ones are tried, and they come in the same order as before.
    @WrapOperation(method = "getValidItems",
            at = @At(value = "INVOKE", target = "Ljava/lang/Iterable;iterator()Ljava/util/Iterator;"),
            require = 1, allow = 1)
    private Iterator<?> nimmerland$tryNamedItems(Iterable<?> allItems, Operation<Iterator<?>> iterator) {
        List<Item> named = EvolutionItems.named(evoItem);
        return named.isEmpty() ? iterator.call(allItems) : named.iterator();
    }
}
