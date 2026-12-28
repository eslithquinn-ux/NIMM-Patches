package nimmerland.clientboost.mixin.sodium;

import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.caffeinemc.mods.sodium.api.vertex.format.common.EntityVertex;
import net.caffeinemc.mods.sodium.client.render.vertex.buffer.BufferBuilderExtension;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

// The shimmer of enchanted armor and the outline of glowing creatures are the same model drawn once more, into buffers
// with less data per corner. Sodium 0.8.15 fills only buffers of the full format, so Minecraft calculated the shimmer,
// and a creature together with its outline, corner by corner. The last digit often came out different from the armor or
// from the glow on the creature, and at such pixels the game leaves the shimmer or the glow out. Sodium still brings the
// converter for the shorter formats.
@Mixin(value = BufferBuilder.class, priority = 1400)
abstract class BufferBuilderMixin implements BufferBuilderExtension {
    @Shadow @Final private VertexFormat format;

    @Override
    public boolean sodium$canUseIntrinsics(VertexFormat format) {
        return format == this.format || format == EntityVertex.FORMAT
                && (this.format == DefaultVertexFormat.POSITION_TEX || this.format == DefaultVertexFormat.POSITION_TEX_COLOR);
    }
}
