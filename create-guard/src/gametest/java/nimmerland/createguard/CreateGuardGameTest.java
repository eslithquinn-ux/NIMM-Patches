package nimmerland.createguard;

import com.simibubi.create.content.schematics.SchematicPrinter;
import com.simibubi.create.foundation.data.CreateRegistrate;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executors;
import java.util.concurrent.Phaser;
import java.util.stream.IntStream;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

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
}
