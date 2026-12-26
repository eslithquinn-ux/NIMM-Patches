package nimmerland.clientboost.mixin.cobblemon;

import com.bedrockk.molang.MoLang;
import com.cobblemon.mod.common.client.render.models.blockbench.bedrock.animation.BedrockAnimationGroup;
import com.cobblemon.mod.common.client.render.models.blockbench.bedrock.animation.BedrockAnimationRepository;
import com.google.common.util.concurrent.Uninterruptibles;
import com.google.gson.Gson;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import java.io.IOException;
import java.io.InputStream;
import java.io.Reader;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.FutureTask;
import net.minecraft.Util;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = BedrockAnimationRepository.class, remap = false)
abstract class BedrockAnimationRepositoryMixin {
    @Shadow @Final private static Gson gson;

    /** The files that Cobblemon has not asked for yet. Only the thread that loads the animations uses this map. */
    @Unique private final Map<Resource, FutureTask<BedrockAnimationGroup>> nimmerland$reading = new IdentityHashMap<>();

    // Cobblemon 1.8.4 reads and parses its animation files one after the other. Here the background threads do that
    // for all files of a folder. Cobblemon's own loop still takes the results in its own order, checks them, gives
    // them their names and reports broken files. Only the parser's extra line with the texts of a wrong formula comes
    // from a background thread, so it can stand further up in the log.
    @ModifyExpressionValue(method = "loadAnimations", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/server/packs/resources/ResourceManager;"
                    + "listResources(Ljava/lang/String;Ljava/util/function/Predicate;)Ljava/util/Map;"),
            require = 1, allow = 1)
    private Map<ResourceLocation, Resource> nimmerland$startReading(Map<ResourceLocation, Resource> files) {
        // All formulas of the library share one ordinary map, Expression.attributes. Each new formula only replaces
        // the value of its single entry, which is safe. The first formula of all adds that entry, so it is made here.
        MoLang.parse("1");
        for (var file : files.values()) {
            var reading = new FutureTask<>(() -> nimmerland$read(file));
            nimmerland$reading.put(file, reading);
            Util.backgroundExecutor().execute(reading);
        }
        return files;
    }

    @Unique
    private static BedrockAnimationGroup nimmerland$read(Resource file) throws IOException {
        try (var text = file.openAsReader()) {
            return gson.fromJson(text, BedrockAnimationGroup.class);
        }
    }

    @WrapOperation(method = "loadAnimations", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/server/packs/resources/Resource;open()Ljava/io/InputStream;"),
            require = 1, allow = 1)
    private InputStream nimmerland$doNotOpenTwice(Resource file, Operation<InputStream> open) {
        return nimmerland$reading.containsKey(file) ? InputStream.nullInputStream() : open.call(file);
    }

    // run() does nothing if another thread has begun with the file. So this thread helps instead of waiting for a
    // file that nobody reads yet. An error is thrown here as it is, for Cobblemon's own error handling.
    @WrapOperation(method = "loadAnimations", at = @At(value = "INVOKE",
            target = "Lcom/google/gson/Gson;fromJson(Ljava/io/Reader;Ljava/lang/Class;)Ljava/lang/Object;"),
            require = 1, allow = 1)
    private Object nimmerland$takeResult(Gson parser, Reader text, Class<?> type, Operation<Object> parse,
            @Local Resource file) throws Throwable {
        var reading = nimmerland$reading.remove(file);
        if (reading == null) return parse.call(parser, text, type);
        reading.run();
        try {
            return Uninterruptibles.getUninterruptibly(reading);
        } catch (ExecutionException e) {
            throw e.getCause();
        }
    }

    // Cobblemon goes on after a broken file, but not after a serious error such as too little memory.
    @WrapMethod(method = "loadAnimations", require = 1, allow = 1)
    private void nimmerland$leaveNothingBehind(ResourceManager resources, List<String> folders, Operation<Void> load) {
        try {
            load.call(resources, folders);
        } finally {
            nimmerland$reading.values().forEach(reading -> reading.cancel(false));
            nimmerland$reading.clear();
        }
    }
}
