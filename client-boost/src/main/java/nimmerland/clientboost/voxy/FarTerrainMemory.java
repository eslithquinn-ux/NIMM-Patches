package nimmerland.clientboost.voxy;

import java.util.Arrays;
import org.lwjgl.opengl.GL;
import org.lwjgl.opengl.GL11C;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** How much graphics memory Voxy may take for the far terrain on cards that Voxy does not ask itself. */
public final class FarTerrainMemory {
    private static final Logger LOG = LoggerFactory.getLogger("Nimmerland Client Boost");
    private static final long MB = 1024L * 1024L;
    /** What Voxy leaves to the rest of the game on cards that it does ask, and the least it takes there. */
    static final long FOR_THE_GAME = 1536 * MB, LEAST = 512 * MB;
    /** From GL_ATI_meminfo: four numbers in KB, the first one is all free memory for textures. */
    private static final int TEXTURE_FREE_MEMORY_ATI = 0x87FC;

    /** The size Voxy has chosen, or less if the graphics card has less room. Needs the thread that draws. */
    public static long limit(long wanted) {
        if (!GL.getCapabilities().GL_ATI_meminfo) return wanted;
        var free = new int[4];
        GL11C.glGetIntegerv(TEXTURE_FREE_MEMORY_ATI, free);
        long size = limit(wanted, free[0] * 1024L);
        LOG.info("Far terrain: {} MB of graphics memory instead of {} MB, the card has {} MB free",
                size / MB, wanted / MB, Arrays.stream(free).mapToLong(kb -> kb / 1024).boxed().toList());
        return size;
    }

    /** The same rule as Voxy's own. A driver that states nothing useful changes nothing. */
    static long limit(long wanted, long free) {
        if (free <= 0) return wanted;
        return Math.min(wanted, Math.max(LEAST, (free - FOR_THE_GAME) / MB * MB));
    }

    private FarTerrainMemory() { }
}
