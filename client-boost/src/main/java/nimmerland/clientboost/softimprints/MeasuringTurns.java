package nimmerland.clientboost.softimprints;

/** Added to the part of Soft Imprints that decides in which frames the feet of a creature are measured. */
public interface MeasuringTurns {
    /** Whether Soft Imprints would measure this creature if it was drawn now. */
    boolean nimmerland$isDue(int creature, long frame);

    /** Has to be called when a creature is measured in the air. */
    void nimmerland$measuredInAir(int creature);
}
