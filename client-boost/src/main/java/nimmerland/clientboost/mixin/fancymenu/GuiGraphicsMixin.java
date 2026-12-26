package nimmerland.clientboost.mixin.fancymenu;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.MultiBufferSource;
import nimmerland.clientboost.fancymenu.MarkedPose;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GuiGraphics.class)
abstract class GuiGraphicsMixin {
    // Everything in FancyMenu 3.9.14 that reads the notes draws with a GuiGraphics. The other constructor makes a new
    // pose and calls this one, so every pose has its mark before anything in a menu moves it.
    @Inject(method = "<init>(Lnet/minecraft/client/Minecraft;Lcom/mojang/blaze3d/vertex/PoseStack;"
            + "Lnet/minecraft/client/renderer/MultiBufferSource$BufferSource;)V",
            at = @At("RETURN"), require = 1, allow = 1)
    private void nimmerland$markPose(Minecraft minecraft, PoseStack pose, MultiBufferSource.BufferSource buffers,
            CallbackInfo callback) {
        ((MarkedPose) pose).nimmerland$markAsMenu();
    }
}
