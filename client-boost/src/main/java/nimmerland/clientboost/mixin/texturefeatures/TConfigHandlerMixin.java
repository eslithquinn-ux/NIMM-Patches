package nimmerland.clientboost.mixin.texturefeatures;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(targets = "traben.tconfig.TConfigHandler", remap = false)
abstract class TConfigHandlerMixin {
    @Shadow @Final private String configFileName;

    @Shadow
    public abstract String toJson();

    @Shadow
    public abstract void loadFromFile(boolean saveAfterLoad);

    // Entity Texture Features 7.2.6 writes a settings file each time it has read it, so at every start. Without a
    // folder it writes nothing, which is used here when the file already holds the same text. After writing, the
    // mod reads the file once more to get a fresh settings object. That part stays.
    @ModifyExpressionValue(method = "saveToFile", at = @At(value = "INVOKE",
            target = "Ltraben/entity_texture_features/ETF;getConfigDirectory()Ljava/nio/file/Path;"),
            require = 1, allow = 1)
    private Path nimmerland$skipSameText(Path folder) {
        if (folder == null) return null;
        try {
            if (!Files.readString(folder.resolve(configFileName)).equals(toJson())) return folder;
        } catch (IOException e) {
            return folder;
        }
        loadFromFile(false);
        return null;
    }
}
