package nimmerland.clientboost.integrations;

import com.arcaryx.cobblemonintegrations.data.EvoItem;
import java.util.Comparator;
import java.util.List;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Item;

/** The items that the condition of an evolution names, one by one or with a tag. */
public final class EvolutionItems {
    /**
     * Each item once, in the order of the full list of items. No other item can meet the condition, because an
     * ItemPredicate asks for the item before it looks at the amount or the components. The list is empty when the
     * condition names no items or cannot tell them yet. Then every item has to be tried.
     */
    public static List<Item> named(EvoItem evoItem) {
        try {
            HolderSet<Item> items = evoItem.getEvolution().getRequiredContext().items().orElse(HolderSet.empty());
            return items.stream().map(Holder::value).distinct()
                    .sorted(Comparator.comparingInt(BuiltInRegistries.ITEM::getId)).toList();
        } catch (RuntimeException e) {
            return List.of();
        }
    }

    private EvolutionItems() { }
}
