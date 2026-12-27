package nimmerland.serverboost.mixin.autosave;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalRef;
import java.nio.file.Path;
import java.nio.file.attribute.FileAttribute;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.storage.PlayerDataStorage;
import nimmerland.serverboost.autosave.PlayerFiles;
import nimmerland.serverboost.autosave.SpreadSave;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PlayerDataStorage.class)
abstract class PlayerDataStorageMixin {
    @Inject(method = "save", at = @At("HEAD"))
    private void nimmerland$newerState(Player player, CallbackInfo info) {
        PlayerFiles.outdated(player.getUUID());
    }

    @WrapOperation(method = "save", at = @At(value = "INVOKE", target = "Ljava/nio/file/Files;createTempFile(Ljava/nio/file/Path;Ljava/lang/String;Ljava/lang/String;[Ljava/nio/file/attribute/FileAttribute;)Ljava/nio/file/Path;"))
    private Path nimmerland$noFileYet(Path folder, String start, String end, FileAttribute<?>[] attributes, Operation<Path> create, @Local(argsOnly = true) Player player) {
        return SpreadSave.isSaving(player) ? folder : create.call(folder, start, end, attributes);
    }

    @WrapOperation(method = "save", at = @At(value = "INVOKE", target = "Lnet/minecraft/nbt/NbtIo;writeCompressed(Lnet/minecraft/nbt/CompoundTag;Ljava/nio/file/Path;)V"))
    private void nimmerland$keepData(CompoundTag tag, Path fresh, Operation<Void> write, @Local(argsOnly = true) Player player, @Share("data") LocalRef<CompoundTag> data) {
        // Some mods put a tag in here that they go on using, so the other thread gets a copy.
        if (SpreadSave.isSaving(player)) data.set(tag.copy());
        else write.call(tag, fresh);
    }

    @WrapOperation(method = "save", at = @At(value = "INVOKE", target = "Lnet/minecraft/Util;safeReplaceFile(Ljava/nio/file/Path;Ljava/nio/file/Path;Ljava/nio/file/Path;)V"))
    private void nimmerland$writeBeside(Path file, Path fresh, Path old, Operation<Void> replace, @Local(argsOnly = true) Player player, @Share("data") LocalRef<CompoundTag> data) {
        if (data.get() != null) PlayerFiles.write(player.getUUID(), data.get(), file, old);
        else replace.call(file, fresh, old);
    }
}
