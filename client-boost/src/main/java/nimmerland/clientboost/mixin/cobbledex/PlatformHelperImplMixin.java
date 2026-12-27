package nimmerland.clientboost.mixin.cobbledex;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import java.util.Collections;
import java.util.Map;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(targets = "com.cobbledex.platform.neoforge.PlatformHelperImpl", remap = false)
abstract class PlatformHelperImplMixin {
    @Unique private static volatile Map<String, String> nimmerland$loadedMods;

    // CobbleDex 2.32.18 wants this map for every single spawn file it reads, and builds it anew each time. The
    // mods cannot change while the game runs. CobbleDex only reads the map, and nobody can write to the shared one.
    @WrapMethod(method = "getLoadedMods", require = 1, allow = 1)
    private static Map<String, String> nimmerland$listModsOnce(Operation<Map<String, String>> original) {
        var mods = nimmerland$loadedMods;
        if (mods == null) {
            mods = Collections.unmodifiableMap(original.call());
            nimmerland$loadedMods = mods;
        }
        return mods;
    }
}
