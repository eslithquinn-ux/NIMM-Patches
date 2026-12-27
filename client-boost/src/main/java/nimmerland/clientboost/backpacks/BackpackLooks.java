package nimmerland.clientboost.backpacks;

import com.google.common.cache.Cache;
import com.google.common.cache.CacheBuilder;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import java.time.Duration;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.p3pp3rf1y.sophisticatedbackpacks.backpack.wrapper.BackpackRenderInfo;
import net.p3pp3rf1y.sophisticatedcore.init.ModCoreDataComponents;

/**
 * What a backpack looks like: its tanks, its battery, the item on its front, and whether it cooks or plays music.
 * Sophisticated Backpacks 3.26.19 keeps this packed in one component of the item. Every change puts a new object
 * there, so a look belongs to that object: after a change it is read again, and two backpacks can only share a look
 * when they share the very same data. A look is for drawing. Nothing may change it.
 */
public final class BackpackLooks {
    /** Weak keys are compared by identity. A look holds its own key, so it is the two limits that free the memory. */
    private static final Cache<CustomData, BackpackRenderInfo> LOOKS = CacheBuilder.newBuilder()
            .weakKeys()
            .maximumSize(512)
            .expireAfterAccess(Duration.ofMinutes(1))
            .build();

    public static BackpackRenderInfo of(ItemStack backpack, Operation<BackpackRenderInfo> read) {
        CustomData data = backpack.get(ModCoreDataComponents.RENDER_INFO_TAG);
        // Reading an old backpack also converts it, so that has to be done with the item itself.
        if (data == null) return read.call(backpack);
        var look = LOOKS.getIfPresent(data);
        if (look == null) {
            // A look keeps the item it was read from. With a copy, the real one is not held in memory.
            look = read.call(backpack.copy());
            LOOKS.put(data, look);
        }
        return look;
    }

    private BackpackLooks() { }
}
