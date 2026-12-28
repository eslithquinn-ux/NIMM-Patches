package nimmerland.clientboost.mixin.iris;

import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.VertexFormat;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.VarHandle;
import net.caffeinemc.mods.sodium.api.vertex.format.common.EntityVertex;
import net.irisshaders.iris.vertices.IrisVertexFormats;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

// With a shader pack on, each corner of a model carries more data, so Iris gives these buffers a format of its own.
// Sodium 0.8.15 fills only buffers of the usual format in one go. Every cube of every animal, monster, player and
// Pokémon went to Minecraft instead, corner by corner, although Iris still brings the converter for Sodium.
@Mixin(value = BufferBuilder.class, priority = 1500)
abstract class BufferBuilderMixin {
    /** Iris completes each corner when the next one starts, and leaves out the last one if it came from Sodium. */
    @Unique private static final VarHandle nimmerland$LAST_FROM_SODIUM = nimmerland$fieldOfIris("skipEndVertexOnce");

    @Shadow @Final private VertexFormat format;

    @Shadow private void endLastVertex() { }

    /** The method comes from the fix matching-layers. */
    @Inject(method = "sodium$canUseIntrinsics(Lcom/mojang/blaze3d/vertex/VertexFormat;)Z", at = @At("HEAD"), cancellable = true, remap = false, require = 1, allow = 1)
    private void nimmerland$takeModels(VertexFormat format, CallbackInfoReturnable<Boolean> info) {
        if (this.format == IrisVertexFormats.ENTITY && format == EntityVertex.FORMAT) info.setReturnValue(true);
    }

    @Inject(method = "sodium$push", at = @At("HEAD"), remap = false, require = 1, allow = 1)
    private void nimmerland$completeLastCorner(CallbackInfo info) {
        if (format == IrisVertexFormats.ENTITY) endLastVertex();
    }

    // Iris does this itself, but for a method "push", which has been "sodium$push" since Sodium 0.8.
    @Inject(method = "sodium$push", at = @At("TAIL"), remap = false, require = 1, allow = 1)
    private void nimmerland$leaveOutLastCorner(CallbackInfo info) {
        if (format == IrisVertexFormats.ENTITY) nimmerland$LAST_FROM_SODIUM.set((BufferBuilder) (Object) this, true);
    }

    @Unique
    private static VarHandle nimmerland$fieldOfIris(String name) {
        try {
            return MethodHandles.lookup().findVarHandle(BufferBuilder.class, name, boolean.class);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Iris has no " + name + " in the buffers. Switch the fix shader-models off", e);
        }
    }
}
