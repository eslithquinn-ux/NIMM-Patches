package nimmerland.clientboost.mixin.voxy;

import nimmerland.clientboost.voxy.AtlasHolder;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

/** Lets BlockAtlasCopy hand the atlas of one renderer to the next. */
@Mixin(targets = "me.cortex.voxy.client.core.model.bakery.SoftwareRasterizer", remap = false)
abstract class SoftwareRasterizerMixin implements AtlasHolder {
    @Shadow private int[] samplerTexture;
    @Shadow private int samplerWidth;
    @Shadow private int samplerHeight;

    @Shadow public abstract void setSamplerTexture(int[] pixels, int width, int height);

    @Override
    public int[] nimmerland$pixels() {
        return samplerTexture;
    }

    @Override
    public int nimmerland$width() {
        return samplerWidth;
    }

    @Override
    public int nimmerland$height() {
        return samplerHeight;
    }

    @Override
    public void nimmerland$setAtlas(int[] pixels, int width, int height) {
        setSamplerTexture(pixels, width, height);
    }
}
