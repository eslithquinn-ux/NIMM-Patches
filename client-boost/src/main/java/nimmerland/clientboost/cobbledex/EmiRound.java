package nimmerland.clientboost.cobbledex;

import java.util.concurrent.atomic.AtomicReference;

/**
 * What EMI gets from CobbleDex in the round of loading that is running. EMI loads on a thread of its own, which
 * ends after the last round. In every round it calls CobbleDex twice: at the beginning, and later for the pages.
 */
public final class EmiRound {
    /** EMI has yet to come for the pages. They will be made from the newest data. */
    private static final long TO_COME = Long.MIN_VALUE;
    /** EMI has come for the pages, but what it got is of no use. */
    private static final long NOTHING = Long.MIN_VALUE + 1;

    /** @param version of the data that the pages were made from, or one of the values above */
    private record State(Thread thread, long version) { }

    private static final AtomicReference<State> STATE = new AtomicReference<>(new State(null, TO_COME));

    /** Runs on EMI's thread. */
    public static void begins() {
        STATE.set(new State(Thread.currentThread(), TO_COME));
    }

    /** Runs on EMI's thread. The version is the number that CobbleDex gives to every new state of its data. */
    public static void getsPages(long version) {
        STATE.set(new State(Thread.currentThread(), version));
    }

    /** Runs on EMI's thread. */
    public static void getsNothing() {
        STATE.set(new State(Thread.currentThread(), NOTHING));
    }

    /** The window has another height now. Pages that EMI already has do not fit any more. */
    public static void heightChanged() {
        STATE.updateAndGet(state -> state.version == TO_COME ? state : new State(state.thread, NOTHING));
    }

    /**
     * Whether CobbleDex has to ask EMI for another round, so that EMI gets this version of the data. The answer
     * true counts as a request. One is enough while EMI's thread is running. Should the thread end without another
     * round, the next call asks for one again.
     */
    public static boolean needsRequest(long version) {
        var state = STATE.get();
        var isRunning = state.thread != null && state.thread.isAlive();
        if (isRunning && (state.version == TO_COME || state.version == version)) return false;
        STATE.updateAndGet(now -> new State(now.thread, TO_COME));
        return true;
    }

    private EmiRound() { }
}
