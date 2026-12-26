package nimmerland.clientboost.voxy;

import java.lang.ref.SoftReference;

/**
 * The block atlas as Voxy last read it back from the graphics card. Voxy's rasterizers share the copy and only read
 * it. The one in use holds it as well, so Java can free it only when no renderer is left, and then does so when
 * memory is short or nobody has asked for it in a long time. Everything here runs on the render thread.
 */
public final class BlockAtlasCopy {
    /** Has to point at the array itself. A rasterizer holds only that, so an object around it could be freed early. */
    private static SoftReference<int[]> pixels = new SoftReference<>(null);
    private static int width;
    private static int height;

    /** False means that there is no copy and the atlas has to be read. */
    public static boolean giveTo(AtlasHolder holder) {
        var kept = pixels.get();
        if (kept == null) return false;
        holder.nimmerland$setAtlas(kept, width, height);
        return true;
    }

    public static void takeFrom(AtlasHolder holder) {
        pixels = new SoftReference<>(holder.nimmerland$pixels());
        width = holder.nimmerland$width();
        height = holder.nimmerland$height();
    }

    /** Only asks for the copy. After hours with one renderer Java would otherwise take it for long forgotten. */
    public static void stillWanted() {
        pixels.get();
    }

    public static void forget() {
        pixels.clear();
    }

    private BlockAtlasCopy() { }
}
