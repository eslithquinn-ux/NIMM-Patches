package nimmerland.clientboost.voxy;

/** The size of Voxy's far terrain for cards of different sizes. */
public final class FarTerrainMemoryTest {
    public static void main(String[] args) {
        check(4096, 7000, 4096); // plenty of room: nothing changes
        check(4096, 5632, 4096);
        check(4096, 3500, 1964); // a card with 4 GB
        check(4096, 1800, 512);  // nearly full: never below Voxy's own least
        check(256, 1800, 256);   // never more than Voxy wanted
        check(4096, 0, 4096);    // the driver says nothing useful
        check(4096, -5, 4096);
        System.out.println("The far terrain leaves room for the game");
    }

    private static void check(long wanted, long free, long expected) {
        long mb = 1024 * 1024, got = FarTerrainMemory.limit(wanted * mb, free * mb) / mb;
        if (got != expected) throw new AssertionError(wanted + " MB with " + free + " MB free: " + got);
    }
}
