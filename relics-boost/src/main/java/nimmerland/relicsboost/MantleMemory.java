package nimmerland.relicsboost;

/** Added to every living creature: its tick count when Relics last found no Glitchy Mantle on it. */
public interface MantleMemory {
    int nimmerland$noMantleTick();

    void nimmerland$setNoMantleTick(int tick);
}
