package nimmerland.clientboost.mixin.softimprints;

import com.nine.softimprints.core.contact.model.ModelContactSnapshotCache;
import com.nine.softimprints.core.contact.model.capture.ModelContactCapturePolicy;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/**
 * Lets FirstPersonContactCapturerMixin ask with the same values as Soft Imprints. Unlike a mixin class it has to be
 * public, because Mixin adds it to the target, which is in another package.
 */
@Mixin(value = ModelContactSnapshotCache.class, remap = false)
public interface ModelContactSnapshotCacheAccessor {
    @Accessor("POLICY")
    static ModelContactCapturePolicy nimmerland$policy() {
        throw new AssertionError();
    }

    @Accessor("frameIndex")
    static long nimmerland$frame() {
        throw new AssertionError();
    }
}
