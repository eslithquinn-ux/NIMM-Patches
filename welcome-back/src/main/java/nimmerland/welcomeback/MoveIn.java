package nimmerland.welcomeback;

import com.google.gson.Gson;
import com.google.gson.JsonParseException;
import java.io.IOException;
import java.io.Reader;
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
import java.util.Properties;
import java.util.Set;
import java.util.concurrent.atomic.AtomicLong;
import java.util.regex.Pattern;

/** Finds older Nimmerland folders and copies a player's own things out of them. Only reads the old folder. No Minecraft classes in here. */
final class MoveIn {
    record Old(Path folder, String name, FileTime played) {}

    /** Copied in this order. The later ones can be big and are left out if the disk is too full. */
    private static final List<String> FOLDERS = List.of("xaero", "schematics", "resourcepacks", "shaderpacks", "screenshots", "saves");
    private static final Set<String> CAN_STAY = Set.of("resourcepacks", "shaderpacks", "screenshots", "saves");
    /** These lines of options.txt come from the new pack. The player's own packs, "file/...", are added on top of them. */
    private static final Set<String> PACK_LINES = Set.of("resourcePacks", "incompatibleResourcePacks");
    private static final Pattern VERSION = Pattern.compile("[\\s_-]*v?\\d.*$");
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
        Set<Path> skip = ours(old, game);
        for (String f : FOLDERS) if (Files.isDirectory(old.resolve(f))) sizes.put(f, size(real(old.resolve(f)), skip));
        long room = Files.getFileStore(game).getUsableSpace() - SPARE;
        for (var e : List.copyOf(sizes.entrySet())) {
            if (e.getValue() > room) {
                if (!CAN_STAY.contains(e.getKey())) throw new IOException("Not enough space on the disk for the folder " + e.getKey());
                left.add(e.getKey());
                sizes.remove(e.getKey());
            } else room -= e.getValue();
        }
        total = sizes.values().stream().mapToLong(Long::longValue).sum();
        for (String f : sizes.keySet()) copyFolder(real(old.resolve(f)), game.resolve(f), skip);
        Path servers = old.resolve("servers.dat");
        if (Files.isRegularFile(servers) && !Files.exists(game.resolve("servers.dat"))) copyFile(servers, game.resolve("servers.dat"));
    }

    /** Things in the old pack folders that must not come along: any version of a pack the new Nimmerland switches on itself, and the launcher's own notes. */
    private static Set<Path> ours(Path old, Path game) {
        List<String> shipped = list(game.resolve("config/paxi/resourcepacks")).stream().map(p -> packName(p.getFileName().toString())).filter(n -> !n.isEmpty()).toList();
        Set<Path> skip = new LinkedHashSet<>();
        for (Path p : list(real(old.resolve("resourcepacks")))) {
            String n = packName(p.getFileName().toString());
            if (shipped.stream().anyMatch(n::startsWith)) skip.add(p);
        }
        for (String f : List.of("resourcepacks", "shaderpacks")) skip.add(real(old.resolve(f)).resolve(".index"));
        return skip;
    }

    /** "Nimm-Resources-v1.16.zip" and "nimm resources v1.2 (1).zip" are both "nimmresources". */
    private static String packName(String file) {
        String n = file.toLowerCase(Locale.ROOT).replaceFirst("\\.(zip|jar)$", "");
        return VERSION.matcher(n).replaceFirst("").replaceAll("[\\s_-]", "");
    }

    /** The shader the player had chosen, or "" if there was none or it isn't here. */
    static String shader(Path old, Path game) {
        Path file = old.resolve("config/iris.properties");
        if (!Files.isRegularFile(file)) return "";
        Properties p = new Properties();
        try (Reader in = Files.newBufferedReader(file, StandardCharsets.ISO_8859_1)) {
            p.load(in);
            String name = p.getProperty("shaderPack", "").trim();
            return !name.isEmpty() && Files.exists(game.resolve("shaderpacks").resolve(name)) ? name : "";
        } catch (IOException | IllegalArgumentException e) {
            return "";
        }
    }

    static void done(Path game, String answer) throws IOException {
        Files.createDirectories(note(game).getParent());
        Files.writeString(note(game), answer + "\n\nNimmerland Welcome Back asks only once. Delete this file to be asked again in a game folder that hasn't been played yet.\n");
    }

    /** The player's old options. The resource packs are those of the new pack, then the player's own in their old order, as far as they are in the folder. */
    static String options(String old, String now, Path packs) {
        StringBuilder out = new StringBuilder();
        old.lines().filter(l -> !PACK_LINES.contains(name(l))).forEach(l -> out.append(l).append('\n'));
        now.lines().filter(l -> PACK_LINES.contains(name(l))).forEach(l -> {
            Set<String> all = new LinkedHashSet<>(names(l));
            old.lines().filter(o -> name(o).equals(name(l))).forEach(o -> names(o).stream().filter(n -> isHere(n, packs)).forEach(all::add));
            out.append(name(l)).append(':').append(new Gson().toJson(all)).append('\n');
        });
        return out.toString();
    }

    private static List<String> names(String line) {
        try {
            String[] all = new Gson().fromJson(line.substring(line.indexOf(':') + 1), String[].class);
            return all == null ? List.of() : java.util.Arrays.stream(all).filter(java.util.Objects::nonNull).toList();
        } catch (JsonParseException e) {
            return List.of();
        }
    }

    private static boolean isHere(String pack, Path packs) {
        try {
            return pack.startsWith("file/") && Files.exists(packs.resolve(pack.substring(5)));
        } catch (java.nio.file.InvalidPathException e) {
            return false;
        }
    }

    static void copyOptions(Path old, Path game) throws IOException {
        Path now = game.resolve("options.txt");
        String merged = options(Files.readString(old.resolve("options.txt"), StandardCharsets.UTF_8), Files.exists(now) ? Files.readString(now, StandardCharsets.UTF_8) : "", game.resolve("resourcepacks"));
        Path part = game.resolve("options.txt.part");
        Files.writeString(part, merged, StandardCharsets.UTF_8);
        Files.move(part, now, StandardCopyOption.REPLACE_EXISTING);
    }

    private static String name(String line) {
        int i = line.indexOf(':');
        return i < 0 ? line : line.substring(0, i);
    }

    private static long size(Path folder, Set<Path> skip) throws IOException {
        long[] sum = {0};
        Files.walkFileTree(folder, new SimpleFileVisitor<>() {
            @Override public FileVisitResult preVisitDirectory(Path p, BasicFileAttributes a) {
                return skip.contains(p) ? FileVisitResult.SKIP_SUBTREE : FileVisitResult.CONTINUE;
            }

            @Override public FileVisitResult visitFile(Path p, BasicFileAttributes a) {
                if (a.isRegularFile() && !skip.contains(p)) sum[0] += a.size();
                return FileVisitResult.CONTINUE;
            }
        });
        return sum[0];
    }

    private void copyFolder(Path from, Path to, Set<Path> skip) throws IOException {
        Files.walkFileTree(from, new SimpleFileVisitor<>() {
            @Override public FileVisitResult preVisitDirectory(Path p, BasicFileAttributes a) throws IOException {
                if (skip.contains(p)) return FileVisitResult.SKIP_SUBTREE;
                Files.createDirectories(to.resolve(from.relativize(p).toString()));
                return FileVisitResult.CONTINUE;
            }

            @Override public FileVisitResult visitFile(Path p, BasicFileAttributes a) throws IOException {
                if (!a.isRegularFile() || skip.contains(p)) return FileVisitResult.CONTINUE;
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

    static List<Path> list(Path folder) {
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
