package nimmerland.guard;

import com.mojang.authlib.GameProfile;
import io.wispforest.accessories.impl.AccessoriesHolderImpl;
import io.netty.buffer.Unpooled;
import io.netty.channel.embedded.EmbeddedChannel;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.neoforged.neoforge.network.connection.ConnectionType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.portal.DimensionTransition;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.inventory.ChestMenu;
import io.wispforest.accessories.api.AccessoriesCapability;
import io.wispforest.accessories.menu.AccessoriesMenuVariant;
import io.wispforest.accessories.menu.variants.AccessoriesMenuBase;
import io.wispforest.accessories.networking.client.SyncEntireContainer;
import io.wispforest.accessories.networking.server.ScreenOpen;
import io.wispforest.owo.network.OwoNetChannel;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.network.protocol.common.ClientboundCustomPayloadPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.server.level.ClientInformation;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.network.payload.AdvancedOpenScreenPayload;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@GameTestHolder("minecraft")
@PrefixGameTestTemplate(false)
public class GuardGameTest {
    private static class Listener extends ServerGamePacketListenerImpl {
        final List<Object> events = new ArrayList<>();
        private static Connection local() {
            var connection = new Connection(PacketFlow.SERVERBOUND);
            new EmbeddedChannel(connection);
            return connection;
        }
        Listener(ServerPlayer player) {
            super(player.serverLevel().getServer(), local(),
                    player, CommonListenerCookie.createInitial(player.getGameProfile(), false));
        }
        @Override public void send(Packet<?> packet) {
            if (packet instanceof ClientboundCustomPayloadPacket p) {
                if (p.payload() instanceof OwoNetChannel.MessagePayload msg
                        && msg.message() instanceof SyncEntireContainer sync) events.add(sync);
                if (p.payload() instanceof AdvancedOpenScreenPayload open) events.add(open);
            }
        }
    }

    private static AccessoriesMenuBase construct(ServerPlayer player, AdvancedOpenScreenPayload open) {
        var buffer = new RegistryFriendlyByteBuf(Unpooled.wrappedBuffer(open.additionalData()),
                player.registryAccess(), ConnectionType.NEOFORGE);
        try {
            return (AccessoriesMenuBase) open.menuType().create(open.windowId(), player.getInventory(), buffer);
        } finally {
            buffer.release();
        }
    }

    private static void resync(ServerPlayer player) {
        player.serverLevel().getServer().getCommands().performPrefixedCommand(
                player.createCommandSourceStack().withPermission(0), "accessoriesguard resync");
    }

    @GameTest(template="bastion/mobs/empty",timeoutTicks=200)
    public static void verify(GameTestHelper h) {
        for (var variant : AccessoriesMenuVariant.values()) {
            var player = new ServerPlayer(h.getLevel().getServer(), h.getLevel(), new GameProfile(UUID.randomUUID(), "GuardTest"), ClientInformation.createDefault());
            var connection = new Listener(player);
            var cap = AccessoriesCapability.get(player);
            h.assertTrue(cap != null, "Missing Accessories capability");
            cap.getHolder().showUnusedSlots(true);
            var ring = cap.getContainers().get("ring");
            int initial = ring.getSize();
            var size = ResourceLocation.parse("guard_test:extra");
            var negative = ResourceLocation.parse("guard_test:negative");
            var bonus = new AttributeModifier(size, 2, AttributeModifier.Operation.ADD_VALUE);
            var equipped = new ItemStack(Items.DIAMOND);
            var cosmetic = new ItemStack(Items.EMERALD);
            for (int i = 0; i < 16; i++) {
                ring.addTransientModifier(bonus);
                h.assertTrue(ring.getSize() == initial + 2, "Expand");
                ring.getAccessories().setItem(initial, equipped);
                h.assertTrue(ring.getAccessories().removeItemNoUpdate(initial) == equipped, "Unequip");
                ring.removeModifier(size);
                h.assertTrue(ring.getSize() == initial, "Shrink");
            }
            ring.addPersistentModifier(bonus);
            ring.getAccessories().setItem(initial, equipped);
            ring.getCosmeticAccessories().setItem(initial, cosmetic);
            ring.addTransientModifier(new AttributeModifier(negative, -100, AttributeModifier.Operation.ADD_VALUE));
            h.assertTrue(ring.getSize() == initial + 2 && ring.hasModifier(negative), "Negative guard");
            // Ignore the independent initial capability setup packet sent by Accessories itself.
            connection.events.clear();
            ScreenOpen.handlePacket(ScreenOpen.of(false, variant), player);
            h.assertTrue(player.containerMenu instanceof AccessoriesMenuBase, "Menu missing");
            var menu = (AccessoriesMenuBase) player.containerMenu;
            System.out.println("ORDER " + connection.events.stream().map(o -> o.getClass().getSimpleName()).toList());
            h.assertTrue(connection.events.size() == 2 && connection.events.getFirst() instanceof SyncEntireContainer
                    && connection.events.getLast() instanceof AdvancedOpenScreenPayload, "Wrong packet order");
            h.assertTrue(!menu.isSyncedWithServer(menu.slotAmountAdded()+1).isValidMenu(), "Invalid accepted");
            h.assertTrue(menu.isSyncedWithServer(menu.slotAmountAdded()).isValidMenu(), "Valid rejected");
            var snapshot = (SyncEntireContainer) connection.events.getFirst();
            h.assertTrue(snapshot.entityId() == player.getId(), "Incorrect recipient");
            h.assertTrue(snapshot.containerMap().compoundTag().getCompound("accessories_containers")
                    .getCompound("ring").getInt("current_size") == initial + 2, "Wrong retained size");
            // Exercise the real menu factories and holder read path on a separate server-side mirror.
            var mirror = new ServerPlayer(h.getLevel().getServer(), h.getLevel(),
                    new GameProfile(UUID.randomUUID(), "GuardMirror"), ClientInformation.createDefault());
            new Listener(mirror);
            var mirrorCap = AccessoriesCapability.get(mirror);
            var holder = (AccessoriesHolderImpl) mirrorCap.getHolder();
            holder.showUnusedSlots(true);
            int count = menu.slotAmountAdded();
            var payload = (AdvancedOpenScreenPayload) connection.events.getLast();
            h.assertTrue(payload.menuType() == variant.supplier.get(), "Switched menu variant");
            h.assertTrue(!construct(mirror, payload).isValidMenu(), "Stale mirror accepted");
            holder.read(snapshot.containerMap(), io.wispforest.endec.SerializationContext.empty());
            holder.init(mirrorCap);
            h.assertTrue(construct(mirror, payload).isValidMenu(), "Mirror failed to recover");
            connection.events.clear();
            for (int i = 0; i < 8; i++) ScreenOpen.handlePacket(ScreenOpen.of(false, variant), player);
            h.assertTrue(connection.events.size() == 8
                    && connection.events.stream().allMatch(AdvancedOpenScreenPayload.class::isInstance), "Open spam");
            connection.events.clear();
            var growth = ResourceLocation.parse("guard_test:growth");
            ring.removeModifier(negative);
            ring.addTransientModifier(new AttributeModifier(growth, 1, AttributeModifier.Operation.ADD_VALUE));
            ScreenOpen.handlePacket(ScreenOpen.of(false, variant), player);
            h.assertTrue(connection.events.size() == 2 && connection.events.getFirst() instanceof SyncEntireContainer
                    && ((AccessoriesMenuBase) player.containerMenu).slotAmountAdded() == count + 2, "Rapid resize missed");
            ring.removeModifier(growth);
            h.assertTrue(ring.getSize() == initial + 2, "Failed to shrink again");
            ring.addTransientModifier(new AttributeModifier(negative, -100, AttributeModifier.Operation.ADD_VALUE));
            connection.events.clear();
            for (int i = 0; i < 8; i++) {
                ScreenOpen.handlePacket(ScreenOpen.of(false, AccessoriesMenuVariant.values()[i % 2]), player);
            }
            h.assertTrue(connection.events.size() == 8
                    && connection.events.stream().allMatch(AdvancedOpenScreenPayload.class::isInstance), "Variant spam");
            connection.events.clear();
            var carried = new ItemStack(Items.GOLD_INGOT, 4);
            player.containerMenu.setCarried(carried);
            resync(player);
            h.assertTrue(connection.events.isEmpty() && player.containerMenu.getCarried() == carried, "Cursor changed");
            player.containerMenu.setCarried(ItemStack.EMPTY);
            resync(player);
            h.assertTrue(player.containerMenu == player.inventoryMenu && connection.events.size() == 1
                    && connection.events.getFirst() instanceof SyncEntireContainer, "Command recovery");
            resync(player);
            h.assertTrue(connection.events.size() == 1, "Command spam");
            ScreenOpen.handlePacket(ScreenOpen.of(false, variant), player);
            h.assertTrue(connection.events.size() == 2 && connection.events.getLast() instanceof AdvancedOpenScreenPayload,
                    "Duplicate after command");
            player.closeContainer();
            connection.events.clear();
            var nether = h.getLevel().getServer().getLevel(Level.NETHER);
            h.getLevel().addNewPlayer(player);
            player.changeDimension(new DimensionTransition(nether, new Vec3(4, 80, 4), Vec3.ZERO,
                    0, 0, DimensionTransition.DO_NOTHING));
            h.assertTrue(player.level() == nether, "Dimension change failed");
            player.hasChangedDimension();
            connection.events.clear();
            ScreenOpen.handlePacket(ScreenOpen.of(false, variant), player);
            h.assertTrue(connection.events.size() == 2 && connection.events.getFirst() instanceof SyncEntireContainer,
                    "Dimension suppressed");
            player.closeContainer();
            h.assertTrue(ring.getAccessories().getItem(initial) == equipped
                    && ring.getCosmeticAccessories().getItem(initial) == cosmetic
                    && ring.hasModifier(size) && ring.hasModifier(negative), "Item or modifier changed");
            ring.removeModifier(negative);
            h.assertTrue(ring.getSize() == initial + 2, "Failed to recover from negative modifier");
            nether.removePlayerImmediately(player, Entity.RemovalReason.DISCARDED);
            var listener = (Listener) mirror.connection;
            listener.events.clear();
            mirror.containerMenu = ChestMenu.threeRows(42, mirror.getInventory());
            var chest = mirror.containerMenu;
            resync(mirror);
            h.assertTrue(mirror.containerMenu == chest && listener.events.isEmpty(), "Affected another menu");
            mirror.closeContainer();
            ((EmbeddedChannel) connection.getConnection().channel()).finishAndReleaseAll();
            ((EmbeddedChannel) listener.getConnection().channel()).finishAndReleaseAll();
            System.out.println("PASSED " + variant + " slots " + count);
        }
        h.succeed();
    }
}
