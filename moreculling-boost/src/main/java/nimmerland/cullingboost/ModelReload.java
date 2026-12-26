// SPDX-License-Identifier: GPL-3.0-only
// Based on MoreCulling 1.0.11 by FX - PR0CESS and 1Foxy2 (https://github.com/FxMorin/MoreCulling).
// Changed in December 2026 for Nimmerland: shapes are worked out later, when a block is first drawn.
package nimmerland.cullingboost;

/**
 * Chunk threads look at block models and their textures at any time, and a resource reload replaces both on the
 * render thread. This class keeps the two apart.
 *
 * <p>Whoever looks at a model notes the {@link #round()} first, and stores the result only if that round is still the
 * present one. So nothing that comes from an old model stays after a reload.
 */
public final class ModelReload {
    /**
     * Held while a result is stored, while textures are read, and while a reload begins or ends. Only one thread reads
     * at a time, because MoreCulling lets all models share a random source that is not made for several threads.
     */
    public static final Object LOCK = new Object();

    /** Stands for "a reload is replacing the models". Nothing is stored and no texture is read then. */
    public static final int RUNNING = 0;

    private static int lastRound = 1;
    private static volatile int round = lastRound;

    private ModelReload() { }

    public static int round() {
        return round;
    }

    /** The answer holds only as long as the caller has the {@link #LOCK}. */
    public static boolean isStill(int earlierRound) {
        return round == earlierRound && round != RUNNING;
    }

    /** Waits for a thread that is reading textures. After this no thread starts to read them. */
    public static void begin() {
        synchronized (LOCK) {
            round = RUNNING;
        }
    }

    public static void end() {
        synchronized (LOCK) {
            round = ++lastRound;
        }
    }
}
