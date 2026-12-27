package nimmerland.clientboost.mixin.cobblegacha;

import com.cobbleserverutils.machine.MachineEntity;
import com.cobbleserverutils.machine.client.MachineRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.world.phys.AABB;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(value = MachineRenderer.class, remap = false)
abstract class MachineRendererMixin implements BlockEntityRenderer<MachineEntity> {
    // The space that a whole machine needs. NeoForge's own answer is one block, but a machine is two by two blocks
    // wide and three high, and its block entity sits in the corner with the lowest x and z. The middle of the drawn
    // model is always at x + 1, z + 1, whichever way it faces. In CobbleGacha Expanded 4.3, no corner of the 20
    // models, in any animation, is further than 1.11 blocks from that middle along x or z, below the floor or higher
    // than 3 blocks. The prizes on the screen stay inside of that. So the box has 0.29 blocks to spare at the sides,
    // 0.2 below and 0.3 above. A machine turns in steps of 90 degrees, so the same box fits all four directions.
    // Entity Culling asks for this box too, on its own thread when its safe mode is switched off.
    @Override
    public AABB getRenderBoundingBox(MachineEntity machine) {
        var pos = machine.getBlockPos();
        return new AABB(pos.getX() - 0.4, pos.getY() - 0.2, pos.getZ() - 0.4,
                pos.getX() + 2.4, pos.getY() + 3.3, pos.getZ() + 2.4);
    }
}
