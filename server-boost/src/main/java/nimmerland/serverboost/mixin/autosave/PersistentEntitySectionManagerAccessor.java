package nimmerland.serverboost.mixin.autosave;

import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import it.unimi.dsi.fastutil.longs.LongSet;
import java.util.function.Consumer;
import net.minecraft.world.level.entity.EntityAccess;
import net.minecraft.world.level.entity.PersistentEntitySectionManager;
import net.minecraft.world.level.entity.Visibility;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(PersistentEntitySectionManager.class)
public interface PersistentEntitySectionManagerAccessor<T extends EntityAccess> {
    @Accessor("chunkVisibility")
    Long2ObjectMap<Visibility> nimmerland$visibility();

    @Invoker("getAllChunksToSave")
    LongSet nimmerland$chunksToSave();

    @Invoker("storeChunkSections")
    boolean nimmerland$store(long chunk, Consumer<T> afterwards);

    @Invoker("processChunkUnload")
    boolean nimmerland$unload(long chunk);
}
