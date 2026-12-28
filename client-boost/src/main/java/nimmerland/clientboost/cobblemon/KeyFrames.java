package nimmerland.clientboost.cobblemon;

import com.bedrockk.molang.runtime.MoLangRuntime;
import com.cobblemon.mod.common.client.render.models.blockbench.bedrock.animation.BedrockAnimationKeyFrame;
import com.cobblemon.mod.common.client.render.models.blockbench.bedrock.animation.InterpolationMathKt;
import com.cobblemon.mod.common.client.render.models.blockbench.bedrock.animation.InterpolationType;
import com.cobblemon.mod.common.client.render.models.blockbench.bedrock.animation.MolangBoneValue;
import java.util.SortedMap;
import net.minecraft.world.phys.Vec3;

/**
 * The key frames of one movement as lists. Cobblemon keeps them in a tree and walks through it from the start, up to
 * three times for every bone in every frame, and it works a soft movement out three times, once for x, y and z each.
 * This finds the two key frames around a moment at once and then calculates the same, down to the last digit.
 */
public final class KeyFrames {
    private final double[] times;
    private final BedrockAnimationKeyFrame[] frames;

    public KeyFrames(SortedMap<Double, BedrockAnimationKeyFrame> movement) {
        frames = movement.values().toArray(new BedrockAnimationKeyFrame[0]);
        times = new double[frames.length];
        int i = 0;
        for (var time : movement.keySet()) times[i++] = time;
    }

    public int size() {
        return frames.length;
    }

    public Vec3 at(double time, MoLangRuntime runtime) {
        int next = firstAfter(time);
        var after = next < frames.length ? frames[next] : null;
        var before = next > 0 ? frames[next - 1] : null;
        var to = after == null ? Vec3.ZERO : after.getPre().resolve(time, runtime);
        var from = before == null ? Vec3.ZERO : before.getPost().resolve(time, runtime);
        if (before == null) return to;
        if (after == null) return from;
        double part = InterpolationMathKt.linearLerpAlpha(before.getTime(), after.getTime(), time);
        if (before.getInterpolationType() == InterpolationType.SMOOTH || after.getInterpolationType() == InterpolationType.SMOOTH) {
            var earlier = next > 1 ? frames[next - 2] : null;
            var later = next + 1 < frames.length ? frames[next + 1] : null;
            var soft = soft(earlier, before, after, later, part);
            return soft != null ? soft : InterpolationMathKt.catmullromLerp(earlier, before, after, later, time, runtime);
        }
        return new Vec3(from.x + (to.x - from.x) * part, from.y + (to.y - from.y) * part, from.z + (to.z - from.z) * part);
    }

    private int firstAfter(double time) {
        int low = 0, high = times.length;
        while (low < high) {
            int middle = (low + high) >>> 1;
            if (times[middle] > time) high = middle;
            else low = middle + 1;
        }
        return low;
    }

    /** InterpolationMathKt.catmullromLerp for all three directions at once, or null if a formula has to be asked. */
    private static Vec3 soft(BedrockAnimationKeyFrame earlier, BedrockAnimationKeyFrame before,
            BedrockAnimationKeyFrame after, BedrockAnimationKeyFrame later, double part) {
        var b = number(before.getPost());
        var c = number(after.getPre());
        if (b == null || c == null) return null;
        var a = earlier == null ? null : number(earlier.getPost());
        var d = later == null ? null : number(later.getPre());
        if (a == null && earlier != null || d == null && later != null) return null;

        var points = new Vec3[4];
        int count = 0;
        if (a != null) points[count++] = a;
        points[count++] = b;
        points[count++] = c;
        if (d != null) points[count++] = d;
        // Dividing and multiplying again looks useless, but it rounds the way Cobblemon does.
        double place = (count - 1) * ((part + (a != null ? 1 : 0)) / (count - 1));
        int point = (int) Math.floor(place);
        double t = place - point;
        var p0 = points[point == 0 ? point : point - 1];
        var p1 = points[point];
        var p2 = points[point > count - 2 ? count - 1 : point + 1];
        var p3 = points[point > count - 3 ? count - 1 : point + 2];
        return new Vec3(soft(t, p0.x, p1.x, p2.x, p3.x), soft(t, p0.y, p1.y, p2.y, p3.y), soft(t, p0.z, p1.z, p2.z, p3.z));
    }

    private static double soft(double t, double p0, double p1, double p2, double p3) {
        double start = (p2 - p0) * 0.5, end = (p3 - p1) * 0.5, t2 = t * t, t3 = t * t2;
        return (2 * p1 - 2 * p2 + start + end) * t3 + (-3 * p1 + 3 * p2 - 2 * start - end) * t2 + start * t + p1;
    }

    private static Vec3 number(MolangBoneValue movement) {
        return ((PlainNumbers) (Object) movement).nimmerland$numbers();
    }
}
