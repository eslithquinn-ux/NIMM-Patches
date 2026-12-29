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
        put("prism/instances/Old/minecraft/options.txt", "fov:0.5\nresourcePacks:[\"vanilla\",\"old_mod\",\"file/§6Top.zip\",\"file/gone.zip\",\"file/Nimm-Resources-v1.10-test.zip\",\"file/It\\u0027s mine\"]\nincompatibleResourcePacks:[\"file/§6Top.zip\",\"file/gone.zip\"]\nkey_a:x\n");
        put("prism/instances/Old/minecraft/mods/nimmermore-0.3.jar", "");
        put("prism/instances/Older/.minecraft/options.txt", "");
        put("prism/instances/Older/.minecraft/mods/Nimmerland-Snowstorm-Guard-1.0.0.jar", "");
        Files.setLastModifiedTime(root.resolve("prism/instances/Older/.minecraft/options.txt"), FileTime.fromMillis(1));
        put("prism/instances/Other pack/minecraft/options.txt", "");
        put("prism/instances/Other pack/minecraft/mods/create.jar", "");
        put("prism/instances/Never/minecraft/mods/nimmermore-0.4.jar", "");
        put("prism/instances/New/minecraft/options.txt", "fov:0.0\nresourcePacks:[\"vanilla\",\"tips\"]\nincompatibleResourcePacks:[]\n");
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
        String o = "prism/instances/Old/minecraft/", w = "prism/instances/New/minecraft/";
        put(o + "resourcepacks/§6Top.zip", "top");
        put(o + "resourcepacks/It's mine/pack.mcmeta", "folder pack");
        put(o + "resourcepacks/Not switched on.zip", "off");
        put(o + "resourcepacks/Nimm-Resources-v1.10-test.zip", "ours, old");
        put(o + "resourcepacks/nimm resources v1.16 (1).zip", "ours, old");
        put(o + "resourcepacks/Nimm-Resources/pack.mcmeta", "ours, unpacked");
        put(o + "resourcepacks/.index/x.pw.toml", "launcher");
        put(o + "shaderpacks/Mine.zip", "shader");
        put(o + "shaderpacks/Mine.zip.txt", "SHADOWS=2");
        put(o + "shaderpacks/photon_v1.4.zip", "old photon");
        put(o + "shaderpacks/photon_v1.4.zip.txt", "CLOUDS=1");
        put(o + "config/iris.properties", "enableShaders=true\nshaderPack=Mine.zip\n");
        put(w + "config/paxi/resourcepacks/Nimm-Resources-v1.16.zip", "ours");
        put(w + "shaderpacks/photon_v1.4.zip", "new photon");
        Map<String, String> before = state(old);
        is(MoveIn.isNew(now), true, "new folder is new");
        is(MoveIn.isNew(old), false, "played folder is not new");
        MoveIn m = new MoveIn();
        m.copy(old, now);
        is(MoveIn.isNew(now), true, "an interrupted copy asks again");
        MoveIn.copyOptions(old, now);
        MoveIn.done(now, "yes");
        is(MoveIn.isNew(now), false, "asks only once");
        is(Files.readString(now.resolve("options.txt")), "fov:0.5\nkey_a:x\nresourcePacks:[\"vanilla\",\"tips\",\"file/§6Top.zip\",\"file/It\\u0027s mine\"]\nincompatibleResourcePacks:[\"file/§6Top.zip\"]\n", "options: the player's, resource packs of the new pack and then the player's own that are there");
        is(MoveIn.list(now.resolve("resourcepacks")).stream().map(p -> p.getFileName().toString()).sorted().toList(), List.of("It's mine", "Not switched on.zip", "§6Top.zip"), "resource packs: all but old copies of ours and the launcher's notes");
        is(Files.readString(now.resolve("shaderpacks/Mine.zip.txt")), "SHADOWS=2", "shaders with their settings");
        is(Files.readString(now.resolve("shaderpacks/photon_v1.4.zip")), "new photon", "a shader of the new pack is not replaced");
        is(Files.readString(now.resolve("shaderpacks/photon_v1.4.zip.txt")), "CLOUDS=1", "but gets the player's settings");
        is(MoveIn.shader(old, now), "Mine.zip", "the old shader is known");
        is(MoveIn.shader(root.resolve("prism/instances/Older/.minecraft"), now), "", "no shader chosen");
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
