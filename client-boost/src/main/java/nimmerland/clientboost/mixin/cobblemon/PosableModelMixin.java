package nimmerland.clientboost.mixin.cobblemon;

import com.cobblemon.mod.common.client.render.models.blockbench.PosableModel;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.client.renderer.RenderStateShard;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;

@Mixin(value = PosableModel.class, remap = false)
abstract class PosableModelMixin {
    // The keys are names of textures together with three switches. Nearly all names are files in the resource packs,
    // and an NPC with a player's skin has one of its own. Minecraft keeps its render types for entities the same way.
    @Unique private static final Map<List<Object>, RenderType> nimmerland$LAYERS = new ConcurrentHashMap<>();

    // Cobblemon 1.8.4 makes a new RenderType for every glowing part in every frame. Iris keeps a buffer for each of
    // them for some seconds and cannot draw two of them together. Render types with the same texture and the same
    // switches do exactly the same, so one is enough. It holds only the name of the texture, and after a resource
    // reload that name leads to the new picture. Blended animations and scrolling textures do not come through here.
    // They change all the time and stay as they are.
    @WrapOperation(method = "getLayer", at = @At(value = "INVOKE",
            target = "Lcom/cobblemon/mod/common/client/render/models/blockbench/PosableModel;makeLayer("
                    + "Lnet/minecraft/client/renderer/RenderStateShard$EmptyTextureStateShard;ZZZ)"
                    + "Lnet/minecraft/client/renderer/RenderType;"),
            require = 1, allow = 1)
    private RenderType nimmerland$keepLayer(PosableModel model, @Coerce RenderStateShard textureState,
            boolean emissive, boolean translucent, boolean cull, Operation<RenderType> makeLayer,
            ResourceLocation texture) {
        return nimmerland$LAYERS.computeIfAbsent(List.of(texture, emissive, translucent, cull),
                key -> makeLayer.call(model, textureState, emissive, translucent, cull));
    }
}
