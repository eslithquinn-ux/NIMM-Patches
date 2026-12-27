# Nimmerland Relics Boost 0.1.1

Patch for servers and players, for Minecraft 1.21.1, Java 21 and NeoForge 21.1.265. Made for Relics 0.12.13 or 0.12.15 and Curios 9.6.1+1.21.1.

Put `nimmerland-relics-boost-0.1.1.jar` into the `mods/` folder and restart. It works on one side alone too: the server and the players do not need to match. It saves nothing, so you can remove it at any time.

The patch accepts only these exact versions of Relics and Curios. With any other version, the game does not start. Remove the patch before you update one of the two.

## What changed

Relics and Curios repeat some searches many times, always with the same result. This patch saves the repeats. The relics keep their abilities, and you should see no difference in how they work. The server and the game have less to do in each tick (a twentieth of a second), and the creative inventory fills with less work.

**The Glitchy Mantle.** This relic lets its wearer walk on air and pass through blocks. To find out who wears one, Relics searches all slots of a creature, and it does so for every block that the creature might touch. This happens for every player and every mob, even if nobody owns a mantle. With the patch, a search that finds no mantle counts for the rest of the tick.

- A mantle that was just put on can work one tick later. When it is taken off, it stops at once, as before.
- For a creature that has a mantle, Relics searches as often as before.
- The Leafy Mantle has a similar search of its own. The patch does not change it, or the search of any other relic.

**Worn items.** A mod can ask Curios whether a player wears a certain item. Curios remembers its answer for one tick. To find that answer again, it makes a new copy of the item for each question and compares all data of the copy. Relics gives every new relic random values, so no two copies are the same, and Curios searches all slots each time. With the patch, Curios only compares the name of the item.

- Relics itself does not ask in this way. Its add-on Reliquified Artifacts 1.0.13 does, many times per tick, to check each player for the Helium Flamingo. Without an add-on that asks like this, this part gains little or nothing.
- For such questions, a relic that was just put on or taken off can be noticed one tick later, or up to one second later while `/tick freeze` is on. Curios already works this way for items without random values.

**Creative tabs.** For each creative tab, Relics goes through all items of the game to find its own. In a large pack that is a long list, many times over. With the patch, it searches once and uses the result for all tabs. The next time the tabs are filled, it searches again. A server alone gains nothing from this part.

Time spent in these searches in the whole pack, on one Windows PC with an NVIDIA graphics card. Both columns come from the same test tour through a singleplayer world. For the second column, Create Guard, Client Boost and MoreCulling Boost were installed too.

| Search | Where | Without the patch | With the patch |
|---|---|---|---|
| Glitchy Mantle | Player's game, in each second of play | 6.0 ms | 1.5 ms |
| Glitchy Mantle | Server, share of its work | 3.5 % | 0.5 % |
| Worn items | Player's game, in each second of play | 13.3 ms | 3.2 ms |
| Worn items | Server, share of its work | 2.4 % | 0.3 % |
| Creative tabs | Player's game, while a world opens | 0.63 s | 0.28 s |

## Build and verification

Put four JARs in `libs/`: Relics 0.12.15, Curios 9.6.1+1.21.1, OctoLib 0.6.3.3 (needed by Relics) and Architectury 13.0.11 (needed by OctoLib). With Gradle 8.12.1 and Java 21 run `gradle build` and `gradle -PgameTests runGuardTest` here. The test uses an isolated server under `build/guard-test/`. The finished JAR holds no test classes and no code of other mods.

There are three GameTests:

1. **Glitchy Mantle.** A test player puts on a trained mantle, sneaks and takes it off. Each time, the test compares the patched answer with a fresh search. The two may differ only in the tick in which the mantle was put on.
2. **Worn items.** The player puts on two Roller Skates and a Reflective Necklace, then takes some off. One tick after each change, Curios must give the same answer as a full search. The test also checks that Curios does not search twice for one item in the same tick.
3. **Creative tabs.** All tabs are filled twice. The Relics tab must show every relic in the right order, and no other tab may show one.

Without the three changes, the tests for the mantle and for worn items fail, because nothing is remembered. The test for the creative tabs passes either way: it checks that their content stays right.

The tests also pass on one server with 15 mods of the pack, among them Accessories, the Accessories Compatibility Layer, which changes how Curios stores its slots, and Create. [Accessories Guard](../accessories-guard/) 0.2.0 was on that server too, and its own test passed.

Not tested: a real server with several players, the patch on only one side, and another graphics card. That one side is enough follows from the code: the patch adds no items and sends nothing over the network. The numbers above come from singleplayer, where the server is part of the game. The gain on a real server is not measured.
