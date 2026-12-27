package nimmerland.clientboost.mixin.fancymenu;

import com.mojang.blaze3d.vertex.PoseStack;
import nimmerland.clientboost.fancymenu.MarkedPose;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

/** Only adds the mark. After this mixin, BoostPlugin calls MenuPoses, which makes FancyMenu's methods look at it. */
@Mixin(PoseStack.class)
abstract class PoseStackMixin implements MarkedPose {
    @Unique private boolean nimmerland$inMenu;

    @Override
    public void nimmerland$markAsMenu() {
        nimmerland$inMenu = true;
    }

    @Override
    public boolean nimmerland$isInMenu() {
        return nimmerland$inMenu;
    }
}
