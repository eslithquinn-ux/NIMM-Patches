package nimmerland.createguard;

import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.logistics.funnel.FunnelBlock;
import com.simibubi.create.content.schematics.SchematicPrinter;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import com.simibubi.create.foundation.blockEntity.behaviour.filtering.FilteringBehaviour;
import com.simibubi.create.foundation.blockEntity.behaviour.inventory.InvManipulationBehaviour;
import com.simibubi.create.foundation.data.CreateRegistrate;
import com.simibubi.create.foundation.item.ItemHelper;
import com.simibubi.create.foundation.item.ItemHelper.ExtractionCountMode;
import java.util.List;
import java.util.Random;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executors;
import java.util.concurrent.Phaser;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Predicate;
import java.util.stream.IntStream;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.Container;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.items.ItemStackHandler;

@GameTestHolder("minecraft")
@PrefixGameTestTemplate(false)
public class CreateGuardGameTest {
    private static final int THREADS = 8;
    private static final int ENTRIES = 2000;

    /** Several threads register at once, as they can while the game builds the mods. Nothing may get lost. */
    @GameTest(template = "bastion/mobs/empty", timeoutTicks = 200)
    public static void keepsEveryRegistration(GameTestHelper helper) {
        for (int round = 0; round < 5; round++) {
            var registrate = CreateRegistrate.create("create_guard_test_" + round);
            var start = new Phaser(THREADS);
            try (var pool = Executors.newFixedThreadPool(THREADS)) {
                var work = IntStream.range(0, THREADS).mapToObj(thread -> CompletableFuture.runAsync(() -> {
                    start.arriveAndAwaitAdvance();
                    for (int i = 0; i < ENTRIES; i++) {
                        var name = "item_" + thread + "_" + i;
                        registrate.addRegisterCallback(name, Registries.ITEM, item -> { });
                        registrate.simple(name, Registries.ITEM, () -> new Item(new Item.Properties()));
                    }
                }, pool)).toList();
                work.forEach(CompletableFuture::join);
            }
            int kept = registrate.getAll(Registries.ITEM).size();
            helper.assertTrue(kept == THREADS * ENTRIES,
                    "Only " + kept + " of " + THREADS * ENTRIES + " registrations were kept");
        }
        helper.succeed();
    }

    /** A printing Schematicannon sends its whole list again and again. The client must hold it once. */
    @GameTest(template = "bastion/mobs/empty", timeoutTicks = 200)
    public static void replacesWaitingBlocks(GameTestHelper helper) {
        var waiting = new ListTag();
        for (int i = 0; i < 1000; i++) {
            var entry = new CompoundTag();
            entry.put("Pos", NbtUtils.writeBlockPos(new BlockPos(i, 64, -i)));
            waiting.add(entry);
        }
        var update = new CompoundTag();
        new SchematicPrinter().write(update);
        var withoutList = update.copy();
        withoutList.remove("DeferredBlocks");
        update.put("DeferredBlocks", waiting);

        var printer = new SchematicPrinter();
        for (var tag : List.of(update, update, update, update, update, withoutList)) {
            printer.fromTag(tag, true);
            var saved = new CompoundTag();
            printer.write(saved);
            var held = saved.getList("DeferredBlocks", Tag.TAG_COMPOUND);
            helper.assertTrue(held.equals(waiting), "The printer holds " + held.size() + " waiting blocks, not 1000");
        }
        helper.succeed();
    }

    /** A funnel with a filter takes exactly what it took before, but no longer touches the other items. */
    @GameTest(template = "bastion/mobs/empty", timeoutTicks = 200)
    public static void asksTheFilterFirst(GameTestHelper helper) {
        var barrel = new BlockPos(2, 1, 1);
        helper.setBlock(barrel, Blocks.BARREL);
        helper.setBlock(barrel.west(), AllBlocks.BRASS_FUNNEL.getDefaultState()
                .setValue(FunnelBlock.FACING, Direction.WEST).setValue(FunnelBlock.EXTRACTING, true));
        helper.runAfterDelay(5, () -> {
            var at = helper.absolutePos(barrel.west());
            var funnel = BlockEntityBehaviour.get(helper.getLevel(), at, InvManipulationBehaviour.TYPE);
            var filter = BlockEntityBehaviour.get(helper.getLevel(), at, FilteringBehaviour.TYPE);
            Container storage = helper.getBlockEntity(barrel);
            var random = new Random(5);

            for (int round = 0; round < 2000; round++) {
                var before = new ItemStackHandler(storage.getContainerSize());
                for (int slot = 0; slot < storage.getContainerSize(); slot++) {
                    var stack = item(random);
                    storage.setItem(slot, stack);
                    before.setStackInSlot(slot, stack.copy());
                }
                filter.setFilter(random.nextInt(8) == 0 ? ItemStack.EMPTY : item(random).copyWithCount(1));
                // Other checks may also look at the number of items, for example whether they fit on a belt.
                Predicate<ItemStack> other = random.nextBoolean() ? stack -> true : stack -> stack.getCount() % 3 != 0;
                var mode = random.nextBoolean() ? ExtractionCountMode.UPTO : ExtractionCountMode.EXACTLY;
                int amount = 1 + random.nextInt(64);
                boolean pretend = random.nextInt(4) == 0;

                var expected = ItemHelper.extract(before, other.and(filter::test), mode, amount, pretend);
                var taken = (pretend ? funnel.simulate() : funnel).extract(mode, amount, other);
                helper.assertTrue(ItemStack.matches(expected, taken),
                        "Round " + round + ": the funnel took " + taken + " instead of " + expected);
                for (int slot = 0; slot < storage.getContainerSize(); slot++) {
                    helper.assertTrue(ItemStack.matches(before.getStackInSlot(slot), storage.getItem(slot)),
                            "Round " + round + ": slot " + slot + " differs");
                }
            }

            for (int slot = 0; slot < storage.getContainerSize(); slot++) storage.setItem(slot, new ItemStack(Items.DIRT, 64));
            storage.setItem(20, new ItemStack(Items.DIAMOND, 3));
            filter.setFilter(new ItemStack(Items.DIAMOND));
            var asked = new AtomicInteger();
            var taken = funnel.simulate().extract(ExtractionCountMode.UPTO, 64, stack -> asked.incrementAndGet() > 0);
            helper.assertTrue(taken.is(Items.DIAMOND) && taken.getCount() == 3, "The funnel took " + taken);
            helper.assertTrue(asked.get() == 1, "The funnel looked at " + asked.get() + " stacks, not at 1");
            storage.clearContent();
            helper.succeed();
        });
    }

    private static ItemStack item(Random random) {
        var stack = new ItemStack(List.of(Items.AIR, Items.DIRT, Items.DIAMOND, Items.ENDER_PEARL, Items.IRON_SWORD)
                .get(random.nextInt(5)));
        if (stack.isEmpty()) return ItemStack.EMPTY;
        stack.setCount(1 + random.nextInt(stack.getMaxStackSize()));
        if (random.nextInt(4) == 0) stack.set(DataComponents.CUSTOM_NAME, Component.literal("Special"));
        return stack;
    }
}
