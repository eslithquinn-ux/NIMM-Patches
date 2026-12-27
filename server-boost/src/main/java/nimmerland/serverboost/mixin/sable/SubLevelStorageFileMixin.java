package nimmerland.serverboost.mixin.sable;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import java.nio.ByteBuffer;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(targets = "dev.ryanhcode.sable.sublevel.storage.region.SubLevelStorageFile", remap = false)
abstract class SubLevelStorageFileMixin {
    /** For each place in this file, the fingerprint of the bytes that were written there last. */
    @Unique private final Map<Integer, byte[]> nimmerland$written = new HashMap<>();
    @Unique private boolean nimmerland$changed;

    // Sable writes every flying build at every autosave, and each time it waits twice for the disk. One that just
    // stands there gives the same bytes again, so there is nothing to write.
    @WrapMethod(method = "write(ILjava/nio/ByteBuffer;)V")
    private void nimmerland$onlyIfChanged(int index, ByteBuffer bytes, Operation<Void> write) {
        var print = nimmerland$print(bytes);
        if (Arrays.equals(print, nimmerland$written.get(index))) return;
        // If the disk fails in between, nobody knows what is there.
        nimmerland$written.remove(index);
        write.call(index, bytes);
        nimmerland$written.put(index, print);
    }

    @Inject(method = "clear", at = @At("HEAD"))
    private void nimmerland$isCleared(int index, CallbackInfo info) {
        nimmerland$written.remove(index);
    }

    // Every change of the file ends with its header.
    @Inject(method = "writeHeader", at = @At("HEAD"))
    private void nimmerland$isChanged(CallbackInfo info) {
        nimmerland$changed = true;
    }

    @WrapMethod(method = "flush")
    private void nimmerland$onlyAfterChanges(Operation<Void> flush) {
        if (!nimmerland$changed) return;
        flush.call();
        nimmerland$changed = false;
    }

    @Unique
    private static byte[] nimmerland$print(ByteBuffer bytes) {
        try {
            var sha = MessageDigest.getInstance("SHA-256");
            sha.update(bytes.duplicate());
            return sha.digest();
        } catch (NoSuchAlgorithmException e) {
            throw new AssertionError("Every Java has SHA-256", e);
        }
    }
}
