package nimmerland.clientboost.mixin.cobblegacha;

import com.cobbleserverutils.machine.MachineEntity;
import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import com.llamalad7.mixinextras.sugar.ref.LocalBooleanRef;
import com.mojang.blaze3d.vertex.PoseStack;
import dev.tr7zw.entityculling.EntityCullingModBase;
import dev.tr7zw.entityculling.access.Cullable;
import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import java.util.SortedSet;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderBuffers;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderDispatcher;
import net.minecraft.server.level.BlockDestructionProgress;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.client.ClientHooks;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(targets = "net.caffeinemc.mods.sodium.client.render.SodiumWorldRenderer", remap = false)
abstract class SodiumWorldRendererMixin {
    // CobbleGacha's machines ask to be drawn always. When Sodium 0.8.15 draws the world, it goes through all such
    // blocks in this method and only their distance counts. Whatever else draws a machine calls its renderer without
    // coming through here and is not changed. That includes the shadows of Iris 1.8.14, so a machine behind the camera
    // still throws one.
    @WrapWithCondition(
            method = "renderGlobalBlockEntities",
            at = @At(value = "INVOKE", target = "Lnet/caffeinemc/mods/sodium/client/render/SodiumWorldRenderer;"
                    + "renderBlockEntity(Lcom/mojang/blaze3d/vertex/PoseStack;"
                    + "Lnet/minecraft/client/renderer/RenderBuffers;Lit/unimi/dsi/fastutil/longs/Long2ObjectMap;"
                    + "FLnet/minecraft/client/renderer/MultiBufferSource$BufferSource;DDD"
                    + "Lnet/minecraft/client/renderer/blockentity/BlockEntityRenderDispatcher;"
                    + "Lnet/minecraft/world/level/block/entity/BlockEntity;Lnet/minecraft/client/player/LocalPlayer;"
                    + "Lcom/llamalad7/mixinextras/sugar/ref/LocalBooleanRef;)V"),
            require = 1, allow = 1)
    private boolean nimmerland$canBeSeen(
            PoseStack pose, RenderBuffers buffers, Long2ObjectMap<SortedSet<BlockDestructionProgress>> breaking,
            float partialTick, MultiBufferSource.BufferSource target, double cameraX, double cameraY, double cameraZ,
            BlockEntityRenderDispatcher renderers, BlockEntity block, LocalPlayer player, LocalBooleanRef glowing) {
        if (!(block instanceof MachineEntity)) return true;
        if (nimmerland$isBehindWall(block)) return false;
        var view = Minecraft.getInstance().levelRenderer.getFrustum();
        return ClientHooks.isBlockEntityRendererVisible(renderers, block, view);
    }

    // Entity Culling 1.11.3 also looks for walls in front of blocks that ask to be drawn always, but then draws them
    // anyway. This is the question that it asks for all other blocks. It never marks a block from its list of
    // exceptions as hidden, so a machine in that list is only left out when it is outside of the view.
    @Unique
    private static boolean nimmerland$isBehindWall(BlockEntity block) {
        if (EntityCullingModBase.instance.config.skipBlockEntityCulling) return false;
        return block instanceof Cullable state && !state.isForcedVisible() && state.isCulled();
    }
}
