package nimmerland.clientboost.mixin.cobbledex;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(targets = "com.cobbledex.SpeciesNameNormalizer", remap = false)
abstract class SpeciesNameNormalizerMixin {
    /** Far more than there are Pokemon. The limit only keeps the map small if somebody asks for other texts. */
    @Unique private static final int nimmerland$MOST_NAMES = 50_000;
    @Unique private static final Map<String, String> nimmerland$tidyNames = new ConcurrentHashMap<>();

    // CobbleDex 2.32.18 tidies up the same few thousand names again and again while it fills the recipe viewer. The
    // result depends on nothing but the name. Null goes to the original, which answers it with its own exception.
    @WrapMethod(method = "normalize", require = 1, allow = 1)
    private String nimmerland$tidyUpOnce(String name, Operation<String> original) {
        if (name == null) return original.call(name);
        var known = nimmerland$tidyNames.get(name);
        if (known != null) return known;
        var tidy = original.call(name);
        if (nimmerland$tidyNames.size() < nimmerland$MOST_NAMES) nimmerland$tidyNames.put(name, tidy);
        return tidy;
    }
}
