package nimmerland.clientboost.mixin.backpacks;

import net.minecraft.client.Minecraft;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(targets = "net.p3pp3rf1y.sophisticatedbackpacks.client.render.ClientBackpackShapeProvider", remap = false)
abstract class ClientBackpackShapeProviderMixin {
    @Unique private volatile boolean nimmerland$modelsReady;

    @Shadow
    protected abstract VoxelShape computeShapeFromLoadedModel(Minecraft minecraft, BlockState state);

    // Each time the models are loaded, Sophisticated Backpacks 3.26.19 works out the outlines of all states of its
    // six backpack blocks. The models can also be asked later. With ModernFix only the states that are used ask for
    // one. Without it Minecraft asks for all of them when a world is entered, so the work only moves there.
    @Inject(method = "rebuildShapes", at = @At("HEAD"), cancellable = true, require = 1, allow = 1)
    private void nimmerland$notAllAtOnce(CallbackInfo callback) {
        if (Minecraft.getInstance().getBlockRenderer() == null) return;
        nimmerland$modelsReady = true;
        callback.cancel();
    }

    // The mod's own model keeps every outline that it has worked out, also when several threads ask, so it costs
    // little to ask again each time. New resources bring new models, so an old outline cannot stay. For a model that a
    // resource pack has replaced, the mod's current default outline is used, not the one of the last reload.
    @Inject(method = "getShape", at = @At("HEAD"), cancellable = true, require = 1, allow = 1)
    private void nimmerland$askModel(BlockState state, CallbackInfoReturnable<VoxelShape> callback) {
        if (nimmerland$modelsReady) {
            callback.setReturnValue(computeShapeFromLoadedModel(Minecraft.getInstance(), state));
        }
    }
}
