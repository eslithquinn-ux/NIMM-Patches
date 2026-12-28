package nimmerland.serverboost.mixin.autosave;

import java.io.File;
import java.util.Map;
import net.minecraft.core.HolderLookup;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.storage.DimensionDataStorage;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(DimensionDataStorage.class)
public interface DimensionDataStorageAccessor {
    @Accessor("cache")
    Map<String, SavedData> nimmerland$cache();

    @Accessor("registries")
    HolderLookup.Provider nimmerland$registries();

    @Invoker("getDataFile")
    File nimmerland$file(String name);
}
