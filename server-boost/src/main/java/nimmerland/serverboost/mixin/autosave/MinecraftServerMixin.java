package nimmerland.serverboost.mixin.autosave;

import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import java.util.function.BooleanSupplier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.ProgressListener;
import nimmerland.serverboost.autosave.SpreadSave;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(MinecraftServer.class)
abstract class MinecraftServerMixin {
    @Shadow private boolean isSaving;
    @Unique private SpreadSave nimmerland$autosave;

    // Only the autosave is spread. /save-all, backups and the end of the server save everything at once, as always.
    @WrapOperation(method = "tickServer", at = @At(value = "INVOKE", target = "Lnet/minecraft/server/MinecraftServer;saveEverything(ZZZ)Z"))
    private boolean nimmerland$startAutosave(MinecraftServer server, boolean quiet, boolean flush, boolean force, Operation<Boolean> atOnce) {
        // Is the last one still at work after all this time? Then this one goes Minecraft's way.
        if (nimmerland$autosave != null) return atOnce.call(server, quiet, flush, force);
        nimmerland$autosave = new SpreadSave(server);
        return true;
    }

    // Right behind the place where Minecraft saves, so the time still counts for the length of the tick.
    @Inject(method = "tickServer", at = @At(value = "INVOKE_STRING", target = "Lnet/minecraft/util/profiling/ProfilerFiller;push(Ljava/lang/String;)V", args = "ldc=tallying"))
    private void nimmerland$goOn(BooleanSupplier hasTime, CallbackInfo info) {
        if (nimmerland$autosave == null) return;
        isSaving = true;
        try {
            if (nimmerland$autosave.goOn()) nimmerland$autosave = null;
        } finally {
            isSaving = false;
        }
    }

    // This saves what the autosave has not done yet too.
    @Inject(method = "saveEverything", at = @At("HEAD"))
    private void nimmerland$nothingLeft(boolean quiet, boolean flush, boolean force, CallbackInfoReturnable<Boolean> info) {
        nimmerland$autosave = null;
    }

    @WrapWithCondition(method = "saveAllChunks", at = @At(value = "INVOKE", target = "Lnet/minecraft/server/level/ServerLevel;save(Lnet/minecraft/util/ProgressListener;ZZ)V"))
    private boolean nimmerland$unlessDone(ServerLevel level, ProgressListener progress, boolean flush, boolean skip) {
        return !SpreadSave.onlyTheRest();
    }
}
