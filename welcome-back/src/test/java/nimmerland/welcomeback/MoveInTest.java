package nimmerland.welcomeback;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.FileTime;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/** Plain Java, starts with "gradle check". */
public final class MoveInTest {
    static Path root;

    static void put(String file, String text) throws Exception {
        Path p = root.resolve(file);
        Files.createDirectories(p.getParent());
        Files.writeString(p, text);
    }

    static void is(Object a, Object b, String what) {
        if (!a.equals(b)) throw new AssertionError(what + ": expected " + b + " but was " + a);
        System.out.println("ok  " + what);
    }

    static Map<String, String> state(Path folder) throws Exception {
        Map<String, String> m = new TreeMap<>();
        try (var s = Files.walk(folder)) {
            for (Path p : (Iterable<Path>) s.filter(Files::isRegularFile)::iterator) m.put(folder.relativize(p).toString(), Files.readString(p) + Files.getLastModifiedTime(p));
        }
        return m;
    }

    static List<String> names(String game, Path home) {
        return MoveIn.find(root.resolve(game), Map.of(), home).stream().map(MoveIn.Old::name).toList();
    }

    public static void main(String[] args) throws Exception {
        root = Files.createTempDirectory("welcome");
        Path home = root.resolve("home");
        // Prism, with both names of the inner folder, a foreign pack and an instance that was never started
        put("prism/instances/Old/minecraft/options.txt", "fov:0.5\nresourcePacks:[\"file/old.zip\"]\nkey_a:x\n");
        put("prism/instances/Old/minecraft/mods/nimmermore-0.3.jar", "");
        put("prism/instances/Older/.minecraft/options.txt", "");
        put("prism/instances/Older/.minecraft/mods/Nimmerland-Snowstorm-Guard-1.0.0.jar", "");
        Files.setLastModifiedTime(root.resolve("prism/instances/Older/.minecraft/options.txt"), FileTime.fromMillis(1));
        put("prism/instances/Other pack/minecraft/options.txt", "");
        put("prism/instances/Other pack/minecraft/mods/create.jar", "");
        put("prism/instances/Never/minecraft/mods/nimmermore-0.4.jar", "");
        put("prism/instances/New/minecraft/options.txt", "fov:0.0\nresourcePacks:[\"vanilla\"]\n");
        put("prism/instances/New/minecraft/mods/nimmermore-0.5.jar", "");
        is(names("prism/instances/New/minecraft", home), List.of("Old", "Older"), "Prism: newest first, no foreign pack, not itself");
        put("home/.local/share/ModrinthApp/profiles/Nimmerland/options.txt", "");
        put("home/.local/share/ModrinthApp/profiles/Nimmerland/mods/nimm-core.jar", "");
        put("home/.local/share/ModrinthApp/profiles/Nimmerland (1)/options.txt", "");
        put("home/.local/share/ModrinthApp/profiles/Nimmerland (1)/mods/nimm-core.jar", "");
        is(names("home/.local/share/ModrinthApp/profiles/Nimmerland (1)", home), List.of("Nimmerland"), "Modrinth App");
        is(names("prism/instances/New/minecraft", home).size(), 4, "another launcher's folders are found too");
        is(MoveIn.find(root.resolve("nowhere/x"), Map.of(), root.resolve("none")), List.of(), "nothing there");

        Path old = root.resolve("prism/instances/Old/minecraft"), now = root.resolve("prism/instances/New/minecraft");
        put("prism/instances/Old/minecraft/xaero/world-map/Multiplayer_a/null/0_0.zip", "map");
        put("prism/instances/Old/minecraft/xaero/minimap/Multiplayer_a/waypoints.txt", "home");
        put("prism/instances/Old/minecraft/servers.dat", "servers");
        put("prism/instances/Old/minecraft/saves/World/level.dat", "level");
        put("prism/instances/Old/minecraft/config/secret.txt", "old config");
        put("prism/instances/New/minecraft/xaero/minimap/backup/x.txt", "");
        Map<String, String> before = state(old);
        is(MoveIn.isNew(now), true, "new folder is new");
        is(MoveIn.isNew(old), false, "played folder is not new");
        MoveIn m = new MoveIn();
        m.copy(old, now);
        is(MoveIn.isNew(now), true, "an interrupted copy asks again");
        MoveIn.copyOptions(old, now);
        MoveIn.done(now, "yes");
        is(MoveIn.isNew(now), false, "asks only once");
        is(Files.readString(now.resolve("options.txt")), "fov:0.5\nkey_a:x\nresourcePacks:[\"vanilla\"]\n", "options: the player's, resource packs of the new pack");
        is(Files.readString(now.resolve("xaero/world-map/Multiplayer_a/null/0_0.zip")), "map", "map");
        is(Files.readString(now.resolve("xaero/minimap/Multiplayer_a/waypoints.txt")), "home", "waypoints");
        is(Files.readString(now.resolve("servers.dat")), "servers", "server list");
        is(Files.readString(now.resolve("saves/World/level.dat")), "level", "worlds");
        is(Files.exists(now.resolve("config/secret.txt")), false, "old config stays where it is");
        is(Files.exists(now.resolve("mods/nimmermore-0.3.jar")), false, "old mods stay where they are");
        is(m.copied.get(), m.total, "progress ends at 100 percent");
        is(state(old), before, "the old folder is unchanged");
        put("prism/instances/New/minecraft/servers.dat", "mine");
        new MoveIn().copy(old, now);
        is(Files.readString(now.resolve("servers.dat")), "mine", "a second copy overwrites nothing");
        try (var s = Files.walk(now)) { is(s.filter(p -> p.toString().endsWith(".part")).count(), 0L, "no half files"); }
    }
}
