package nimmerland.clientboost.mixin.resourcefullib;

import com.google.gson.JsonElement;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import net.minecraft.Util;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.slf4j.LoggerFactory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(targets = "com.teamresourceful.resourcefullib.client.highlights.HighlightHandler", remap = false)
abstract class HighlightHandlerMixin {
    /** The latest work on the outlines. Set and read on the render thread only, and it never ends with an error. */
    @Unique private static CompletableFuture<Void> nimmerland$outlines = CompletableFuture.completedFuture(null);

    // In Resourceful Lib 3.0.12 this turns the loaded JSON files into lines for each block state. It uses only the
    // files, the registered blocks and two private maps that nothing but this class sees, so it can run on another
    // thread. It empties the maps first. A second reload therefore starts only when the work before it has ended.
    // An error used to fail the whole reload. Now the blocks not done by then have Minecraft's normal outline.
    @WrapMethod(method = "apply(Ljava/util/Map;Lnet/minecraft/server/packs/resources/ResourceManager;"
            + "Lnet/minecraft/util/profiling/ProfilerFiller;)V", require = 1, allow = 1)
    private void nimmerland$prepareInBackground(Map<ResourceLocation, JsonElement> files, ResourceManager resources,
            ProfilerFiller profiler, Operation<Void> prepare) {
        nimmerland$outlines = nimmerland$outlines
                .thenRunAsync(() -> prepare.call(files, resources, profiler), Util.backgroundExecutor())
                .exceptionally(error -> {
                    LoggerFactory.getLogger("Nimmerland Client Boost")
                            .error("Resourceful Lib could not prepare all block outlines", error);
                    return null;
                });
    }

    // The only reader of the outlines. Somebody who looks at a block before they are ready waits here for the rest.
    @Inject(method = "onBlockHighlight", at = @At("HEAD"), require = 1, allow = 1)
    private static void nimmerland$waitForOutlines(Vec3 camera, Entity entity, PoseStack pose, BlockPos pos,
            BlockState state, VertexConsumer lines, CallbackInfoReturnable<Boolean> callback) {
        nimmerland$outlines.join();
    }
}
