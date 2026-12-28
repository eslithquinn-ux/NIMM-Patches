package nimmerland.serverboost.mixin.autosave;

import java.util.Map;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.advancements.AdvancementProgress;
import net.minecraft.server.PlayerAdvancements;
import net.minecraft.server.level.ServerPlayer;
import nimmerland.serverboost.autosave.Progress;
import nimmerland.serverboost.autosave.SpreadSave;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PlayerAdvancements.class)
abstract class PlayerAdvancementsMixin {
    @Shadow @Final private Map<AdvancementHolder, AdvancementProgress> progress;
    @Shadow private ServerPlayer player;
    /** What is in the file, if it was written since the player joined. */
    @Unique private long nimmerland$inFile;
    @Unique private boolean nimmerland$written;

    // With many mods this file holds thousands of recipes and rarely changes, but every autosave made it anew.
    @Inject(method = "save", at = @At("HEAD"), cancellable = true)
    private void nimmerland$onlyIfChanged(CallbackInfo info) {
        long now = Progress.print(progress);
        if (nimmerland$written && now == nimmerland$inFile && SpreadSave.isSaving(player)) {
            info.cancel();
            return;
        }
        nimmerland$inFile = now;
        nimmerland$written = false;
    }

    @Inject(method = "save", at = @At(value = "INVOKE", target = "Lcom/google/gson/Gson;toJson(Lcom/google/gson/JsonElement;Lcom/google/gson/stream/JsonWriter;)V", shift = At.Shift.AFTER))
    private void nimmerland$isWritten(CallbackInfo info) {
        nimmerland$written = true;
    }

    // The end of the file is written after that, so it can still fail.
    @Inject(method = "save", at = @At(value = "INVOKE", target = "Lorg/slf4j/Logger;error(Ljava/lang/String;Ljava/lang/Object;Ljava/lang/Object;)V"))
    private void nimmerland$isNotWritten(CallbackInfo info) {
        nimmerland$written = false;
    }
}
