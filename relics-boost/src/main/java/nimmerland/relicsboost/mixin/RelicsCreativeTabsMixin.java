package nimmerland.relicsboost.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.datafixers.util.Pair;
import it.hurts.sskirillss.relics.init.RelicsCreativeTabs;
import it.hurts.sskirillss.relics.items.misc.ICreativeTabContent;
import java.util.List;
import java.util.stream.Stream;
import net.minecraft.world.item.CreativeModeTab;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = RelicsCreativeTabs.class, remap = false)
abstract class RelicsCreativeTabsMixin {
    @Unique private static volatile Pair<CreativeModeTab.ItemDisplayParameters, List<?>> nimmerland$lastSearch;

    // Relics 0.12.13 goes through all items of the game for every creative tab, to find the few that it adds.
    // All tabs are filled with the same parameters object, so what was found for the first one serves the rest.
    // A new object means a new search, because joining another server can change the list of items.
    @WrapOperation(method = "fillCreativeTabs", at = @At(value = "INVOKE",
            target = "Ljava/util/stream/Stream;toList()Ljava/util/List;"), require = 1, allow = 1)
    private static List<?> nimmerland$searchOnce(Stream<?> items, Operation<List<?>> original,
            @Local(argsOnly = true) BuildCreativeModeTabContentsEvent event) {
        var search = nimmerland$lastSearch;
        if (search == null || search.getFirst() != event.getParameters()) {
            var found = original.call(items.filter(ICreativeTabContent.class::isInstance));
            search = Pair.of(event.getParameters(), found);
            nimmerland$lastSearch = search;
        }
        return search.getSecond();
    }
}
