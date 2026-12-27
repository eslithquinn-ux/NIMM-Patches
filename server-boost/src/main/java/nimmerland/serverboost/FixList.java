package nimmerland.serverboost;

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
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Decides which fixes run. A fix runs when it is switched on and every class it relies on is the one it was
 * tested with. An update of a mod then switches its fixes off instead of stopping the server.
 */
final class FixList {
    private static final String RESOURCE = "/nimmerland_server_boost.fixes.json";
    private static final Logger LOG = LoggerFactory.getLogger("Nimmerland Server Boost");

    /**
     * @param mixins names below the package of the mixins
     * @param mod    the mod it is for, or null for Minecraft itself
     * @param tested class name, then the first 16 digits of the SHA-256 of the tested class file
     */
    record Fix(List<String> mixins, String mod, Map<String, String> tested) { }

    static Map<String, Fix> running() {
        Map<String, Fix> fixes;
        Properties settings;
        try (var in = new InputStreamReader(FixList.class.getResourceAsStream(RESOURCE), StandardCharsets.UTF_8)) {
            fixes = new Gson().fromJson(in, new TypeToken<LinkedHashMap<String, Fix>>() { }.getType());
            settings = settings(fixes.keySet());
        } catch (IOException | RuntimeException e) {
            LOG.error("No fix runs, because the settings or the list of fixes cannot be read", e);
            return Map.of();
        }
        var running = new LinkedHashMap<String, Fix>();
        fixes.forEach((name, fix) -> {
            var reason = switchedOn(name, settings) ? difference(fix) : "switched off";
            if (reason == null) running.put(name, fix);
            else LOG.info("{} is off: {}", name, reason);
        });
        LOG.info("Running: {}", String.join(", ", running.keySet()));
        return running;
    }

    /** The file starts with every fix as a comment, so nobody has to look up the names. */
    private static Properties settings(Set<String> names) throws IOException {
        Path file = FMLPaths.CONFIGDIR.get().resolve("nimmerland_server_boost.properties");
        if (Files.notExists(file)) {
            var lines = new ArrayList<String>();
            lines.add("# To switch a fix off, remove the # in front of its line and restart the server.");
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

    /** For tests, -Dnimmerland.serverboost.NAME=false works too, and the name "all" stands for every fix not named. */
    private static boolean switchedOn(String name, Properties settings) {
        var all = System.getProperty("nimmerland.serverboost.all", settings.getProperty("all", "true"));
        var own = System.getProperty("nimmerland.serverboost." + name, settings.getProperty(name, all));
        return !own.trim().equalsIgnoreCase("false");
    }

    /** What is not as tested, or null. After an update of a mod, the new values for the list are in the log. */
    private static String difference(Fix fix) {
        if (fix.mod() == null) return null;
        if (LoadingModList.get().getModFileById(fix.mod()) == null) return fix.mod() + " is not installed";
        var changed = new ArrayList<String>();
        fix.tested().forEach((type, tested) -> {
            var now = print(type);
            if (!now.equals(tested)) changed.add(type + " is now " + now);
        });
        return changed.isEmpty() ? null : "not the tested version of " + fix.mod() + ". " + String.join(", ", changed);
    }

    /** Reads the class file without loading the class. That would be too early for the mixins of other mods. */
    private static String print(String type) {
        try (var in = FixList.class.getClassLoader().getResourceAsStream(type.replace('.', '/') + ".class")) {
            if (in == null) return "missing";
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(in.readAllBytes())).substring(0, 16);
        } catch (Exception e) {
            return "not readable (" + e + ")";
        }
    }

    private FixList() { }
}
