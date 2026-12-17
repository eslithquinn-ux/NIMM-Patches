package nimmerland.guard;

import io.wispforest.accessories.menu.variants.AccessoriesMenuBase;
import io.wispforest.accessories.networking.AccessoriesNetworking;
import io.wispforest.accessories.networking.client.SyncEntireContainer;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

@Mod("nimmerland_accessories_guard")
public final class AccessoriesGuard {
    // Only touched on the server thread. No player, connection or item references in values.
    private static final Map<ServerPlayer, Window> WINDOWS = new WeakHashMap<>();

    public AccessoriesGuard() {
        NeoForge.EVENT_BUS.addListener(AccessoriesGuard::registerCommands);
    }

    private static void registerCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("accessoriesguard")
                .then(Commands.literal("resync").executes(context -> {
                    var source = context.getSource();
                    return recover(source, source.getPlayerOrException());
                })));
    }

    public static void beforeOpen(ServerPlayer player, int slots) {
        if (!available(player)) return;
        Window window = WINDOWS.computeIfAbsent(player, ignored -> new Window());
        int now = player.serverLevel().getServer().getTickCount();
        if (!window.ready(now, player.level().dimension(), slots, false)) return;
        window.send(player, now, slots, false);
    }

    private static int recover(CommandSourceStack source, ServerPlayer player) {
        if (!available(player)) return fail(source, "Wait until you are back in the world.");
        var open = player.containerMenu;
        if (open != player.inventoryMenu && (!(open instanceof AccessoriesMenuBase menu)
                || menu.owner() != player || (menu.targetEntity() != null && menu.targetEntity() != player))) {
            return fail(source, "Close your other menu first.");
        }
        if (!open.getCarried().isEmpty() || !player.inventoryMenu.getCarried().isEmpty()) {
            return fail(source, "Put down the item on your cursor first.");
        }
        Window window = WINDOWS.computeIfAbsent(player, ignored -> new Window());
        int now = player.serverLevel().getServer().getTickCount();
        if (!window.ready(now, player.level().dimension(), -1, true)) {
            return fail(source, "Please wait a few seconds before resyncing again.");
        }
        // An invalid screen can leave a server menu behind. Native close handles
        // the crafting grid and normal close events. Never move a stack ourselves.
        if (open != player.inventoryMenu) player.closeContainer();
        if (player.containerMenu != player.inventoryMenu || !available(player)) {
            return fail(source, "Close the current menu and try again.");
        }
        if (!window.send(player, now, -1, true)) {
            return fail(source, "Accessories sync unavailable. Ask an admin to check the server log.");
        }
        source.sendSuccess(() -> Component.literal("Accessories data sent. Reopen your Accessories screen."), false);
        return 1;
    }

    private static boolean available(ServerPlayer player) {
        return player.connection != null && player.serverLevel().getServer().isSameThread()
                && !player.isRemoved() && player.isAlive() && !player.isChangingDimension();
    }

    private static int fail(CommandSourceStack source, String reason) {
        source.sendFailure(Component.literal(reason));
        return 0;
    }

    private static final class Window {
        private ResourceKey<Level> dimension;
        private int lastTick;
        private int lastSlots;
        private Integer manualTick;
        private boolean sent;
        private boolean burstUsed;

        boolean ready(int now, ResourceKey<Level> level, int slots, boolean manual) {
            if (manual) return manualTick == null || now - manualTick >= 60;
            if (dimension != level) return true;
            // A real resize can reopen the menu in the same tick. Allow one
            // changed count per burst, never an unlimited variant-toggle loop.
            return now - lastTick >= 10 || (sent && !burstUsed && lastSlots >= 0 && lastSlots != slots);
        }

        boolean send(ServerPlayer player, int now, int slots, boolean manual) {
            burstUsed = manual || (dimension == player.level().dimension() && now - lastTick < 10);
            dimension = player.level().dimension();
            lastTick = now;
            lastSlots = slots;
            if (manual) manualTick = now;
            sent = false;
            try {
                SyncEntireContainer.syncTo(player, packet -> {
                    AccessoriesNetworking.sendToPlayer(player, packet);
                    sent = true;
                });
                if (!sent) System.getLogger("NimmerlandAccessoriesGuard").log(
                        System.Logger.Level.WARNING, "No Accessories capability for " + player.getUUID());
            } catch (RuntimeException error) {
                System.getLogger("NimmerlandAccessoriesGuard").log(System.Logger.Level.WARNING,
                        "Accessories sync failed for " + player.getUUID(), error);
            }
            return sent;
        }
    }
}
