# Nimmerland Create Guard 0.2.0

Patch for servers and players, for Minecraft 1.21.1, Java 21 and NeoForge 21.1.265. Tested with Create 6.0.10, which brings Registrate 1.3.0+67.

Put `nimmerland-create-guard-0.2.0.jar` into the `mods/` folder and restart. It works on one side alone too: the server and the players do not need to match. It saves nothing, so you can remove it at any time.

Guard only accepts Create 6.0.10. With another version, the start stops with a message, so remove or update Guard together with Create.

## What changed

**A crash at the start.** NeoForge builds mods on several threads. An add-on that needs Create but does not ask to be built after it can run at the same moment as Create. Both threads then write into Create's lists of blocks and items, which are not made for that. Once in a while an entry gets lost, and the start ends with `Trying to access unbound value: create:...`. Guard puts a lock around each access to these lists.

In the pack, Rechiseled: Create 1.1.1 and Create Deco 2.1.3 cause this. For these two, the loader can also be told to build Create first, without a patch. For that, replace the line `dependencyOverrides = {}` in `config/fml.toml` with this one, on the server as well. Do not add it as a second line, or the game will not start. The loader then repeats the line as a warning in the log at each start, which is normal. If you remove one of the two mods later, take its entry out too:

```toml
dependencyOverrides = { createdeco = ["+create"], rechiseledcreate = ["+create"] }
```

At least ten more add-ons in the pack do not ask for the right order either. The patch covers all of them.

One thing stays as it was: Create has a single setting for the creative tab that new items go to. If two mods register at the same moment, an item could still end up in the wrong tab.

**A memory leak with the Schematicannon.** While it prints, the server keeps sending the list of blocks that the cannon has put off and will place later. Create 6.0.10 adds each list to the old one instead of replacing it, so the memory of the players nearby fills up ([Create issue 10838](https://github.com/Creators-of-Create/Create/issues/10838)). Guard empties the old list first. A server alone gains nothing from this part.

**Funnels on big storages (new in 0.2.0).** A funnel with a filter looks through the storage behind it. Create 6.0.10 first pretends to take the items out of every slot and asks the filter afterwards. While nothing fits, the funnel does that for all slots, again and again. Guard asks the filter first and leaves all other slots alone. On a test server, one funnel on a full storage with 1,728 slots took 1.0 ms per tick before and 0.35 ms with Guard. What a funnel takes stays the same. A funnel on a belt that finds nothing it wants now also waits until something in the storage changes. The Smart Observer uses the same code, so it gets faster too. This part matters for the server, players do not need it.

## Build and verification

With Gradle 8.12.1 and Java 21 run `gradle build` here. It needs no other JAR. For the server test, put `create-1.21.1-6.0.10.jar` in `libs/` and run `gradle -PgameTests runGuardTest`. The test uses an isolated server under `build/guard-test/`. The finished JAR holds no test classes and no code of other mods.

The first GameTest registers 16,000 names on eight threads, five times, and counts them. The second one reads the same Schematicannon update five times and then one without a list, and compares what the printer holds. Without the two changes both tests fail: on one run only 2 of 16,000 names were left, and the printer held every block twice after the second update.

The third one fills a barrel with random items 2,000 times and lets a Brass Funnel with a random filter take from it. The items it takes and what stays behind have to be the same as with Create's own code. After that it checks that the funnel looks at a single stack if only one of the 27 slots has the wanted item. Without the change it looks at all 27.

The same run includes 64 tests of Create itself. One of them, `precisionMechanismCrafting`, waits for a random by-product and finds none in about 3 of 100 runs. If only that one fails, run the tests again.

Not tested: a real server with players, the patch on only one side, and a Schematicannon at work in the game. The crash is rare (once in 49 starts of one PC), so its absence in a few starts proves little. The test above is the better proof.
