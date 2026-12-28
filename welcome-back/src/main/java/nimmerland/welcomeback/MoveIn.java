package nimmerland.welcomeback;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.DirectoryStream;
import java.nio.file.FileVisitResult;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.StandardCopyOption;
import java.nio.file.attribute.BasicFileAttributes;
import java.nio.file.attribute.FileTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.atomic.AtomicLong;

/** Finds older Nimmerland folders and copies a player's own things out of them. Only reads the old folder. No Minecraft classes in here. */
final class MoveIn {
    record Old(Path folder, String name, FileTime played) {}

    /** Copied in this order. The last two can be big and are left out if the disk is too full. */
    private static final List<String> FOLDERS = List.of("xaero", "schematics", "screenshots", "saves");
    private static final Set<String> CAN_STAY = Set.of("screenshots", "saves");
    /** These lines of options.txt belong to the pack and not to the player. */
    private static final Set<String> PACK_LINES = Set.of("resourcePacks", "incompatibleResourcePacks");
    private static final long SPARE = 2L << 30;

    final AtomicLong copied = new AtomicLong();
    volatile long total;
    final List<String> left = new ArrayList<>();

    static Path note(Path game) {
        return game.resolve("config").resolve("nimmerland_welcome_back.txt");
    }

    /** True in a new game folder: no answer yet and no server or world played, or a copy that was interrupted. */
    static boolean isNew(Path game) {
        try {
            if (Files.exists(note(game))) return Files.readString(note(game)).startsWith("running");
        } catch (IOException e) {
            return false;
        }
        return !hasMap(game.resolve("xaero/world-map")) && !hasMap(game.resolve("xaero/minimap"));
    }

    private static boolean hasMap(Path folder) {
        for (Path p : list(folder)) if (Files.isDirectory(p) && !p.getFileName().toString().equals("backup")) return true;
        return false;
    }

    static List<Old> find(Path game, Map<String, String> env, Path home) {
        Path me = real(game);
        Set<Path> parents = new LinkedHashSet<>();
        if (me.getParent() != null) {
            boolean inner = isInner(me);
            if (inner && me.getParent().getParent() != null) parents.add(me.getParent().getParent());
            else if (!inner) parents.add(me.getParent());
        }
        List<Path> data = new ArrayList<>(List.of(home.resolve("AppData/Roaming"), home.resolve("Library/Application Support"), home.resolve(".local/share"),
                home.resolve(".var/app/org.prismlauncher.PrismLauncher/data"), home.resolve(".var/app/com.modrinth.ModrinthApp/data")));
        if (env.get("APPDATA") != null) data.add(Path.of(env.get("APPDATA")));
        for (Path d : data) for (String s : List.of("PrismLauncher/instances", "ModrinthApp/profiles", "com.modrinth.theseus/profiles")) parents.add(d.resolve(s));
        parents.add(home.resolve("curseforge/minecraft/Instances"));
        parents.add(home.resolve("Documents/curseforge/minecraft/Instances"));

        Map<Path, Old> found = new LinkedHashMap<>();
        for (Path parent : parents) for (Path entry : list(parent)) for (String inner : List.of("", "minecraft", ".minecraft")) {
            Path folder = inner.isEmpty() ? entry : entry.resolve(inner);
            Path options = folder.resolve("options.txt");
            if (!Files.isRegularFile(options) || !isNimmerland(folder)) continue;
            Path key = real(folder);
            if (key.equals(me)) continue;
            try {
                found.putIfAbsent(key, new Old(key, entry.getFileName().toString(), Files.getLastModifiedTime(options)));
            } catch (IOException ignored) {
                // a folder that can't be read is no candidate
            }
        }
        return found.values().stream().sorted(Comparator.comparing(Old::played).reversed()).toList();
    }

    private static boolean isInner(Path p) {
        String n = p.getFileName().toString();
        return n.equals("minecraft") || n.equals(".minecraft");
    }

    private static boolean isNimmerland(Path folder) {
        for (Path p : list(folder.resolve("mods"))) {
            String n = p.getFileName().toString().toLowerCase(Locale.ROOT);
            if (n.endsWith(".jar") && n.contains("nimm")) return true;
        }
        return false;
    }

    /** Copies everything except options.txt. Files that are already there stay. */
    void copy(Path old, Path game) throws IOException {
        Files.createDirectories(note(game).getParent());
        Files.writeString(note(game), "running\n");
        Map<String, Long> sizes = new LinkedHashMap<>();
        for (String f : FOLDERS) if (Files.isDirectory(old.resolve(f))) sizes.put(f, size(real(old.resolve(f))));
        long room = Files.getFileStore(game).getUsableSpace() - SPARE;
        for (var e : List.copyOf(sizes.entrySet())) {
            if (e.getValue() > room) {
                if (!CAN_STAY.contains(e.getKey())) throw new IOException("Not enough space on the disk for the folder " + e.getKey());
                left.add(e.getKey());
                sizes.remove(e.getKey());
            } else room -= e.getValue();
        }
        total = sizes.values().stream().mapToLong(Long::longValue).sum();
        for (String f : sizes.keySet()) copyFolder(real(old.resolve(f)), game.resolve(f));
        Path servers = old.resolve("servers.dat");
        if (Files.isRegularFile(servers) && !Files.exists(game.resolve("servers.dat"))) copyFile(servers, game.resolve("servers.dat"));
    }

    static void done(Path game, String answer) throws IOException {
        Files.createDirectories(note(game).getParent());
        Files.writeString(note(game), answer + "\n\nNimmerland Welcome Back asks only once. Delete this file to be asked again in a game folder that hasn't been played yet.\n");
    }

    /** The player's old options, with the resource pack lines of the new pack. */
    static String options(String old, String now) {
        Map<String, String> pack = new LinkedHashMap<>();
        now.lines().forEach(l -> { if (PACK_LINES.contains(name(l))) pack.put(name(l), l); });
        StringBuilder out = new StringBuilder();
        old.lines().filter(l -> !PACK_LINES.contains(name(l))).forEach(l -> out.append(l).append('\n'));
        pack.values().forEach(l -> out.append(l).append('\n'));
        return out.toString();
    }

    static void copyOptions(Path old, Path game) throws IOException {
        Path now = game.resolve("options.txt");
        String merged = options(Files.readString(old.resolve("options.txt"), StandardCharsets.UTF_8), Files.exists(now) ? Files.readString(now, StandardCharsets.UTF_8) : "");
        Path part = game.resolve("options.txt.part");
        Files.writeString(part, merged, StandardCharsets.UTF_8);
        Files.move(part, now, StandardCopyOption.REPLACE_EXISTING);
    }

    private static String name(String line) {
        int i = line.indexOf(':');
        return i < 0 ? line : line.substring(0, i);
    }

    private static long size(Path folder) throws IOException {
        long[] sum = {0};
        Files.walkFileTree(folder, new SimpleFileVisitor<>() {
            @Override public FileVisitResult visitFile(Path p, BasicFileAttributes a) {
                if (a.isRegularFile()) sum[0] += a.size();
                return FileVisitResult.CONTINUE;
            }
        });
        return sum[0];
    }

    private void copyFolder(Path from, Path to) throws IOException {
        Files.walkFileTree(from, new SimpleFileVisitor<>() {
            @Override public FileVisitResult preVisitDirectory(Path p, BasicFileAttributes a) throws IOException {
                Files.createDirectories(to.resolve(from.relativize(p).toString()));
                return FileVisitResult.CONTINUE;
            }

            @Override public FileVisitResult visitFile(Path p, BasicFileAttributes a) throws IOException {
                if (!a.isRegularFile()) return FileVisitResult.CONTINUE;
                Path target = to.resolve(from.relativize(p).toString());
                if (!Files.exists(target)) copyFile(p, target);
                copied.addAndGet(a.size());
                return FileVisitResult.CONTINUE;
            }
        });
    }

    /** First under another name, so a file is never half there under its real one. */
    private static void copyFile(Path from, Path to) throws IOException {
        Path part = to.resolveSibling(to.getFileName() + ".part");
        Files.copy(from, part, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.COPY_ATTRIBUTES);
        Files.move(part, to);
    }

    private static List<Path> list(Path folder) {
        List<Path> out = new ArrayList<>();
        if (Files.isDirectory(folder)) try (DirectoryStream<Path> s = Files.newDirectoryStream(folder)) {
            s.forEach(out::add);
        } catch (IOException | java.nio.file.DirectoryIteratorException ignored) {
            // no permission: nothing to find there
        }
        return out;
    }

    private static Path real(Path p) {
        try {
            return p.toRealPath();
        } catch (IOException e) {
            return p.toAbsolutePath().normalize();
        }
    }
}
