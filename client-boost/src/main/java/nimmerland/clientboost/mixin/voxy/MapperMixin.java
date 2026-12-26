package nimmerland.clientboost.mixin.voxy;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.Slice;

@Mixin(targets = "me.cortex.voxy.common.world.other.Mapper", remap = false)
abstract class MapperMixin {
    // Stored terrain can hold blocks of mods that are gone. Roxy 0.4.2.1 keeps their entries as they are, but Voxy
    // still marks the list as changed and saves all other entries again each time it opens the world. What really
    // changes is still saved: a block that Minecraft could convert sets the same mark in StateEntry.deserialize,
    // and new blocks and biomes are saved one by one when they turn up.
    @ModifyConstant(method = "loadFromStorage", constant = @Constant(intValue = 1),
            slice = @Slice(
                    from = @At(value = "INVOKE", target = "Ljava/util/List;isEmpty()Z"),
                    to = @At(value = "INVOKE", target = "Lnet/rasanovum/roxy/bridge/RoxyMissingStateBridge;"
                            + "retainMissingIds(Ljava/util/List;Ljava/util/List;)V")),
            require = 1, allow = 1)
    private int nimmerland$unknownBlocksAreNoChange(int changed) {
        return 0;
    }
}
