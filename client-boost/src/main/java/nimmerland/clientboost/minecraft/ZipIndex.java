package nimmerland.clientboost.minecraft;

import com.google.common.collect.Iterators;
import java.util.ArrayList;
import java.util.Enumeration;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/** Knows for every folder of an opened zip which files are in it and in the folders below it. */
public final class ZipIndex {
    /**
     * One index for each opened zip. The keys are weak and an index holds only names, so a closed zip can be freed.
     * The first use of this map after that drops its index. A zip that is opened again gets a new one.
     */
    private static final Map<ZipFile, Map<String, List<String>>> INDEXES = new WeakHashMap<>();

    /**
     * The files whose name starts with the folder, in the order they have in the zip. Resources are loaded on
     * several threads, so two of them can ask at once. An index is never changed after it has been built.
     *
     * @param folder has to end with a slash
     */
    public static Enumeration<ZipEntry> filesIn(ZipFile zip, String folder) {
        Map<String, List<String>> index;
        synchronized (INDEXES) {
            index = INDEXES.computeIfAbsent(zip, ZipIndex::build);
        }
        var names = index.getOrDefault(folder, List.of());
        return Iterators.asEnumeration(Iterators.transform(names.iterator(), zip::getEntry));
    }

    /** Puts every file into the list of each folder above it: a.png of x/y/a.png belongs to x/ and to x/y/. */
    private static Map<String, List<String>> build(ZipFile zip) {
        var index = new HashMap<String, List<String>>();
        for (var entries = zip.entries(); entries.hasMoreElements(); ) {
            var file = entries.nextElement();
            if (file.isDirectory()) continue;
            var name = file.getName();
            for (int slash = name.indexOf('/'); slash >= 0; slash = name.indexOf('/', slash + 1)) {
                index.computeIfAbsent(name.substring(0, slash + 1), folder -> new ArrayList<>()).add(name);
            }
        }
        return index;
    }

    private ZipIndex() { }
}
