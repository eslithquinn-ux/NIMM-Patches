# Nimmerland Server Boost 0.1.0

Speed fixes for the server, for Minecraft 1.21.1, Java 21 and NeoForge 21.1.265. Players do not need it.

Put `nimmerland-server-boost-0.1.0.jar` into the server's `mods/` folder and restart. It adds nothing to the world, so you can remove it at any time.

## What changed

**The autosave no longer stops the game.** Every five minutes Minecraft saves everything in a single tick, and the game stands still for that long. On the Nimmerland server that was about 260 ms with one player, and each further player adds about 86 ms. Now the same work is done in small steps over the next ticks, player by player, world by world and chunk by chunk. A tick starts no new step after 5 ms.

Tested with all 255 mods of the server and four players with very full inventories: before, one autosave took 690 to 890 ms in a single tick. Now it takes about 200 ms in all, spread over 21 ticks, and the longest step takes 13 to 49 ms. About 300 saved files had the same content both ways, apart from clocks such as the play time.

Two things also got cheaper:

- The file of a player is packed and written beside the game. That was more than half of the time for a player, because the game waited for the disk.
- The advancements of a player are only written when they have changed. With many mods this file holds thousands of recipes.

What is saved stays the same. Whoever leaves the server is saved at once, as before, and so is everything when the server stops, crashes or somebody uses `/save-all`. An older file that is still being packed never replaces a newer one.

**Flying builds that stand still (Sable).** Sable writes every loaded build at every autosave and waits for the disk twice each time, even if nothing has changed. Now it only writes builds whose data is different from what is in the file.

**Worlds without flying builds (Sable).** Sable calculates the physics of every world twice per tick, also where nothing flies. With 18 worlds that cost about 0.7 ms per tick on the live server, with nobody flying anywhere. Now empty worlds are skipped five seconds after the last build or Create contraption is gone, and start again with the next one. On a slow test computer with one busy world and 17 empty ones, this step fell from 2.3 to 0.4 ms per tick.

## Settings

At the first start the file `config/nimmerland_server_boost.properties` appears. It lists the three fixes, `autosave`, `sable-saving` and `sable-empty-worlds`. To switch one off, remove the `#` in front of its line and restart the server.

The two fixes for Sable only run with the version they were tested with, 2.0.7. After an update of Sable they switch themselves off, and the log says so.

Do not use it together with other mods that change how the world is saved, such as Fast Async World Save or BetterAutoSave. C2ME is fine, it is part of the pack.

## Build and verification

With Gradle 8.14 and Java 21 run `gradle build` here. It needs no other JAR. For the server test, put `sable-neoforge-1.21.1-2.0.7.jar` in `libs/` and run `gradle -PgameTests runBoostTest`. The test uses an isolated server under `build/boost-test/`. The finished JAR holds no test classes and no code of other mods.

There are six GameTests:

- An autosave in steps saves the same as Minecraft's own way.
- `/save-all` ends an autosave that is still at work, and saves everything.
- An older file of a player never replaces a newer one.
- Changed advancements are written.
- Changed flying builds are written, unchanged ones are not.
- The physics of an empty world starts again with the first build.

The same run includes tests of Sable itself. Two optional ones, `testgravity` and `testsnag`, fail there, also without this patch.

A second test ran on a copy of the Nimmerland server with all its mods: four test players, 31 flying builds and 18 worlds, both ways of saving in turn, then a comparison of all files, a restart and a look at what came back. Inventories, ender chests, advancements, recipes and all builds were there.

Not tested yet: the live server with real players.
