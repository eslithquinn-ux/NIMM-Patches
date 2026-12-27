package nimmerland.clientboost.cobblemon;

import com.bedrockk.molang.Expression;
import com.cobblemon.mod.common.client.render.models.blockbench.bedrock.animation.MolangBoneValue;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;

/**
 * Cobblemon's animation files hold a formula for x, y and z of every movement. Most of them are plain numbers that
 * occur again and again. Neither Cobblemon 1.8.4 nor the formula library in it changes a formula or a movement after
 * it has been parsed, so equal ones can be one and the same object. The lists of what is known only exist while the
 * files are read, on several threads if need be.
 */
public final class SharedFormulas {
    private static volatile SharedFormulas current;

    private final Map<String, Expression> formulas = new ConcurrentHashMap<>();
    private final Map<Parts, MolangBoneValue> movements = new ConcurrentHashMap<>();

    /** Everything that makes a movement. The formulas are compared by identity, because equal ones are shared. */
    private record Parts(Expression x, Expression y, Expression z, int yMul) {
        @Override
        public boolean equals(Object other) {
            return other instanceof Parts parts
                    && x == parts.x && y == parts.y && z == parts.z && yMul == parts.yMul;
        }

        @Override
        public int hashCode() {
            int hash = System.identityHashCode(x);
            hash = 31 * hash + System.identityHashCode(y);
            hash = 31 * hash + System.identityHashCode(z);
            return 31 * hash + yMul;
        }
    }

    public static void start() {
        current = new SharedFormulas();
    }

    public static void stop() {
        current = null;
    }

    /** Parses only a text that is new. Most texts are not, and get() answers those without a lock. */
    public static Expression formula(String text, Supplier<Expression> parse) {
        var known = current;
        if (known == null) return parse.get();
        var formula = known.formulas.get(text);
        return formula != null ? formula : known.formulas.computeIfAbsent(text, key -> parse.get());
    }

    public static MolangBoneValue movement(MolangBoneValue parsed) {
        var known = current;
        if (known == null) return parsed;
        var parts = new Parts(parsed.getX(), parsed.getY(), parsed.getZ(), parsed.getYMul());
        var movement = known.movements.get(parts);
        return movement != null ? movement : known.movements.computeIfAbsent(parts, key -> parsed);
    }

    private SharedFormulas() { }
}
