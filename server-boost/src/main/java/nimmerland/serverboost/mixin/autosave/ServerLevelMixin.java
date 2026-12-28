package nimmerland.serverboost.mixin.autosave;

import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.entity.PersistentEntitySectionManager;
import net.minecraft.world.level.storage.DimensionDataStorage;
import nimmerland.serverboost.autosave.SpreadSave;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ServerLevel.class)
abstract class ServerLevelMixin {
    @WrapWithCondition(method = "saveLevelData", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/storage/DimensionDataStorage;save()V"))
    private boolean nimmerland$dataLater(DimensionDataStorage data) {
        return !SpreadSave.takes((ServerLevel) (Object) this, data);
    }

    @WrapWithCondition(method = "save", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/entity/PersistentEntitySectionManager;autoSave()V"))
    private boolean nimmerland$entitiesLater(PersistentEntitySectionManager<Entity> entities) {
        return !SpreadSave.takes((ServerLevel) (Object) this, entities);
    }
}
