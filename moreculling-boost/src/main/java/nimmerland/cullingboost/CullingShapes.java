// SPDX-License-Identifier: GPL-3.0-only
// Based on MoreCulling 1.0.11 by FX - PR0CESS and 1Foxy2 (https://github.com/FxMorin/MoreCulling).
// Changed in December 2026 for Nimmerland: shapes are worked out later, when a block is first drawn.
package nimmerland.cullingboost;

import ca.fxco.moreculling.MoreCulling;
import ca.fxco.moreculling.api.model.BakedOpacity;
import java.util.Arrays;
import java.util.Set;
import net.minecraft.client.renderer.block.BlockModelShaper;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Does for one block state what MoreCulling 1.0.11 does for all of them after a resource reload. */
public final class CullingShapes {
    private static final Direction[] SIDES = Direction.values();

    // Most blocks are empty or full. They share these two lists, which nobody may change.
    private static final VoxelShape[] EMPTY = onEverySide(Shapes.empty());
    private static final VoxelShape[] FULL = onEverySide(Shapes.block());

    // Create 6.0.10 keeps the shapes of these blocks in plain hash maps and fills them when it is first asked.
    private static final Set<String> BLOCKS_WITH_SHARED_MAP = Set.of(
        "com.simibubi.create.content.kinetics.belt.BeltBlock",
        "com.simibubi.create.content.logistics.chute.AbstractChuteBlock");

    private CullingShapes() { }

    /** The shape of every side, in the order of {@link Direction}. Faces of a neighbour can only hide behind it. */
    public static VoxelShape[] of(BlockState state) {
        VoxelShape shape = null;
        if (!state.canOcclude()) {
            // The model file of a block that is not solid can contain a shape for culling.
            BakedModel model = model(state);
            if (model != null) shape = ((BakedOpacity) model).moreculling$getCullingShape(state);
        }
        if (shape == null) shape = state.getOcclusionShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO);
        if (shape == null || shape.isEmpty()) return EMPTY;

        VoxelShape[] sides = FULL;
        if (!Block.isShapeFullBlock(shape)) {
            sides = new VoxelShape[SIDES.length];
            for (Direction side : SIDES) sides[side.ordinal()] = shape.getFaceShape(side);
        }
        if (!state.canOcclude()) return sides;
        for (Direction side : SIDES) {
            if (sides[side.ordinal()].isEmpty()) continue;
            // Nothing hides behind a side of a solid block that is open for the game itself.
            if (state.getFaceOcclusionShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO, side).isEmpty()) {
                if (sides == FULL) sides = FULL.clone();
                sides[side.ordinal()] = Shapes.empty();
            }
        }
        return sides;
    }

    /**
     * The model from the list that the last reload made, or null before the first one.
     *
     * <p>The shorter way through the block state is not safe. With mixin.perf.dynamic_resources of ModernFix 5.27.27 a
     * state remembers its model, and a thread that loads one during a reload can leave the old model there. The
     * textures of such a model are deleted, and reading them crashes the game.
     */
    public static BakedModel model(BlockState state) {
        if (MoreCulling.blockRenderManager == null) return null;
        return MoreCulling.blockRenderManager.getBlockModelShaper().getModelManager()
            .getModel(BlockModelShaper.stateToModelLocation(state));
    }

    /**
     * Has to be called on the render thread after every reload, like MoreCulling's own pass. Otherwise several chunk
     * threads would fill Create's maps at once, which hash maps do not allow.
     */
    public static void fillSharedMap(BlockState state) {
        for (Class<?> type = state.getBlock().getClass(); type != Block.class; type = type.getSuperclass()) {
            if (BLOCKS_WITH_SHARED_MAP.contains(type.getName())) {
                state.getOcclusionShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO);
                return;
            }
        }
    }

    private static VoxelShape[] onEverySide(VoxelShape shape) {
        VoxelShape[] sides = new VoxelShape[SIDES.length];
        Arrays.fill(sides, shape);
        return sides;
    }
}
