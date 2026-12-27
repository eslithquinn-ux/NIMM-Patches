package nimmerland.clientboost.mixin.cobbledex;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import java.util.Collection;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.packs.PackSelectionScreen;
import nimmerland.clientboost.cobbledex.PokemonFiles;
import nimmerland.clientboost.cobbledex.QuietMoment;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * CobbleDex 2.32.18 keeps a sheet with a small picture of every Pokemon. In every world it checks once whether
 * pictures are missing. If so, it begins a job that draws them on the main thread, some in every tick, and stores
 * the sheet at the end. The sheet also holds a fingerprint of all mods and resource packs. With another fingerprint
 * all pictures are drawn again, and the game stutters until that is done. This mixin changes three things:
 * <ol>
 * <li>Only what can change the looks of a Pokemon goes into the fingerprint, see {@link PokemonFiles}. Adding,
 *     removing or updating such a mod still means that all pictures are drawn again. Other mods have no effect,
 *     unless they add a resource pack of their own to the list of packs.
 * <li>The check and the job wait for a {@link QuietMoment}. When the player turns or closes a screen, the job stops
 *     with the next tick. In the next quiet moment it goes on where it was.
 * <li>With these pauses, a job is more often unfinished when the player leaves the world or changes the resource
 *     packs. It then ends early. In another world with the same packs, the finished pictures are stored, and the
 *     next check begins a job for the rest. The old job must not go on there: a Pokemon that this world does not
 *     know would be noted down as one that cannot be drawn. With other packs the finished pictures are of no use.
 *     They are dropped, and the stored sheet stays as it was.
 * </ol>
 * {@link IconCaptureMixin} makes each single picture quicker.
 */
@Mixin(targets = "com.cobbledex.PokemonSpriteAtlas", remap = false)
abstract class PokemonSpriteAtlasIconsMixin {
    /** Whether the check has run. As long as it has not, CobbleDex tries again every second. */
    @Shadow @Final private static AtomicBoolean ensureAttempted;
    @Shadow private static volatile boolean buildInProgress;

    /** The fingerprint that the running job began with. Null if there is no job, or one that is not for the sheet. */
    @Unique private static String nimmerland$jobFingerprint;
    @Unique private static boolean nimmerland$jobIsFromOtherWorld;
    @Unique private static boolean nimmerland$jobEndsEarly;
    @Unique private static boolean nimmerland$packsAreBeingChosen;

    @Shadow protected abstract String installFingerprint();

    @ModifyExpressionValue(method = "installFingerprint", at = @At(value = "INVOKE",
            target = "Lcom/cobbledex/platform/PlatformHelper;getLoadedMods()Ljava/util/Map;"),
            require = 1, allow = 1)
    private Map<String, String> nimmerland$onlyModsForPokemon(Map<String, String> versions) {
        return PokemonFiles.modsAmong(versions);
    }

    @ModifyExpressionValue(method = "installFingerprint", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/server/packs/repository/PackRepository;getSelectedIds()Ljava/util/Collection;"),
            require = 1, allow = 1)
    private Collection<String> nimmerland$onlyPacksForPokemon(Collection<String> ids) {
        return PokemonFiles.packsAmong(ids);
    }

    // A click in the list of resource packs changes the selection at once, but the packs are only used after the
    // list is closed. A fingerprint made in between would be wrong. The list can also open other screens, so the
    // work waits until the player is back in the game or the chosen packs are being loaded.
    @Unique
    private static void nimmerland$watchPackList() {
        var minecraft = Minecraft.getInstance();
        if (minecraft.screen instanceof PackSelectionScreen) {
            nimmerland$packsAreBeingChosen = true;
        } else if (minecraft.screen == null || minecraft.getOverlay() != null) {
            nimmerland$packsAreBeingChosen = false;
        }
    }

    @Unique
    private static boolean nimmerland$mayWork() {
        return QuietMoment.isNow() && !nimmerland$packsAreBeingChosen;
    }

    // During another job, for example an export by command, the check would count as done without any effect.
    @WrapMethod(method = "ensureAtlas", require = 1, allow = 1)
    private void nimmerland$checkInQuietMoment(Operation<Void> original) {
        if (nimmerland$mayWork() && !buildInProgress && PokemonFiles.areModsKnown()) original.call();
    }

    @Inject(method = "startAtlasCapture", at = @At("TAIL"), require = 1, allow = 1)
    private void nimmerland$jobBegins(CallbackInfo callback) {
        nimmerland$jobFingerprint = installFingerprint();
        nimmerland$jobIsFromOtherWorld = false;
    }

    // CobbleDex calls this when the player joins or leaves a world.
    @Inject(method = "resetEnsureAttempt", at = @At("HEAD"), require = 1, allow = 1)
    private void nimmerland$worldChanges(CallbackInfo callback) {
        nimmerland$jobIsFromOtherWorld = true;
    }

    // Called in every tick, also without a job. After a job has ended early, the check has to look again.
    @WrapMethod(method = "continueCapture", require = 1, allow = 1)
    private void nimmerland$drawInQuietMoment(Operation<Void> original) {
        QuietMoment.tick();
        nimmerland$watchPackList();
        if (!nimmerland$mayWork()) return;
        nimmerland$jobEndsEarly = nimmerland$jobFingerprint != null
                && (nimmerland$jobIsFromOtherWorld || !nimmerland$hasSamePacks());
        original.call();
        if (buildInProgress) return;
        nimmerland$jobFingerprint = null;
        if (nimmerland$jobEndsEarly) ensureAttempted.set(false);
    }

    @Unique
    private boolean nimmerland$hasSamePacks() {
        return installFingerprint().equals(nimmerland$jobFingerprint);
    }

    // The job is at the end of its list then, so CobbleDex finishes it and cleans up as always.
    @ModifyExpressionValue(method = "continueCapture", at = @At(value = "INVOKE",
            target = "Lcom/cobbledex/PokemonSpriteAtlas$CaptureJob;getIndex()I"), require = 7, allow = 7)
    private int nimmerland$skipTheRest(int index) {
        return nimmerland$jobEndsEarly ? Integer.MAX_VALUE : index;
    }

    // The last step of a job. For the sheet, it stores the pictures under the fingerprint that the job began with.
    @WrapWithCondition(method = "continueCapture", at = @At(value = "INVOKE",
            target = "Lkotlin/jvm/functions/Function0;invoke()Ljava/lang/Object;"), require = 1, allow = 1)
    private boolean nimmerland$storeOnlyForSamePacks(@Coerce Object lastStep) {
        return nimmerland$jobFingerprint == null || nimmerland$hasSamePacks();
    }
}
