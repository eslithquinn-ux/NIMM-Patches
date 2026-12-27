package nimmerland.clientboost.cobbledex;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicBoolean;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.server.packs.PackResources;
import net.minecraft.server.packs.PackType;
import net.neoforged.fml.ModList;
import net.neoforged.neoforgespi.locating.IModFile;

/**
 * Finds the mods and resource packs that can change how a Pokemon looks. These are the ones with a folder for
 * Cobblemon, and the ones with models, textures, species or spawns of Pokemon in a folder of their own. A mod that
 * only works together with Cobblemon does not count. What cannot be read counts, to be on the safe side.
 */
public final class PokemonFiles {
    private static final List<String> LOOKS = List.of("bedrock", "textures/pokemon");
    private static final List<String> DATA =
            List.of("species", "species_additions", "species_features", "spawn_pool_world");

    /** The ids of these mods. Finding them means looking into every mod file, so it happens in the background. */
    private static final CompletableFuture<Set<String>> MODS =
            CompletableFuture.supplyAsync(PokemonFiles::findMods, Util.backgroundExecutor());
    /** Whether a server's pack counts, by its full id. Only the main thread asks for packs. */
    private static final Map<String, Boolean> SERVER_PACKS = new HashMap<>();

    public static boolean areModsKnown() {
        return MODS.isDone();
    }

    /** @param versions every mod's id and version. The result has only the mods that count. */
    public static Map<String, String> modsAmong(Map<String, String> versions) {
        var counting = new HashMap<>(versions);
        counting.keySet().retainAll(MODS.join());
        return counting;
    }

    /**
     * All packs in use count, also the ones that mods add, except for those of a server. A server's pack counts only
     * with files for Pokemon, and without the number in its id, because it gets a new number every time it is loaded.
     */
    public static List<String> packsAmong(Collection<String> ids) {
        var counting = new ArrayList<String>();
        for (var id : ids) {
            if (!id.startsWith("server/")) {
                counting.add(id);
            } else if (SERVER_PACKS.computeIfAbsent(id, PokemonFiles::isPackForPokemon)) {
                counting.add("server/" + id.substring(id.lastIndexOf('/') + 1));
            }
        }
        return counting;
    }

    private static Set<String> findMods() {
        var found = new HashSet<String>();
        for (var info : ModList.get().getModFiles()) {
            if (!isModForPokemon(info.getFile())) continue;
            for (var mod : info.getMods()) found.add(mod.getModId());
        }
        return found;
    }

    private static boolean isModForPokemon(IModFile file) {
        try {
            return isForPokemon(file.findResource("assets"), LOOKS) || isForPokemon(file.findResource("data"), DATA);
        } catch (IOException | RuntimeException e) {
            return true;
        }
    }

    private static boolean isForPokemon(Path root, List<String> folders) throws IOException {
        if (!Files.isDirectory(root)) return false;
        if (Files.isDirectory(root.resolve("cobblemon"))) return true;
        try (var namespaces = Files.list(root)) {
            return namespaces.anyMatch(
                    namespace -> folders.stream().anyMatch(folder -> Files.isDirectory(namespace.resolve(folder))));
        }
    }

    private static boolean isPackForPokemon(String id) {
        var pack = Minecraft.getInstance().getResourcePackRepository().getPack(id);
        if (pack == null) return false;
        try (var files = pack.open()) {
            var namespaces = files.getNamespaces(PackType.CLIENT_RESOURCES);
            return namespaces.contains("cobblemon") || namespaces.stream().anyMatch(name -> hasLooks(files, name));
        } catch (RuntimeException e) {
            return true;
        }
    }

    private static boolean hasLooks(PackResources files, String namespace) {
        var found = new AtomicBoolean();
        for (var folder : LOOKS) {
            files.listResources(PackType.CLIENT_RESOURCES, namespace, folder, (name, content) -> found.set(true));
        }
        return found.get();
    }

    private PokemonFiles() { }
}
