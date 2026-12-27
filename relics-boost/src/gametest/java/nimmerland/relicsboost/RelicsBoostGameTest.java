package nimmerland.relicsboost;

import com.mojang.authlib.GameProfile;
import it.hurts.sskirillss.relics.init.RelicsCreativeTabs;
import it.hurts.sskirillss.relics.init.RelicsItems;
import it.hurts.sskirillss.relics.items.misc.ICreativeTabContent;
import it.hurts.sskirillss.relics.items.relics.back.GlitchyMantleItem;
import it.hurts.sskirillss.relics.utils.RelicStacks;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.Connection;
import net.minecraft.network.PacketSendListener;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.level.ClientInformation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.type.capability.ICuriosItemHandler;

@GameTestHolder("minecraft")
@PrefixGameTestTemplate(false)
public class RelicsBoostGameTest {
    private record Answers(boolean walksOnAir, boolean passesBlocks) { }

    /** A Glitchy Mantle has to work one tick after it was put on, and to stop at once when it is taken off. */
    @GameTest(template = "bastion/mobs/empty", timeoutTicks = 200)
    public static void noticesMantle(GameTestHelper helper) {
        var player = newPlayer(helper);
        var slots = CuriosApi.getCuriosInventory(player).orElseThrow();
        var mantle = usableMantle(player);
        var none = new Answers(false, false);
        var both = new Answers(true, true);

        // Nobody may be remembered before the first tick, because a creature that never ticks would stay remembered.
        expect(helper, "Without a mantle, before the first tick", none, search(player), ask(player));
        slots.setEquippedCurio("back", 0, mantle);
        expect(helper, "With a mantle, before the first tick", both, search(player), ask(player));
        slots.setEquippedCurio("back", 0, ItemStack.EMPTY);

        // The level counts the ticks of its creatures. It does not know this player, so the test does it.
        // The count starts well above 0, the value of an unused memory, to notice a memory that lasts too long.
        player.tickCount = 10;
        expect(helper, "Without a mantle", none, search(player), ask(player));
        slots.setEquippedCurio("back", 0, mantle);
        expect(helper, "Relics' own search in the tick in which the mantle was put on", both, search(player));
        expect(helper, "The remembered answer in the same tick", none, ask(player));

        player.tickCount++;
        expect(helper, "One tick later", both, search(player), ask(player));
        player.setShiftKeyDown(true);
        expect(helper, "Sneaking with the mantle", new Answers(false, true), search(player), ask(player));
        player.setShiftKeyDown(false);
        slots.setEquippedCurio("back", 0, ItemStack.EMPTY);
        expect(helper, "In the tick in which the mantle was taken off", none, search(player), ask(player));

        player.tickCount++;
        expect(helper, "One tick after that", none, search(player), ask(player));
        helper.succeed();
    }

    /** Asking for an item has to give the same as asking with a condition, which Curios never remembers. */
    @GameTest(template = "bastion/mobs/empty", timeoutTicks = 200)
    public static void findsWornRelics(GameTestHelper helper) {
        var slots = CuriosApi.getCuriosInventory(newPlayer(helper)).orElseThrow();
        var skate = RelicsItems.ROLLER_SKATE.get();
        var necklace = RelicsItems.REFLECTIVE_NECKLACE.get();
        helper.startSequence()
                .thenExecute(() -> {
                    expectWorn(helper, slots, skate, 0);
                    expectWorn(helper, slots, necklace, 0);
                    slots.setEquippedCurio("feet", 0, new ItemStack(skate));
                    slots.setEquippedCurio("feet", 1, new ItemStack(skate));
                    slots.setEquippedCurio("necklace", 0, new ItemStack(necklace));
                })
                .thenExecuteAfter(1, () -> {
                    expectWorn(helper, slots, skate, 2);
                    expectWorn(helper, slots, necklace, 1);
                    expectWorn(helper, slots, RelicsItems.KINETIC_BELT.get(), 0);
                    slots.setEquippedCurio("feet", 0, ItemStack.EMPTY);
                    slots.setEquippedCurio("necklace", 0, ItemStack.EMPTY);
                })
                .thenExecuteAfter(1, () -> {
                    expectWorn(helper, slots, skate, 1);
                    expectWorn(helper, slots, necklace, 0);
                })
                .thenSucceed();
    }

    /** One search serves all creative tabs. Relics' own tab has to show every relic, and the others none. */
    @GameTest(template = "bastion/mobs/empty", timeoutTicks = 200)
    public static void fillsCreativeTabs(GameTestHelper helper) {
        var level = helper.getLevel();
        var relics = BuiltInRegistries.ITEM.stream().filter(ICreativeTabContent.class::isInstance).toList();
        for (int round = 0; round < 2; round++) {
            var parameters = new CreativeModeTab.ItemDisplayParameters(
                    level.enabledFeatures(), true, level.registryAccess());
            for (var tab : BuiltInRegistries.CREATIVE_MODE_TAB) {
                if (tab.getType() != CreativeModeTab.Type.CATEGORY) continue;
                tab.buildContents(parameters);
                var shown = tab.getDisplayItems().stream().map(ItemStack::getItem)
                        .filter(ICreativeTabContent.class::isInstance).toList();
                var expected = tab == RelicsCreativeTabs.RELICS_TAB.get() ? relics : List.of();
                helper.assertTrue(shown.equals(expected), "The tab " + tab.getDisplayName().getString()
                        + " shows " + shown + " instead of " + expected);
            }
        }
        helper.succeed();
    }

    private static Answers ask(ServerPlayer player) {
        return new Answers(GlitchyMantleItem.canWalkOnAir(player), GlitchyMantleItem.canPhase(player));
    }

    /** What Relics finds at this moment, without the two methods that remember. */
    private static Answers search(ServerPlayer player) {
        boolean walksOnAir = false;
        boolean passesBlocks = false;
        for (var found : RelicStacks.lookup(player, RelicsItems.GLITCHY_MANTLE.get(), "glitch").located()) {
            var mantle = (GlitchyMantleItem) found.relic();
            walksOnAir |= mantle.canCollideWithAirLike(player, found.stack());
            passesBlocks |= mantle.canPhaseThroughBlocks(player, found.stack());
        }
        return new Answers(walksOnAir, passesBlocks);
    }

    private static void expect(GameTestHelper helper, String moment, Answers expected, Answers... answers) {
        for (var answer : answers) {
            helper.assertTrue(answer.equals(expected), moment + ": " + answer + " instead of " + expected);
        }
    }

    private static void expectWorn(GameTestHelper helper, ICuriosItemHandler slots, Item item, int count) {
        var worn = slots.findCurios(item);
        var first = slots.findFirstCurio(item);
        helper.assertTrue(worn.size() == count, "Found " + worn.size() + " of " + item + " instead of " + count);
        helper.assertTrue(worn.equals(slots.findCurios(stack -> stack.is(item))), "Wrong list for " + item);
        helper.assertTrue(first.equals(slots.findFirstCurio(stack -> stack.is(item))), "Wrong first " + item);
        helper.assertTrue(slots.isEquipped(item) == count > 0, "Wrong answer whether " + item + " is worn");
        // The very same objects again show that Curios remembered them.
        helper.assertTrue(slots.findCurios(item) == worn && slots.findFirstCurio(item) == first,
                item + " was searched for twice in one tick");
    }

    /** The mantle does nothing before it is trained and the player has researched it. */
    private static ItemStack usableMantle(ServerPlayer player) {
        var item = RelicsItems.GLITCHY_MANTLE.get();
        var mantle = new ItemStack(item);
        var data = item.getRelicData(player, mantle);
        data.getLevelingData().setLevel(10);
        data.getLevelingData().setRank(5);
        data.getAbilitiesData().getAbilityData("glitch").getResearchData().complete();
        return mantle;
    }

    /** A player outside of the level, so nothing else ticks him. What the mods send to him is dropped. */
    private static ServerPlayer newPlayer(GameTestHelper helper) {
        var level = helper.getLevel();
        var profile = new GameProfile(UUID.randomUUID(), "RelicsTest");
        var player = new ServerPlayer(level.getServer(), level, profile, ClientInformation.createDefault());
        var connection = new Connection(PacketFlow.SERVERBOUND);
        var cookie = CommonListenerCookie.createInitial(profile, false);
        // The constructor connects itself with the player.
        new ServerGamePacketListenerImpl(level.getServer(), connection, player, cookie) {
            @Override
            public void send(Packet<?> packet, PacketSendListener listener) { }
        };
        return player;
    }
}
