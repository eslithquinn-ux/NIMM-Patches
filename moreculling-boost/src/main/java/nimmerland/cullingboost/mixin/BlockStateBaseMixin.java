// SPDX-License-Identifier: GPL-3.0-only
// Based on MoreCulling 1.0.11 by FX - PR0CESS and 1Foxy2 (https://github.com/FxMorin/MoreCulling).
// Changed in December 2026 for Nimmerland: shapes are worked out later, when a block is first drawn.
package nimmerland.cullingboost.mixin;

import ca.fxco.moreculling.api.model.BakedOpacity;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.VoxelShape;
import nimmerland.cullingboost.CullingShapes;
import nimmerland.cullingboost.ModelReload;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;

/**
 * After every resource reload MoreCulling 1.0.11 works out the side shapes of all block states and reads the textures
 * of all blocks that are not solid. Here a reload only clears the old values, and a state is worked out when it is
 * first drawn.
 *
 * <p>With ModernFix's option mixin.perf.dynamic_resources, which loads a model only when it is needed, MoreCulling's
 * first pass loads the models of all blocks that are not solid. Its second pass finds an empty list and reads no
 * texture, so all these blocks count as see-through. Here their textures are read with this option too. More sides
 * are hidden then than with MoreCulling alone, the same ones as without the option.
 *
 * <p>The overwritten methods are the ones that MoreCulling's mixins add to this class. The higher priority makes sure
 * that they are there first.
 *
 * <p>Many chunk threads ask at once. The two volatile fields are always written last, so a thread that finds them set
 * also sees the finished values. If two threads work out the same shapes, both get the same result.
 */
@Mixin(value = BlockBehaviour.BlockStateBase.class, priority = 2000)
abstract class BlockStateBaseMixin {
    /** Null until they are worked out. */
    @Unique private volatile VoxelShape[] nimmerland$sideShapes;

    /** True when the two fields below come from the present model. */
    @Unique private volatile boolean nimmerland$modelRead;

    /** One bit for each direction. Before the first model is read, a block counts as see-through on every side. */
    @Unique private byte nimmerland$emptySides;
    @Unique private boolean nimmerland$opaque;

    @Shadow
    protected abstract BlockState asState();

    /** MoreCulling calls this for every block state at the end of a reload, on the render thread. */
    @Overwrite
    public void moreculling$initShapeCache() {
        nimmerland$sideShapes = null;
        nimmerland$modelRead = false;
        CullingShapes.fillSharedMap(asState());
    }

    @Overwrite
    public VoxelShape moreculling$getFaceCullingShape(Direction side) {
        VoxelShape[] shapes = nimmerland$sideShapes;
        if (shapes == null) {
            int round = ModelReload.round();
            shapes = CullingShapes.of(asState());
            synchronized (ModelReload.LOCK) {
                if (ModelReload.isStill(round)) nimmerland$sideShapes = shapes;
            }
        }
        return shapes[side.ordinal()];
    }

    @Overwrite
    public boolean moreculling$hasQuadsOnSide(Direction side) {
        if (!nimmerland$modelRead) nimmerland$readModel();
        if (side == null) return nimmerland$emptySides != 0b111111;
        return (nimmerland$emptySides & 1 << side.ordinal()) == 0;
    }

    @Overwrite
    public void moreculling$setHasQuadsOnSide(byte emptySides) {
        nimmerland$emptySides = emptySides;
    }

    @Overwrite
    public boolean moreculling$hasTextureTranslucency(Direction side) {
        if (!nimmerland$modelRead) nimmerland$readModel();
        return !nimmerland$opaque;
    }

    @Overwrite
    public void moreculling$setHasTextureTranslucency(boolean translucent) {
        nimmerland$opaque = !translucent;
    }

    @Unique
    private void nimmerland$readModel() {
        BlockState state = asState();
        if (state.canOcclude()) {
            // MoreCulling does not read the models of solid blocks either.
            nimmerland$modelRead = true;
            return;
        }
        int round = ModelReload.round();
        if (round == ModelReload.RUNNING) return;
        // This can load the model. It stays outside the lock, because ModernFix has its own lock for loading.
        BakedModel model = CullingShapes.model(state);
        if (model == null) return;
        synchronized (ModelReload.LOCK) {
            if (nimmerland$modelRead || !ModelReload.isStill(round)) return;
            try {
                // Reads the textures and calls the two setters above.
                ((BakedOpacity) model).moreculling$resetTranslucencyCache(state);
            } catch (Throwable ignored) {
                // MoreCulling ignores a model that fails here as well. Its block keeps the values that it had before.
            }
            nimmerland$modelRead = true;
        }
    }
}
