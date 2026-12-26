package nimmerland.clientboost.mixin.cobbledex;

import com.cobbledex.CobbleDexDataQueries;
import com.cobbledex.CobbleDexDataSnapshot;
import com.cobbledex.PokemonSpriteAtlas;
import com.cobbledex.SpawnDataIndex;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import java.lang.ref.WeakReference;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicBoolean;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = PokemonSpriteAtlas.class, remap = false)
abstract class PokemonSpriteAtlasKeysMixin {
    @Shadow @Final private static AtomicBoolean ensureAttempted;

    /** The keys of all pictures, and the data they come from. Only the main thread uses these two fields. */
    @Unique private static CompletableFuture<List<PokemonSpriteAtlas.ResolvedSpriteKey>> nimmerland$keys;
    @Unique private static WeakReference<CobbleDexDataSnapshot> nimmerland$keysFrom;

    @Shadow protected abstract List<PokemonSpriteAtlas.ResolvedSpriteKey> collectSpriteKeys();

    // Once in every world, CobbleDex 2.32.18 checks whether it has a picture of each Pokemon. Collecting their keys
    // for that stops the game for a moment. CobbleDex calls this method every second until the check is done, so
    // the check can wait until the keys are collected in the background.
    @Inject(method = "ensureAtlas", at = @At("HEAD"), cancellable = true, require = 1, allow = 1)
    private void nimmerland$waitForKeys(CallbackInfo callback) {
        if (ensureAttempted.get() || Minecraft.getInstance().getOverlay() != null) return;
        var data = SpawnDataIndex.INSTANCE.currentSnapshot();
        if (nimmerland$keys == null || nimmerland$keys.isDone() && !nimmerland$keysFrom.refersTo(data)) {
            nimmerland$keysFrom = new WeakReference<>(data);
            nimmerland$keys = CompletableFuture.supplyAsync(() -> collectSpriteKeys(), Util.backgroundExecutor());
        }
        if (!nimmerland$keys.isDone()) callback.cancel();
    }

    // CobbleDex replaces its data as a whole. As long as it is the same, the keys are what this method would find.
    // If they are not, or if the background has failed, CobbleDex collects them itself as before.
    @Inject(method = "collectSpriteKeys", at = @At("HEAD"), cancellable = true, require = 1, allow = 1)
    private void nimmerland$useCollectedKeys(
            CallbackInfoReturnable<List<PokemonSpriteAtlas.ResolvedSpriteKey>> callback) {
        if (!Minecraft.getInstance().isSameThread() || nimmerland$keys == null) return;
        if (!nimmerland$keys.isDone() || nimmerland$keys.isCompletedExceptionally()) return;
        if (nimmerland$keysFrom.refersTo(SpawnDataIndex.INSTANCE.currentSnapshot())) {
            callback.setReturnValue(nimmerland$keys.join());
        }
    }

    // These queries remember their answers in maps that are not made for two threads. The background gets its own.
    @WrapOperation(method = "collectSpriteKeys", at = @At(value = "INVOKE",
            target = "Lcom/cobbledex/SpawnDataIndex;currentQueries()Lcom/cobbledex/CobbleDexDataQueries;"),
            require = 1, allow = 1)
    private CobbleDexDataQueries nimmerland$ownQueries(SpawnDataIndex index, Operation<CobbleDexDataQueries> original) {
        if (Minecraft.getInstance().isSameThread()) return original.call(index);
        return new CobbleDexDataQueries(index.currentSnapshot());
    }
}
