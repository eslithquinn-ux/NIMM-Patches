package nimmerland.welcomeback;

import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.TitleScreen;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Asks once, at the first start of a new game folder. In a folder that was played before, it does nothing at all. */
@Mod(value = "nimmerland_welcome_back", dist = Dist.CLIENT)
public final class WelcomeBack {
    static final Logger LOG = LoggerFactory.getLogger("Nimmerland Welcome Back");
    static final Path GAME = FMLPaths.GAMEDIR.get();
    private CompletableFuture<List<MoveIn.Old>> search;

    public WelcomeBack() {
        if (!MoveIn.isNew(GAME)) return;
        search = CompletableFuture.supplyAsync(() -> MoveIn.find(GAME, System.getenv(), Path.of(System.getProperty("user.home"))), Util.ioPool());
        NeoForge.EVENT_BUS.register(this);
    }

    @SubscribeEvent
    public void tick(ClientTickEvent.Post event) {
        Minecraft game = Minecraft.getInstance();
        if (game.level != null) {
            NeoForge.EVENT_BUS.unregister(this);
            return;
        }
        if (!search.isDone() || game.getOverlay() != null || !(game.screen instanceof TitleScreen)) return;
        NeoForge.EVENT_BUS.unregister(this);
        List<MoveIn.Old> found = search.exceptionally(e -> {
            LOG.warn("Could not look for an older Nimmerland", e);
            return List.of();
        }).join();
        LOG.info("Older Nimmerland folders: {}", found.size());
        if (!found.isEmpty()) game.setScreen(new WelcomeScreen(game.screen, found));
    }
}
