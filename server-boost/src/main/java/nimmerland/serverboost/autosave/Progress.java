package nimmerland.serverboost.autosave;

import java.util.Map;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.advancements.AdvancementProgress;
import nimmerland.serverboost.mixin.autosave.AdvancementProgressAccessor;

/** Tells whether the advancements of a player have changed, without making the whole file first. */
public final class Progress {
    /** A number for all that would be in the file. The order of the entries does not matter. */
    public static long print(Map<AdvancementHolder, AdvancementProgress> all) {
        long sum = 0;
        for (var entry : all.entrySet()) {
            long advancement = 0;
            for (var criterion : ((AdvancementProgressAccessor) entry.getValue()).nimmerland$criteria().entrySet()) {
                var since = criterion.getValue().getObtained();
                if (since == null) continue;
                if (advancement == 0) advancement = mix(entry.getKey().id().hashCode()) | 1;
                sum += mix(advancement + mix(criterion.getKey().hashCode()) * 31 + since.getEpochSecond());
            }
        }
        return sum;
    }

    /** The last steps of MurmurHash3: every bit of the input changes about half of the bits. */
    private static long mix(long value) {
        value = (value ^ value >>> 33) * 0xff51afd7ed558ccdL;
        value = (value ^ value >>> 33) * 0xc4ceb9fe1a85ec53L;
        return value ^ value >>> 33;
    }

    private Progress() { }
}
