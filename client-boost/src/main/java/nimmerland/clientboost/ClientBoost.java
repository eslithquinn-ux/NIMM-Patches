package nimmerland.clientboost;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.TagsUpdatedEvent;
import nimmerland.clientboost.farmersdelight.ToolItems;

/** The fixes themselves are mixins, chosen by {@link BoostPlugin}. */
@Mod(value = "nimmerland_client_boost", dist = Dist.CLIENT)
public final class ClientBoost {
    public ClientBoost() {
        // A server or data pack can change what an item is able to do.
        NeoForge.EVENT_BUS.addListener(TagsUpdatedEvent.class, event -> ToolItems.clear());
    }
}
