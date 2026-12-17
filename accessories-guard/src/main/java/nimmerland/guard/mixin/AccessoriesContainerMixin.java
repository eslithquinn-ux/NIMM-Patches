package nimmerland.guard.mixin;

import io.wispforest.accessories.api.AccessoriesCapability;
import io.wispforest.accessories.impl.AccessoriesContainerImpl;
import io.wispforest.accessories.impl.ExpandedSimpleContainer;
import java.util.Map;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(value = AccessoriesContainerImpl.class, remap = false)
abstract class AccessoriesContainerMixin {
    @Shadow private ExpandedSimpleContainer accessories;
    @Shadow private String slotName;
    @Shadow private Integer baseSize;
    @Shadow protected Map<?, ?> modifiers;
    @Shadow protected AccessoriesCapability capability;
    @Unique private boolean nimmerland$reported;

    // beta.54 stores the rounded proposed size in local 7, before allocating either inventory.
    @ModifyVariable(method = "update()V", at = @At("STORE"), index = 7, require = 1, allow = 1)
    private int nimmerland$guardNegativeSize(int proposed) {
        if (proposed >= 0) {
            nimmerland$reported = false;
            return proposed;
        }
        int retained = accessories.getContainerSize();
        if (!nimmerland$reported) {
            nimmerland$reported = true;
            System.getLogger("NimmerlandAccessoriesGuard").log(System.Logger.Level.WARNING,
                    "Rejected negative slot count " + proposed + "; retained=" + retained
                    + "; entity=" + capability.entity() + "; slot=" + slotName
                    + "; base=" + baseSize + "; modifiers=" + modifiers);
        }
        return retained;
    }
}
