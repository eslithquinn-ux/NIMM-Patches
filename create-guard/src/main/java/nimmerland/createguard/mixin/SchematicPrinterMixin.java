package nimmerland.createguard.mixin;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(targets = "com.simibubi.create.content.schematics.SchematicPrinter", remap = false)
abstract class SchematicPrinterMixin {
    @Shadow private List<BlockPos> deferredBlocks;

    // Every update from a printing Schematicannon carries the full list of waiting blocks, and
    // Create 6.0.10 adds it to the old list. Emptying the old one first makes it a replacement.
    @Inject(method = "fromTag", at = @At("HEAD"), require = 1, allow = 1)
    private void nimmerland$replaceWaitingBlocks(CompoundTag tag, boolean clientPacket, CallbackInfo callback) {
        if (tag.contains("DeferredBlocks")) deferredBlocks.clear();
    }
}
