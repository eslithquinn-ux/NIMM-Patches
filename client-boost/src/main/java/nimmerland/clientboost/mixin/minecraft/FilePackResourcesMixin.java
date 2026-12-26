package nimmerland.clientboost.mixin.minecraft;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import java.util.Enumeration;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import net.minecraft.server.packs.FilePackResources;
import net.minecraft.server.packs.PackResources;
import net.minecraft.server.packs.PackType;
import nimmerland.clientboost.minecraft.ZipIndex;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(FilePackResources.class)
abstract class FilePackResourcesMixin {
    @Shadow
    protected abstract String addPrefix(String path);

    // Minecraft goes through all files of a zipped pack for every folder that is asked for. The index hands over
    // only the files of this folder, in the same order, and Minecraft still checks each of them itself.
    // FancyMenu 3.9.14 makes an empty path mean the whole namespace, so there Minecraft gets all files as before.
    @WrapOperation(method = "listResources", at = @At(value = "INVOKE",
            target = "Ljava/util/zip/ZipFile;entries()Ljava/util/Enumeration;"), require = 1, allow = 1)
    private Enumeration<? extends ZipEntry> nimmerland$onlyThisFolder(ZipFile zip,
            Operation<Enumeration<? extends ZipEntry>> all, PackType type, String namespace, String path,
            PackResources.ResourceOutput output) {
        if (path.isEmpty()) return all.call(zip);
        return ZipIndex.filesIn(zip, addPrefix(type.getDirectory() + "/" + namespace + "/") + path + "/");
    }
}
