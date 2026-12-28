package nimmerland.serverboost;

import com.mojang.authlib.GameProfile;
import dev.ryanhcode.sable.api.SubLevelAssemblyHelper;
import dev.ryanhcode.sable.api.sublevel.SubLevelContainer;
import dev.ryanhcode.sable.companion.math.BoundingBox3i;
import dev.ryanhcode.sable.sublevel.storage.region.SubLevelStorageFile;
import io.netty.channel.embedded.EmbeddedChannel;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.TreeMap;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.chunk.storage.RegionFile;
import net.minecraft.world.level.chunk.storage.RegionStorageInfo;
import net.minecraft.world.level.entity.EntityPersistentStorage;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.storage.LevelResource;
import net.neoforged.neoforge.common.IOUtilities;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.network.registration.NetworkRegistry;
import nimmerland.serverboost.autosave.PlayerFiles;
import nimmerland.serverboost.mixin.autosave.PlayerListAccessor;

@GameTestHolder("minecraft")
@PrefixGameTestTemplate(false)
public class ServerBoostGameTest {
    private static final String EMPTY = "bastion/mobs/empty";

    /** The files after an autosave in steps have to be the same as after Minecraft's own way. */
    @GameTest(template = EMPTY, timeoutTicks = 600, batch = "spread")
    public static void savesTheSame(GameTestHelper helper) {
        var level = helper.getLevel();
        var server = level.getServer();
        var player = player(helper);
        player.getInventory().add(new ItemStack(Items.DIAMOND, 7));
        player.getPersistentData().putInt("server_boost", 42);
        for (var advancement : some(server, 30)) award(player, advancement);
        var middle = helper.absolutePos(BlockPos.ZERO);
        var chunks = new ArrayList<ChunkPos>();
        for (int i = 0; i < 40; i++) {
            var stand = EntityType.ARMOR_STAND.create(level);
            stand.setNoGravity(true);
            stand.setPos(middle.getX() + i % 8 * 4, middle.getY() + 3, middle.getZ() + i / 8 * 4);
            level.addFreshEntity(stand);
            if (!chunks.contains(stand.chunkPosition())) chunks.add(stand.chunkPosition());
        }
        var data = level.getDataStorage().computeIfAbsent(new SavedData.Factory<>(TestData::new, TestData::read), "server_boost");
        data.value = 5;
        data.setDirty();

        helper.startSequence()
                .thenIdle(5)
                .thenExecute(() -> startAutosave(server))
                .thenExecuteAfter(2, () -> helper.assertTrue(isAutosaving(server) || !Files.notExists(dataFile(level)), "No autosave has started"))
                .thenWaitUntil(() -> helper.assertFalse(isAutosaving(server), "The autosave is still at work"))
                .thenIdle(5)
                .thenExecute(() -> {
                    helper.assertFalse(data.isDirty(), "The data of a mod was not saved");
                    var steps = files(level, player, chunks);
                    server.saveEverything(true, true, true);
                    var atOnce = files(level, player, chunks);
                    helper.assertTrue(steps.size() == 4 + chunks.size(), "Files are missing: " + steps.keySet());
                    for (var file : atOnce.keySet()) {
                        helper.assertTrue(atOnce.get(file).equals(steps.get(file)),
                                file + " differs.\nIn steps: " + steps.get(file) + "\nAt once:  " + atOnce.get(file));
                    }
                    var saved = files(level, player, chunks).get("player");
                    helper.assertTrue(((CompoundTag) saved).getCompound("NeoForgeData").getInt("server_boost") == 42, "The player file is not from this test");
                    server.getPlayerList().remove(player);
                })
                .thenSucceed();
    }

    /** /save-all while an autosave is at work: it saves everything, and nothing goes on afterwards. */
    @GameTest(template = EMPTY, timeoutTicks = 200, batch = "saveall")
    public static void saveAllEndsTheAutosave(GameTestHelper helper) {
        var server = helper.getLevel().getServer();
        var data = helper.getLevel().getDataStorage().computeIfAbsent(new SavedData.Factory<>(TestData::new, TestData::read), "server_boost");
        helper.startSequence()
                .thenExecute(() -> {
                    data.value++;
                    data.setDirty();
                    startAutosave(server);
                })
                .thenExecuteAfter(1, () -> {
                    data.value++;
                    data.setDirty();
                    server.saveEverything(true, false, true);
                    helper.assertFalse(isAutosaving(server), "The autosave goes on after /save-all");
                    helper.assertFalse(data.isDirty(), "/save-all left something out");
                    IOUtilities.waitUntilIOWorkerComplete();
                    helper.assertTrue(((CompoundTag) read(dataFile(helper.getLevel()))).getCompound("data").getInt("value") == data.value, "The file is old");
                })
                .thenSucceed();
    }

    /** Someone leaves while the file of the autosave is still being packed. The newer state has to win. */
    @GameTest(template = EMPTY, timeoutTicks = 400, batch = "files")
    public static void newerPlayerFileWins(GameTestHelper helper) throws Exception {
        var server = helper.getLevel().getServer();
        var player = player(helper);
        var folder = server.getWorldPath(LevelResource.PLAYER_DATA_DIR);
        var file = folder.resolve(player.getStringUUID() + ".dat");
        // This takes about a second to pack.
        var noise = new byte[40_000_000];
        new Random(1).nextBytes(noise);
        var old = new CompoundTag();
        old.putByteArray("noise", noise);
        PlayerFiles.write(player.getUUID(), old, file, folder.resolve(player.getStringUUID() + ".dat_old"));
        player.getPersistentData().putInt("server_boost", 7);
        ((PlayerListAccessor) server.getPlayerList()).nimmerland$save(player);
        helper.assertTrue(((CompoundTag) read(file)).getCompound("NeoForgeData").getInt("server_boost") == 7, "Leaving did not save at once");
        helper.assertTrue(temporary(folder, player.getUUID()) == 1, "The old file was packed too fast for this test");
        await(folder, player.getUUID());
        helper.assertTrue(temporary(folder, player.getUUID()) == 0, "The old file is still on its way");
        helper.assertTrue(((CompoundTag) read(file)).getCompound("NeoForgeData").getInt("server_boost") == 7, "The old file has replaced the newer one");
        // And without a newer state the file does arrive.
        var next = new CompoundTag();
        next.putInt("test", 9);
        PlayerFiles.write(player.getUUID(), next, file, folder.resolve(player.getStringUUID() + ".dat_old"));
        for (int i = 0; i < 100 && ((CompoundTag) read(file)).getInt("test") != 9; i++) sleep();
        helper.assertTrue(((CompoundTag) read(file)).getInt("test") == 9, "The new file has not arrived");
        server.getPlayerList().remove(player);
        helper.succeed();
    }

    /** The advancements are written when they have changed, however that happened, and only then. */
    @GameTest(template = EMPTY, timeoutTicks = 1200, batch = "advancements")
    public static void writesChangedAdvancements(GameTestHelper helper) {
        var server = helper.getLevel().getServer();
        var player = player(helper);
        var advancements = some(server, 3);
        award(player, advancements.get(0));
        var file = server.getWorldPath(LevelResource.PLAYER_ADVANCEMENTS_DIR).resolve(player.getStringUUID() + ".json");
        // A new player gets a few for the place they are at within the first seconds.
        var sequence = helper.startSequence().thenIdle(100);
        autosave(helper, sequence, server);
        sequence.thenExecute(() -> {
            helper.assertTrue(text(file).contains(advancements.get(0).id().toString()), "The first advancement is not in the file");
            delete(file);
        });
        autosave(helper, sequence, server);
        sequence.thenExecute(() -> {
            helper.assertTrue(Files.notExists(file), "The file was written again although nothing had changed");
            award(player, advancements.get(1));
        });
        autosave(helper, sequence, server);
        sequence.thenExecute(() -> {
            helper.assertTrue(text(file).contains(advancements.get(1).id().toString()), "The second advancement is not in the file");
            // Some mods change the progress itself, past everything that Minecraft offers for it.
            var progress = player.getAdvancements().getOrStartProgress(advancements.get(2));
            progress.getRemainingCriteria().forEach(progress::grantProgress);
        });
        autosave(helper, sequence, server);
        sequence.thenExecute(() -> {
            helper.assertTrue(text(file).contains(advancements.get(2).id().toString()), "The third advancement is not in the file");
            delete(file);
            ((PlayerListAccessor) server.getPlayerList()).nimmerland$save(player);
            helper.assertTrue(Files.exists(file), "Leaving has to write the file in any case");
            server.getPlayerList().remove(player);
        }).thenSucceed();
    }

    /** Sable's file: the same bytes are written once, and everything else as before. */
    @GameTest(template = EMPTY, batch = "sable")
    public static void writesChangedBuilds(GameTestHelper helper) throws Exception {
        var folder = Files.createTempDirectory("server_boost");
        var path = folder.resolve("test.slvls");
        try (var file = new SubLevelStorageFile(path, folder)) {
            file.write(0, tag("a"));
            file.write(1, tag("b"));
            var before = Files.readAllBytes(path);
            file.write(0, tag("a"));
            file.write(1, tag("b"));
            file.flush();
            helper.assertTrue(java.util.Arrays.equals(before, Files.readAllBytes(path)), "The same builds were written again");
            helper.assertTrue(name(file, 0).equals("a") && name(file, 1).equals("b"), "A build is wrong");
            file.write(0, tag("c"));
            helper.assertTrue(name(file, 0).equals("c"), "A changed build was not written");
            file.write(0, tag("a"));
            helper.assertTrue(name(file, 0).equals("a"), "A build that went back to its old state was not written");
            file.write(1, (CompoundTag) null);
            helper.assertTrue(file.read(1) == null, "A removed build is still there");
            file.write(1, tag("b"));
            helper.assertTrue(name(file, 1).equals("b"), "A build that came back was not written");
        }
        try (var file = new SubLevelStorageFile(path, folder)) {
            helper.assertTrue(name(file, 0).equals("a") && name(file, 1).equals("b"), "A build is wrong after opening the file again");
        }
        helper.succeed();
    }

    /** The physics of an empty world sleep, and a new build still falls and lands. */
    @GameTest(template = EMPTY, timeoutTicks = 600, batch = "physics")
    public static void wakesUpForABuild(GameTestHelper helper) {
        var level = helper.getLevel();
        var container = SubLevelContainer.getContainer(level);
        var floor = helper.absolutePos(new BlockPos(8, 2, 8));
        for (var pos : BlockPos.betweenClosed(floor.offset(-6, 0, -6), floor.offset(6, 0, 6))) level.setBlockAndUpdate(pos, Blocks.STONE.defaultBlockState());
        var from = floor.offset(0, 9, 0);
        double[] height = new double[1];
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(steps(container.physicsSystem().getPipeline()) == 100, "The physics do not sleep"))
                .thenExecute(() -> {
                    var blocks = List.of(from, from.above(), from.east(), from.south());
                    blocks.forEach(pos -> level.setBlockAndUpdate(pos, Blocks.OAK_PLANKS.defaultBlockState()));
                    var build = SubLevelAssemblyHelper.assembleBlocks(level, from, blocks,
                            new BoundingBox3i(from.getX(), from.getY(), from.getZ(), from.getX() + 1, from.getY() + 1, from.getZ() + 1));
                    height[0] = build.logicalPose().position().y();
                })
                .thenIdle(5)
                .thenExecute(() -> helper.assertTrue(steps(container.physicsSystem().getPipeline()) == 0, "The physics still sleep"))
                .thenIdle(100)
                .thenExecute(() -> {
                    var build = container.getAllSubLevels().getFirst();
                    double fell = height[0] - build.logicalPose().position().y();
                    helper.assertTrue(fell > 7 && fell < 9.5, "The build fell " + fell + " blocks instead of about 8");
                })
                .thenSucceed();
    }

    // ---------- helpers ----------

    private static final class TestData extends SavedData {
        int value;

        static TestData read(CompoundTag tag, HolderLookup.Provider registries) {
            var data = new TestData();
            data.value = tag.getInt("value");
            return data;
        }

        @Override
        public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
            tag.putInt("value", value);
            return tag;
        }
    }

    /** Joins like a player whose game has the same mods. */
    private static ServerPlayer player(GameTestHelper helper) {
        var level = helper.getLevel();
        var cookie = CommonListenerCookie.createInitial(new GameProfile(UUID.randomUUID(), "test-player"), false);
        var player = new ServerPlayer(level.getServer(), level, cookie.gameProfile(), cookie.clientInformation());
        var connection = new Connection(PacketFlow.SERVERBOUND);
        new EmbeddedChannel(connection);
        NetworkRegistry.configureMockConnection(connection);
        level.getServer().getPlayerList().placeNewPlayer(connection, player, cookie);
        return player;
    }

    private static List<AdvancementHolder> some(MinecraftServer server, int count) {
        return server.getAdvancements().getAllAdvancements().stream()
                .filter(advancement -> !advancement.value().criteria().isEmpty())
                .sorted((a, b) -> a.id().compareTo(b.id())).limit(count).toList();
    }

    private static void award(ServerPlayer player, AdvancementHolder advancement) {
        for (var criterion : advancement.value().criteria().keySet()) player.getAdvancements().award(advancement, criterion);
    }

    private static void autosave(GameTestHelper helper, net.minecraft.gametest.framework.GameTestSequence sequence, MinecraftServer server) {
        sequence.thenExecute(() -> startAutosave(server)).thenIdle(2)
                .thenWaitUntil(() -> helper.assertFalse(isAutosaving(server), "The autosave is still at work")).thenIdle(5);
    }

    private static void startAutosave(MinecraftServer server) {
        set(MinecraftServer.class, server, "ticksUntilAutosave", 1);
    }

    private static boolean isAutosaving(MinecraftServer server) {
        return get(MinecraftServer.class, server, "nimmerland$autosave") != null;
    }

    private static int steps(Object pipeline) {
        return (int) get(pipeline.getClass(), pipeline, "nimmerland$emptySteps");
    }

    private static TreeMap<String, Object> files(ServerLevel level, ServerPlayer player, List<ChunkPos> chunks) {
        var server = level.getServer();
        await(server.getWorldPath(LevelResource.PLAYER_DATA_DIR), player.getUUID());
        IOUtilities.waitUntilIOWorkerComplete();
        var manager = get(ServerLevel.class, level, "entityManager");
        ((EntityPersistentStorage<?>) get(manager.getClass(), manager, "permanentStorage")).flush(true);
        var files = new TreeMap<String, Object>();
        var playerFile = (CompoundTag) read(server.getWorldPath(LevelResource.PLAYER_DATA_DIR).resolve(player.getStringUUID() + ".dat"));
        // This counts ticks.
        playerFile.getCompound("warden_spawn_tracker").remove("ticks_since_last_warning");
        files.put("player", playerFile);
        files.put("advancements", text(server.getWorldPath(LevelResource.PLAYER_ADVANCEMENTS_DIR).resolve(player.getStringUUID() + ".json")));
        files.put("data", read(dataFile(level)));
        var world = ((CompoundTag) read(server.getWorldPath(LevelResource.LEVEL_DATA_FILE))).getCompound("Data");
        // These change with every tick.
        for (var time : List.of("Time", "DayTime", "LastPlayed", "clearWeatherTime", "rainTime", "thunderTime", "WanderingTraderSpawnDelay")) world.remove(time);
        files.put("level.dat", world);
        var folder = net.minecraft.world.level.dimension.DimensionType.getStorageFolder(level.dimension(), server.getWorldPath(LevelResource.ROOT)).resolve("entities");
        for (var chunk : chunks) {
            var region = folder.resolve("r." + chunk.getRegionX() + "." + chunk.getRegionZ() + ".mca");
            try (var file = new RegionFile(new RegionStorageInfo("test", Level.OVERWORLD, "entities"), region, folder, false);
                    var in = file.getChunkDataInputStream(chunk)) {
                var tag = in == null ? new CompoundTag() : NbtIo.read(in);
                files.put("entities " + chunk, tag);
            } catch (IOException e) {
                throw new RuntimeException(e);
            }
        }
        return files;
    }

    private static void await(Path folder, UUID player) {
        for (int i = 0; i < 500 && temporary(folder, player) > 0; i++) sleep();
    }

    private static void sleep() {
        try {
            TimeUnit.MILLISECONDS.sleep(20);
        } catch (InterruptedException e) {
            throw new RuntimeException(e);
        }
    }

    private static long temporary(Path folder, UUID player) {
        try (var files = Files.list(folder)) {
            return files.filter(file -> file.getFileName().toString().startsWith(player + "-")).count();
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    private static Path dataFile(ServerLevel level) {
        return net.minecraft.world.level.dimension.DimensionType.getStorageFolder(level.dimension(), level.getServer().getWorldPath(LevelResource.ROOT))
                .resolve("data/server_boost.dat");
    }

    private static CompoundTag tag(String name) {
        var tag = new CompoundTag();
        tag.putString("name", name);
        return tag;
    }

    private static String name(SubLevelStorageFile file, int index) throws IOException {
        return file.read(index).getString("name");
    }

    private static Object read(Path file) {
        try {
            return NbtIo.readCompressed(file, NbtAccounter.unlimitedHeap());
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    private static String text(Path file) {
        try {
            return Files.readString(file);
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    private static void delete(Path file) {
        try {
            Files.delete(file);
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    private static Object get(Class<?> type, Object object, String name) {
        try {
            var field = type.getDeclaredField(name);
            field.setAccessible(true);
            return field.get(object);
        } catch (ReflectiveOperationException e) {
            throw new RuntimeException(e);
        }
    }

    private static void set(Class<?> type, Object object, String name, int value) {
        try {
            var field = type.getDeclaredField(name);
            field.setAccessible(true);
            field.setInt(object, value);
        } catch (ReflectiveOperationException e) {
            throw new RuntimeException(e);
        }
    }
}
