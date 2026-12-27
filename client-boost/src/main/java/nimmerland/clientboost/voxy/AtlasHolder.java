package nimmerland.clientboost.voxy;

/** Added to Voxy's rasterizer, which draws pictures of blocks from a copy of the block atlas. */
public interface AtlasHolder {
    int[] nimmerland$pixels();

    int nimmerland$width();

    int nimmerland$height();

    void nimmerland$setAtlas(int[] pixels, int width, int height);
}
