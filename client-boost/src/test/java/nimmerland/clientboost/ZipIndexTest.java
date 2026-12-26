package nimmerland.clientboost;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Enumeration;
import java.util.List;
import java.util.TreeSet;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import java.util.zip.ZipOutputStream;
import nimmerland.clientboost.minecraft.ZipIndex;

/** The index has to find the same files in the same order as a search through all entries of the zip. */
public final class ZipIndexTest {
    /** Not sorted, because the order in the zip has to be kept. A slash at the end makes an entry a folder. */
    private static final List<String> ENTRIES = List.of(
            "pack.mcmeta",
            "assets/",
            "assets/example/",
            "assets/example/textures/",
            "assets/example/textures/blocks/stone.png",
            "assets/example/textures/block/stone.png",
            "assets/example/textures/block/ore/deep/iron.png",
            "assets/example/textures/block.png",
            "assets/example/textures/block/clay.png",
            "assets/example/empty/",
            "assets/example/lang/with a space/en us.json",
            "assets/example/lang/日本語/石.json",
            "assets/example/lang/Größe/Вода.json",
            "assets/example2/textures/block/stone.png",
            "overlay_1/assets/example/textures/block/stone.png",
            "overlay_1/assets/example/textures/block/clay.png",
            "overlay_10/assets/example/textures/block/stone.png",
            "data/example/recipe/stone.json",
            "assets/example/textures/block/ore/gold.png");

    private static final List<String> NOT_THERE = List.of(
            "assets/example/textures/bloc/",
            "assets/example/textures/block//",
            "overlay_1/assets/example/empty/",
            "Assets/",
            "/");

    public static void main(String[] args) throws IOException {
        Path folder = Files.createTempDirectory("zip-index-test");
        Path file = folder.resolve("pack.zip");
        try {
            int compared = compare(file, ENTRIES);
            // The same path again, but with another content: the closed zip must not answer for the new one.
            compared += compare(file, ENTRIES.subList(4, 9));
            compared += compare(file, List.of());
            System.out.println("The index gave the same files as a full search for " + compared + " folders");
        } finally {
            Files.deleteIfExists(file);
            Files.delete(folder);
        }
    }

    private static int compare(Path file, List<String> entries) throws IOException {
        write(file, entries);
        var folders = new TreeSet<>(NOT_THERE);
        for (var name : ENTRIES) {
            for (int end = name.indexOf('/'); end >= 0; end = name.indexOf('/', end + 1)) {
                folders.add(name.substring(0, end + 1));
            }
        }
        try (var zip = new ZipFile(file.toFile())) {
            for (var folder : folders) {
                var expected = new ArrayList<String>();
                for (var all = zip.entries(); all.hasMoreElements(); ) {
                    var entry = all.nextElement();
                    if (!entry.isDirectory() && entry.getName().startsWith(folder)) expected.add(content(zip, entry));
                }
                var found = contents(zip, ZipIndex.filesIn(zip, folder));
                if (!found.equals(expected)) {
                    throw new AssertionError(folder + " has " + expected + ", but the index gave " + found);
                }
            }
        }
        return folders.size();
    }

    /** Every file holds its own name, so that a mixed-up entry shows. */
    private static void write(Path file, List<String> entries) throws IOException {
        try (var zip = new ZipOutputStream(Files.newOutputStream(file))) {
            for (var name : entries) {
                zip.putNextEntry(new ZipEntry(name));
                if (!name.endsWith("/")) zip.write(name.getBytes(StandardCharsets.UTF_8));
                zip.closeEntry();
            }
        }
    }

    private static List<String> contents(ZipFile zip, Enumeration<ZipEntry> entries) throws IOException {
        var contents = new ArrayList<String>();
        while (entries.hasMoreElements()) contents.add(content(zip, entries.nextElement()));
        return contents;
    }

    private static String content(ZipFile zip, ZipEntry entry) throws IOException {
        try (var in = zip.getInputStream(entry)) {
            return entry.getName() + "=" + new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }
}
