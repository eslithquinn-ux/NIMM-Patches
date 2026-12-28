package nimmerland.clientboost;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.Set;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.fml.loading.LoadingModList;
import net.neoforged.neoforgespi.locating.IModFile;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Decides which fixes run. A fix runs when it is switched on and every class it relies on is the one it was
 * tested with. An update of a mod then switches its fixes off instead of stopping the game.
 */
final class FixList {
    static final String RESOURCE = "/nimmerland_client_boost.fixes.json";
    static final Logger LOG = LoggerFactory.getLogger("Nimmerland Client Boost");

    /**
     * @param mixins names below the package of the mixins
     * @param needs  a fix from further up in the list that has to run too, or null
     * @param with   mod, then a fix from further up that has to run too if this mod is installed
     * @param tested mod, then class name, then the first 16 digits of the SHA-256 of the tested class file
     */
    record Fix(List<String> mixins, String needs, Map<String, String> with, Map<String, Map<String, String>> tested) {
        Fix {
            mixins = mixins == null ? List.of() : mixins;
            with = with == null ? Map.of() : with;
            tested = tested == null ? Map.of() : tested;
        }
    }

    static Map<String, Fix> read() throws IOException {
        try (var in = new InputStreamReader(FixList.class.getResourceAsStream(RESOURCE), StandardCharsets.UTF_8)) {
            return new Gson().fromJson(in, new TypeToken<LinkedHashMap<String, Fix>>() { }.getType());
        }
    }

    static Map<String, Fix> running() {
        Map<String, Fix> fixes;
        Properties settings;
        try {
            fixes = read();
            settings = settings(fixes.keySet());
        } catch (IOException | RuntimeException e) {
            LOG.error("No fix runs, because the settings or the list of fixes cannot be read", e);
            return Map.of();
        }
        var running = new LinkedHashMap<String, Fix>();
        fixes.forEach((name, fix) -> {
            String reason = null;
            if (!switchedOn(name, settings)) reason = "switched off";
            else if (fix.needs() != null && !running.containsKey(fix.needs())) reason = "it needs " + fix.needs();
            else reason = missing(fix.with(), running.keySet());
            if (reason == null) reason = difference(fix.tested());
            if (reason == null) running.put(name, fix);
            else LOG.info("{} is off: {}", name, reason);
        });
        LOG.info("Running: {}", String.join(", ", running.keySet()));
        return running;
    }

    /** The file starts with every fix as a comment, so nobody has to look up the names. */
    private static Properties settings(Set<String> names) throws IOException {
        Path file = FMLPaths.CONFIGDIR.get().resolve("nimmerland_client_boost.properties");
        if (Files.notExists(file)) {
            var lines = new ArrayList<String>();
            lines.add("# To switch a fix off, remove the # in front of its line and restart the game.");
            for (var name : names) lines.add("#" + name + "=false");
            try {
                Files.write(file, lines);
            } catch (IOException e) {
                LOG.warn("Could not write {}. Every fix counts as switched on", file, e);
                return new Properties();
            }
        }
        var text = Files.readString(file);
        var settings = new Properties();
        // Some editors put a byte order mark in front of the first line.
        settings.load(new StringReader(text.startsWith("\uFEFF") ? text.substring(1) : text));
        return settings;
    }

    /** For tests, -Dnimmerland.clientboost.NAME=false works too, and the name "all" stands for every fix not named. */
    private static boolean switchedOn(String name, Properties settings) {
        var all = System.getProperty("nimmerland.clientboost.all", settings.getProperty("all", "true"));
        var own = System.getProperty("nimmerland.clientboost." + name, settings.getProperty(name, all));
        return !own.trim().equalsIgnoreCase("false");
    }

    /** The first fix that is missing next to one of the installed mods, or null. */
    private static String missing(Map<String, String> with, Set<String> running) {
        for (var mod : with.entrySet()) {
            if (LoadingModList.get().getModFileById(mod.getKey()) != null && !running.contains(mod.getValue())) {
                return "with " + mod.getKey() + " it needs " + mod.getValue();
            }
        }
        return null;
    }

    /** What is not as tested, or null. After an update of a mod, the new values for the list are in the log. */
    private static String difference(Map<String, Map<String, String>> tested) {
        var changed = new ArrayList<String>();
        for (var mod : tested.entrySet()) {
            var info = LoadingModList.get().getModFileById(mod.getKey());
            if (info == null) return mod.getKey() + " is not installed";
            mod.getValue().forEach((type, hash) -> {
                var now = hash(info.getFile(), type);
                if (!now.equals(hash)) changed.add(type + " in " + mod.getKey() + " is now " + now);
            });
        }
        return changed.isEmpty() ? null : "not the tested version. " + String.join(", ", changed);
    }

    private static String hash(IModFile file, String type) {
        try {
            var code = read(file, type);
            if (code == null) return "missing";
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(code)).substring(0, 16);
        } catch (Exception e) {
            return "not readable (" + e + ")";
        }
    }

    /**
     * Roxy's classes are there before the mods, in a layer above them, and its file in the list of mods has none.
     * Class.forName would find them too, but it could load a class of a mod before the mixins for it are ready.
     */
    private static byte[] read(IModFile file, String type) throws IOException {
        var path = type.replace('.', '/') + ".class";
        var inMod = file.findResource(path);
        if (Files.exists(inMod)) return Files.readAllBytes(inMod);
        var packageName = type.substring(0, type.lastIndexOf('.'));
        for (var layer : FixList.class.getModule().getLayer().parents()) {
            for (var module : layer.modules()) {
                if (!module.getPackages().contains(packageName)) continue;
                try (var in = module.getResourceAsStream(path)) {
                    return in == null ? null : in.readAllBytes();
                }
            }
        }
        return null;
    }

    private FixList() { }
}
