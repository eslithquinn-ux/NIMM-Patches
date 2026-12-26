package nimmerland.clientboost.mixin.voxy;

import net.minecraft.client.renderer.texture.SpriteLoader;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.InventoryMenu;
import nimmerland.clientboost.voxy.BlockAtlasCopy;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(TextureAtlas.class)
abstract class TextureAtlasMixin {
    @Shadow @Final private ResourceLocation location;

    // Every new block atlas comes through here, at the start and at each resource reload. Animated textures also
    // change in between, but Voxy never follows them: it draws from whatever frame is in its copy.
    @Inject(method = "upload", at = @At("HEAD"), require = 1, allow = 1)
    private void nimmerland$forgetCopy(SpriteLoader.Preparations preparations, CallbackInfo callback) {
        if (location.equals(InventoryMenu.BLOCK_ATLAS)) BlockAtlasCopy.forget();
    }
}
