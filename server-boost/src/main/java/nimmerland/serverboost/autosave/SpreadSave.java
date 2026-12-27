package nimmerland.serverboost.autosave;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.entity.PersistentEntitySectionManager;
import net.minecraft.world.level.entity.Visibility;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.storage.DimensionDataStorage;
import nimmerland.serverboost.mixin.autosave.DimensionDataStorageAccessor;
import nimmerland.serverboost.mixin.autosave.PersistentEntitySectionManagerAccessor;
import nimmerland.serverboost.mixin.autosave.PlayerListAccessor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * One autosave, in small steps over many ticks. Minecraft does all of it in a single tick, and the game stands still
 * for that long. The order is Minecraft's: players, then world after world, then the file level.dat.
 *
 * <p>Everything here runs on the server thread, once per tick, after the worlds have had their turn.
 */
public final class SpreadSave {
    /** No new step starts in a tick after this time. */
    private static final long NANOS_PER_TICK = 5_000_000;
    private static final Logger LOG = LoggerFactory.getLogger("Nimmerland Server Boost");

    /** The player whose files are written right now by an autosave, or null. */
    private static Player playerNow;
    /** The autosave that saves a world right now, or null. */
    private static SpreadSave worldNow;
    private static boolean onlyTheRest;

    private abstract static class Step {
        final String name;

        Step(String name) {
            this.name = name;
        }

        /** Does a piece of the work. Returns whether there is nothing left to do here. */
        abstract boolean finish();
    }

    private final MinecraftServer server;
    private final ArrayDeque<Step> steps = new ArrayDeque<>();
    /** What a world leaves for the next ticks while it is saved. */
    private final List<Step> later = new ArrayList<>();
    private ServerLevel level;

    private int ticks;
    private long total;
    private long longest;
    private String longestName = "";

    public SpreadSave(MinecraftServer server) {
        this.server = server;
        for (var player : server.getPlayerList().getPlayers()) add("a player", () -> save(player.getUUID()));
        for (var world : server.getAllLevels()) add(world.dimension().location().toString(), () -> save(world));
        add("level.dat", this::saveTheRest);
    }

    /** Goes on with the work of this autosave. Returns whether everything is saved now. */
    public boolean goOn() {
        long start = System.nanoTime();
        long now = start;
        ticks++;
        do {
            var step = steps.poll();
            if (step == null) break;
            if (!step.finish()) steps.addFirst(step);
            long end = System.nanoTime();
            if (end - now > longest) {
                longest = end - now;
                longestName = step.name;
            }
            now = end;
        } while (now - start < NANOS_PER_TICK);
        total += now - start;
        if (!steps.isEmpty()) return false;
        LOG.debug("Autosave: {} ms in {} ticks, the longest step took {} ms ({})",
                total / 1_000_000, ticks, longest / 1_000_000, longestName);
        return true;
    }

    /** Whether an autosave is writing the files of this player at the moment. */
    public static boolean isSaving(Player player) {
        return player != null && player == playerNow;
    }

    /** Whether only the end of {@link MinecraftServer#saveAllChunks} is wanted, because all worlds are saved. */
    public static boolean onlyTheRest() {
        return onlyTheRest;
    }

    /** Takes over the data files of a world, such as maps, raids and those of mods, if an autosave is saving it. */
    public static boolean takes(ServerLevel level, DimensionDataStorage data) {
        if (worldNow == null || worldNow.level != level) return false;
        worldNow.later(level, data);
        return true;
    }

    /** Takes over the mobs, items and other entities of a world, if an autosave is saving it. */
    public static boolean takes(ServerLevel level, PersistentEntitySectionManager<Entity> entities) {
        if (worldNow == null || worldNow.level != level) return false;
        worldNow.later(level, entities);
        return true;
    }

    private void save(UUID id) {
        // Someone who has left was saved at that moment.
        var player = server.getPlayerList().getPlayer(id);
        if (player == null) return;
        playerNow = player;
        try {
            ((PlayerListAccessor) server.getPlayerList()).nimmerland$save(player);
        } finally {
            playerNow = null;
        }
    }

    private void save(ServerLevel world) {
        // Mods can close a world while the game runs. It was saved at that moment.
        if (server.getLevel(world.dimension()) != world) return;
        worldNow = this;
        level = world;
        try {
            world.save(null, false, world.noSave);
        } finally {
            worldNow = null;
            level = null;
        }
        for (int i = later.size() - 1; i >= 0; i--) steps.addFirst(later.get(i));
        later.clear();
    }

    private void saveTheRest() {
        onlyTheRest = true;
        try {
            server.saveAllChunks(true, false, false);
        } finally {
            onlyTheRest = false;
        }
    }

    private void later(ServerLevel world, DimensionDataStorage storage) {
        var access = (DimensionDataStorageAccessor) storage;
        for (Map.Entry<String, SavedData> entry : access.nimmerland$cache().entrySet()) {
            var name = entry.getKey();
            if (entry.getValue() == null || !entry.getValue().isDirty()) continue;
            later.add(step(name + " in " + world.dimension().location(), () -> {
                var data = access.nimmerland$cache().get(name);
                if (data != null) data.save(access.nimmerland$file(name), access.nimmerland$registries());
            }));
        }
    }

    @SuppressWarnings("unchecked")
    private void later(ServerLevel world, PersistentEntitySectionManager<Entity> manager) {
        var access = (PersistentEntitySectionManagerAccessor<Entity>) manager;
        long[] chunks = access.nimmerland$chunksToSave().toLongArray();
        later.add(new Step("entities in " + world.dimension().location()) {
            private int next;

            @Override
            boolean finish() {
                if (next == chunks.length) return true;
                long chunk = chunks[next++];
                // The same as PersistentEntitySectionManager.autoSave does for each chunk.
                if (access.nimmerland$visibility().get(chunk) == Visibility.HIDDEN) access.nimmerland$unload(chunk);
                else access.nimmerland$store(chunk, entity -> { });
                return next == chunks.length;
            }
        });
    }

    private void add(String name, Runnable work) {
        steps.add(step(name, work));
    }

    private static Step step(String name, Runnable work) {
        return new Step(name) {
            @Override
            boolean finish() {
                work.run();
                return true;
            }
        };
    }
}
