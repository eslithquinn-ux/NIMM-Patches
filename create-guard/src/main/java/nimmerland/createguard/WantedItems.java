package nimmerland.createguard;

import java.util.function.Predicate;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.IItemHandler;

/** A storage as a filter sees it: slots with something else look empty. Everything else is the storage itself. */
public record WantedItems(IItemHandler storage, Predicate<ItemStack> filter) implements IItemHandler {
    @Override
    public int getSlots() {
        return storage.getSlots();
    }

    @Override
    public ItemStack getStackInSlot(int slot) {
        var stack = storage.getStackInSlot(slot);
        return stack.isEmpty() || filter.test(stack) ? stack : ItemStack.EMPTY;
    }

    @Override
    public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
        return storage.insertItem(slot, stack, simulate);
    }

    @Override
    public ItemStack extractItem(int slot, int amount, boolean simulate) {
        return storage.extractItem(slot, amount, simulate);
    }

    @Override
    public int getSlotLimit(int slot) {
        return storage.getSlotLimit(slot);
    }

    @Override
    public boolean isItemValid(int slot, ItemStack stack) {
        return storage.isItemValid(slot, stack);
    }
}
