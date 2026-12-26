package nimmerland.clientboost.farmersdelight;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.common.ItemAbility;

/** Remembers which items can do the work of a tool. In singleplayer both the client and the server ask. */
public final class ToolItems {
    private static final Map<ItemAbility, List<Item>> ITEMS = new ConcurrentHashMap<>();

    /** One new stack of every item with this ability. Nobody else holds these stacks, so they may be changed. */
    public static List<ItemStack> with(ItemAbility ability) {
        return ITEMS.computeIfAbsent(ability, ToolItems::find).stream().map(ItemStack::new).toList();
    }

    private static List<Item> find(ItemAbility ability) {
        return BuiltInRegistries.ITEM.stream().filter(item -> new ItemStack(item).canPerformAction(ability)).toList();
    }

    /**
     * An item may decide by its tags what it can do, so the answers go when the tags change. A search that is still
     * running with the old tags is waited for, and its answer goes too. A few items also look at a setting of their
     * mod, such as the umbrella of Artifacts as a shield. A change there counts from the next change of the tags on,
     * which every reload and every join brings.
     */
    public static void clear() {
        ITEMS.clear();
    }

    private ToolItems() { }
}
