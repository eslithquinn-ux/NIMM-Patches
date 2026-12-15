package dev.nimm.purge.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import dev.nimm.purge.Purge;
import net.minecraft.server.Main;
import net.minecraft.world.level.storage.LevelStorageSource.LevelStorageAccess;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(Main.class)
abstract class ServerMainMixin {
    // Main has selected the actual world (including --world/--universe), validated links and
    // acquired session.lock. Even level.dat has not been read yet. ServerAboutToStart is too late.
    @ModifyExpressionValue(method = "main", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/level/storage/LevelStorageSource;validateAndCreateAccess(Ljava/lang/String;)Lnet/minecraft/world/level/storage/LevelStorageSource$LevelStorageAccess;"),
        require = 1, allow = 1)
    private static LevelStorageAccess chestdnaPurge$beforeWorldRead(LevelStorageAccess access) {
        return Purge.beforeWorldRead(access);
    }
}
