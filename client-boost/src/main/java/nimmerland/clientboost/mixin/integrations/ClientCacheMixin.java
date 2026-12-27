package nimmerland.clientboost.mixin.integrations;

import com.arcaryx.cobblemonintegrations.client.ClientCache;
import com.arcaryx.cobblemonintegrations.data.EvoItem;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import java.util.Iterator;
import java.util.List;
import net.minecraft.world.item.Item;
import nimmerland.clientboost.integrations.EvolutionItems;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = ClientCache.class, remap = false)
abstract class ClientCacheMixin {
    // When JEI asks for its recipes, Cobblemon Integrations 1.1.8 goes through all evolutions and looks for an item
    // in the whole game that meets the condition. It now goes through the items that the condition names. The mod's
    // own test still decides about each of them, so tags, amounts and components count as before.
    @WrapOperation(method = "filterEvoItemsCache$lambda$0",
            at = @At(value = "INVOKE", target = "Ljava/lang/Iterable;iterator()Ljava/util/Iterator;"),
            require = 1, allow = 1)
    private static Iterator<?> nimmerland$tryNamedItems(Iterable<?> allItems, Operation<Iterator<?>> iterator,
            EvoItem evoItem) {
        List<Item> named = EvolutionItems.named(evoItem);
        return named.isEmpty() ? iterator.call(allItems) : named.iterator();
    }
}
