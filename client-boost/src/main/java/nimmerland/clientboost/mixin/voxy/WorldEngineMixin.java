package nimmerland.clientboost.mixin.voxy;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(targets = "me.cortex.voxy.common.world.WorldEngine", remap = false)
abstract class WorldEngineMixin {
    // The number is how many sections of the far terrain may stay unpacked in memory after their last use, for each
    // open dimension. Voxy 0.2.16-beta takes 2,048 when Java may use about 4 GB or more, and 1,024 otherwise. A
    // section takes 256 KB, so 1,024 saves up to 256 MB. A section that is dropped has to be read and unpacked again
    // when it is needed. Only sections that are already saved get here, so nothing is lost.
    @ModifyArg(
            method = "<init>(Lme/cortex/voxy/common/config/section/SectionStorage;"
                    + "Lme/cortex/voxy/commonImpl/VoxyInstance;)V",
            at = @At(value = "INVOKE", target = "Lme/cortex/voxy/common/world/ActiveSectionTracker;<init>(I"
                    + "Lme/cortex/voxy/common/world/ActiveSectionTracker$SectionLoader;I"
                    + "Lme/cortex/voxy/common/world/WorldEngine;)V"),
            index = 2, require = 1, allow = 1)
    private int nimmerland$keepFewerSections(int count) {
        return Math.min(count, 1024);
    }
}
