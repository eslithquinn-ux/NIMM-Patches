package nimmerland.clientboost;

import com.google.gson.JsonParser;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.Set;
import java.util.TreeSet;

/** Every mixin has to belong to exactly one fix and to be in Mixin's list, and every fix has to be complete. */
public final class FixListTest {
    public static void main(String[] args) throws Exception {
        var written = new TreeSet<String>();
        Path folder = Path.of(args[0], "nimmerland", "clientboost", "mixin");
        try (var files = Files.walk(folder)) {
            files.map(file -> folder.relativize(file).toString().replace(file.getFileSystem().getSeparator(), "."))
                    .filter(name -> name.endsWith(".class") && !name.contains("$"))
                    .forEach(name -> written.add(name.substring(0, name.length() - ".class".length())));
        }

        var forMixin = new TreeSet<String>();
        var list = FixListTest.class.getResourceAsStream("/nimmerland_client_boost.mixins.json");
        try (var in = new InputStreamReader(list, StandardCharsets.UTF_8)) {
            for (var name : JsonParser.parseReader(in).getAsJsonObject().getAsJsonArray("client")) {
                check(forMixin.add(name.getAsString()), name + " is twice in the list for Mixin");
            }
        }
        check(written.equals(forMixin), "The list for Mixin and the classes differ: " + difference(written, forMixin));

        var inFixes = new TreeSet<String>();
        var earlier = new HashSet<String>();
        for (var entry : FixList.read().entrySet()) {
            var name = entry.getKey();
            var fix = entry.getValue();
            for (var mixin : fix.mixins()) check(inFixes.add(mixin), mixin + " belongs to two fixes");
            check(fix.needs() == null || earlier.contains(fix.needs()), name + " needs a fix that comes later");
            check(earlier.containsAll(fix.with().values()), name + " needs a fix that comes later");
            for (var mod : fix.tested().values()) {
                for (var hash : mod.values()) check(hash.matches("[0-9a-f]{16}"), name + " has a wrong hash");
            }
            earlier.add(name);
        }
        check(written.equals(inFixes), "The list of fixes and the classes differ: " + difference(written, inFixes));
        System.out.println(earlier.size() + " fixes with " + written.size() + " mixins are complete");
    }

    private static Set<String> difference(Set<String> a, Set<String> b) {
        var result = new TreeSet<>(a);
        result.addAll(b);
        result.removeIf(name -> a.contains(name) && b.contains(name));
        return result;
    }

    private static void check(boolean good, String problem) {
        if (!good) throw new AssertionError(problem);
    }
}
