package nimmerland.clientboost.cobblemon;

import net.minecraft.world.phys.Vec3;

/** A movement of Cobblemon. Most of them are three plain numbers and not formulas. */
public interface PlainNumbers {
    /** The three numbers, or null if one of them is a formula. */
    Vec3 nimmerland$numbers();
}
