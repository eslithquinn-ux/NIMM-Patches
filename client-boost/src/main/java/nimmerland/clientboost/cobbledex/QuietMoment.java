package nimmerland.clientboost.cobbledex;

import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;

/**
 * Whether short pauses of the game would go unnoticed right now: a screen is open, or the view has stood still for
 * three seconds. The time is counted in ticks, so vsync and a limit of frames make no difference.
 */
public final class QuietMoment {
    private static final int TICKS_TO_WAIT = 60;

    private static Vec3 position;
    private static float pitch;
    private static float yaw;
    private static int stillTicks;

    /** Has to be called once in every tick. After a screen is closed, the three seconds begin anew. */
    public static void tick() {
        var minecraft = Minecraft.getInstance();
        // The camera and not the player, because some mods move only the camera.
        var camera = minecraft.gameRenderer.getMainCamera();
        var isStill = camera.getPosition().equals(position) && camera.getXRot() == pitch && camera.getYRot() == yaw;
        position = camera.getPosition();
        pitch = camera.getXRot();
        yaw = camera.getYRot();
        stillTicks = isStill && minecraft.screen == null ? stillTicks + 1 : 0;
    }

    public static boolean isNow() {
        return stillTicks >= TICKS_TO_WAIT || Minecraft.getInstance().screen != null;
    }

    private QuietMoment() { }
}
