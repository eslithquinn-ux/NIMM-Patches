package nimmerland.serverboost.autosave;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.Util;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtIo;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Packs and writes the file of a player beside the game. That is most of the work for a player, and it waits for the
 * disk. Only the autosave uses it: whoever leaves, and a server that stops, is saved at once, as always.
 */
public final class PlayerFiles {
    private static final Logger LOG = LoggerFactory.getLogger("Nimmerland Server Boost");
    /** The newest file on its way for each player. It is also the lock for the moment the files are swapped. */
    private static final Map<UUID, Object> NEWEST = new HashMap<>();

    /** A newer state of this player is about to be written. What is still on its way must not replace it. */
    public static void outdated(UUID player) {
        synchronized (NEWEST) {
            NEWEST.remove(player);
        }
    }

    /** Writes the data as {@code PlayerDataStorage.save} does. Nobody may change the tag any more. */
    public static void write(UUID player, CompoundTag tag, Path file, Path old) {
        var turn = new Object();
        synchronized (NEWEST) {
            NEWEST.put(player, turn);
        }
        Util.ioPool().execute(() -> {
            try {
                var fresh = Files.createTempFile(file.getParent(), player + "-", ".dat");
                try {
                    NbtIo.writeCompressed(tag, fresh);
                    synchronized (NEWEST) {
                        if (NEWEST.remove(player, turn)) Util.safeReplaceFile(file, fresh, old);
                    }
                } finally {
                    Files.deleteIfExists(fresh);
                }
            } catch (Throwable e) {
                // As in Minecraft, the old file stays, and the next autosave tries again.
                LOG.warn("Failed to save player data for {}", player, e);
            }
        });
    }

    private PlayerFiles() { }
}
