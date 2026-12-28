package nimmerland.clientboost.mixin.accessories;

import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.blaze3d.vertex.VertexFormatElement;
import net.caffeinemc.mods.sodium.api.vertex.attributes.common.PositionAttribute;
import net.caffeinemc.mods.sodium.api.vertex.buffer.VertexBufferWriter;
import org.lwjgl.system.MemoryStack;
import org.spongepowered.asm.mixin.Mixin;

// The Accessories screen notes where each worn accessory is drawn. Its note taker tells Sodium that it can take whole
// models at once with "push", but in Sodium 0.8.15 the method is called "sodium$push". So every accessory that is drawn
// like an item (backpack, bracelet, phone) stopped with an AbstractMethodError. Same work, under the name Sodium calls.
@Mixin(targets = "io.wispforest.accessories.client.MPOATVConstructingVertexConsumer", remap = false)
abstract class PositionCollectorMixin implements VertexConsumer, VertexBufferWriter {
    @Override
    public void sodium$push(MemoryStack stack, long vertices, int count, VertexFormat format) {
        long position = vertices + format.getOffset(VertexFormatElement.POSITION);
        for (int i = 0; i < count; i++, position += format.getVertexSize()) {
            addVertex(PositionAttribute.getX(position), PositionAttribute.getY(position), PositionAttribute.getZ(position));
        }
    }
}
