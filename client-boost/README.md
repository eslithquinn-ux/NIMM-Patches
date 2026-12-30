# Nimmerland Client Boost 0.1.4

Speed patch for players, for Minecraft 1.21.1, Java 21 and NeoForge 21.1.265. It holds 30 fixes for the mods of the pack. Each fix has its own switch. The tables below name the mods and the tested versions. You do not need all of these mods: if one is missing, only its fixes are off.

Put `nimmerland-client-boost-0.1.4.jar` into the `mods/` folder and restart. Servers do not need it, and it does nothing there. It changes no other mod's file and no world, so you can remove it at any time.

## What you notice

The numbers come from one Windows PC with an NVIDIA graphics card, in singleplayer, with 8 GB of memory for Java. "With" means all fixes of this patch, together with Create Guard, Relics Boost and MoreCulling Boost. MoreCulling Boost alone accounts for about 6 s of the start. The tour is the same route through the same world each time. Each number is the average of two runs.

| | Without | With |
|---|---|---|
| Start until the title screen | 152 s | 129 s |
| Opening a world, from the click until you can play | 68 s | 51 s |
| FPS in the first 20 seconds in the world | 18 | 17 |
| Average FPS of the whole tour | 30 | 55 |
| All stutters of the tour together | 44 s | 15 s |
| FPS after a change of dimension | 23 | 70 |

On another PC the numbers will differ.

### New in 0.1.4: the far terrain leaves room on smaller AMD cards

Voxy, the mod that draws the far terrain, reserves up to 4 GB of graphics memory at once. On NVIDIA cards it looks at the free memory first, on AMD cards it does not. A player with an AMD RX 5500 had 0 to 4 FPS and a crash inside the graphics driver while Voxy held 4 GB. `voxy-graphics-memory` now asks AMD cards too and makes Voxy take less if there is not enough. If the card has enough room, nothing changes.

### New in 0.1.3: the Accessories screen is no longer empty

With a backpack, a mega bracelet or a Rotom Phone in an accessory slot, the Accessories screen showed your character once and nothing else: no items, no slots, no buttons. `accessory-screen` repairs that. Nothing was ever lost, it was only not drawn.

### New in 0.1.2: less work for each player and creature

Everything that lives has to be prepared again for every frame. This table shows how long the processor needs for one of them, with 322 mods of the pack on a Linux test machine:

| | Without shaders, before | Now | With a shader pack, before | Now |
|---|---|---|---|---|
| Player | 0.230 ms | 0.142 ms | 0.333 ms | 0.160 ms |
| Player in diamond armor | 0.242 ms | 0.149 ms | 0.347 ms | 0.169 ms |
| Player in enchanted diamond armor | 0.252 ms | 0.151 ms | 0.360 ms | 0.168 ms |
| Zombie | 0.022 ms | 0.011 ms | 0.025 ms | 0.011 ms |
| Cow | 0.012 ms | 0.011 ms | 0.021 ms | 0.012 ms |
| Pokémon, average of 442 looks | 0.090 ms | 0.082 ms | 0.131 ms | 0.080 ms |
| N.EXE, the heaviest one | 0.41 ms | 0.32 ms | 1.06 ms | 0.50 ms |

Shader packs that give creatures a shadow prepare each of them twice, so there the gain counts double.

## What changed

### Shorter start

| Fix | Mod | What was slow, and what changes |
|---|---|---|
| `event-log` | NeoForge 21.1.265 | NeoForge prepared a log message for every event it gave to a mod, and then threw it away. These messages are now refused before they are put together. |
| `cobblemon-animations` | Cobblemon 1.8.4 | Cobblemon read its animation files one after the other. They are now read on several processor cores at once. |
| `zip-listing` | Minecraft 1.21.1 | For every folder it needed, Minecraft searched through all files of a zipped resource pack. Now Minecraft makes an index of each pack once after opening it, and looks there. |
| `block-highlights` | Resourceful Lib 3.0.12 | The start waited while the outlines of some blocks were prepared. This now happens in the background. |
| `backpack-shapes` | Sophisticated Backpacks 3.26.27 | Each time the models were loaded, the outlines of all backpack blocks in all their states were worked out. Now an outline is worked out when it is needed. Without ModernFix, Minecraft needs all of them when you enter a world, so the work only moves there. |
| `unchanged-config` | Entity Texture Features 7.2.6 and 7.2.11 | The mod wrote its settings file again at every start. Now it writes only when something in it has changed. |
| `cobbledex-modlist` | CobbleDex 2.32.18 | CobbleDex made a new list of all mods for every spawn file it read. Now it makes the list once. |

### Joining and changing dimension

| Fix | Mod | What was slow, and what changes |
|---|---|---|
| `voxy-textures` | Voxy 0.2.16-beta with Roxy 0.5.0 | At every join and every change of dimension, Voxy copied all block pictures back from the graphics card, and the game stopped for that moment. Now the copy is made once and used again until the game loads its pictures anew. |
| `voxy-cleanup` | Voxy 0.2.16-beta with Roxy 0.5.0 | At the same moments, Voxy made Java clean up its whole memory at once, and the game stood still. Java now does this by itself while you play. |
| `voxy-resave` | Voxy 0.2.16-beta with Roxy 0.5.0 | If the stored far terrain holds blocks of a mod that is gone, Voxy saved its whole list of blocks again at the same moments. Now it saves the list only when something has changed. |
| `evolution-items` | Cobblemon Integrations 1.1.8 | For each evolution that needs an item, every item in the game was tried. Now only the items that the evolution names are tried. |
| `tool-items` | Farmer's Delight 1.3.4 | For each recipe with a tool, every item in the game was asked whether it can be used as that tool. Now this is asked once per tool, and again only after you join a world or the data packs are loaded anew. |
| `cobbledex-keys` | CobbleDex 2.32.18 | After joining, the game stopped while CobbleDex collected the names of all its Pokémon pictures. This now happens in the background. |
| `cobbledex-names` | CobbleDex 2.32.18 | CobbleDex tidied up the same few thousand names again and again while it filled the recipe viewer. Now it remembers the results. |
| `cobbledex-emi` | CobbleDex 2.32.18 with EMI 1.1.24 | CobbleDex asked EMI to start loading again, although EMI was already loading the same data. It also did that when a screen changed the scale of the interface. These requests are left out. |

### While playing

| Fix | Mod | What was slow, and what changes |
|---|---|---|
| `custom-models` | Entity Model Features 3.3.17 with Sodium 0.8.15 | Entity Model Features can hand Sodium a whole part of a model at once, but it looked for a method that has another name in this Sodium. So players, animals and monsters were drawn corner by corner. Now it finds the method. |
| `shader-models` | Iris 1.8.14-beta.1 with Sodium 0.8.15 | With a shader pack on, this Sodium no longer filled the buffers of models itself. So everything that lives was drawn corner by corner, Pokémon too. Now Sodium fills them again, and Iris adds its own data with the converter it brings for this. |
| `matching-layers` | Sodium 0.8.15 | The shimmer of enchanted armor and items and the outline of glowing creatures are the same model, drawn once more. This Sodium left these layers to Minecraft, corner by corner. That took a little longer, and the last digit often came out different from the model below, so small bits of the shimmer and of glowing lines were missing. Now Sodium calculates all layers in the same way. |
| `accessory-slots` | Accessories 1.1.0-beta.54 | Other mods ask for the accessories of a player dozens of times per frame, and each time all slots were checked again. Now the good answer is kept until the slots are loaded anew. |
| `cobblemon-movements` | Cobblemon 1.8.4 | For each movement of each bone in every frame, Cobblemon started its formula engine three times, even for plain numbers, and searched the key frames from the start. Now it takes plain numbers as they are and finds the right key frame at once. The movements are the same down to the last digit. |
| `glow-layers` | Cobblemon 1.8.4 with Iris 1.8.14-beta.1 | Cobblemon made new drawing instructions for every glowing part of a Pokémon in every frame, and Iris kept memory for each of them for some seconds. Now the same instructions are used again. |
| `footprints` | Soft Imprints 2.8.0 | To find out where feet touch the ground, the mod drew you in first person and creatures in the air once more in every frame, unseen. Now this happens only when the result is used, and in the air at most once per tick. |
| `gacha-machines` | CobbleGacha Expanded 4.3 (Nimm-v3, v4 or v5), with Sodium 0.8.15 and EntityCulling 1.12.3 | Machines within 48 blocks were drawn even behind you or behind a wall. Now they are left out while you cannot see them. With a shader pack they still throw their shadow. |
| `menu-poses` | FancyMenu 3.11.2 | FancyMenu noted place, size and rotation of everything that was drawn, also in the 3D world. Only menus and the HUD need these notes, so it now takes them only there. |
| `backpack-looks` | Sophisticated Backpacks 3.26.27 | The look of a backpack was read from its data again in every frame. Now it is kept until the data changes. |
| `cobbledex-icons` | CobbleDex 2.32.18 | After any change to mods or resource packs, CobbleDex drew all its Pokémon pictures again while you played. Now only changes that can affect Pokémon count. Drawing is faster, and it waits until a screen is open or you have not moved for three seconds. |

### Repairs

| Fix | Mod | What was wrong, and what changes |
|---|---|---|
| `accessory-screen` | Accessories 1.1.0-beta.54 with Sodium 0.8.15 | The Accessories screen notes where each worn accessory is drawn. Sodium renamed the method it uses for that, so every accessory that is drawn like an item stopped with an error, and everything after it landed far outside the screen. Now the method has the right name, and an accessory with an error can no longer spoil the rest of the picture. |

### Less memory

| Fix | Mod | What was slow, and what changes |
|---|---|---|
| `cobblemon-formulas` | Cobblemon 1.8.4 | The animation files repeat the same formulas very often, and each one took memory of its own. Now equal formulas share one. |
| `voxy-memory` | Voxy 0.2.16-beta with Roxy 0.5.0 | With about 4 GB or more for Java, Voxy kept up to 512 MB of far terrain in memory for each open dimension. Now it is half of that. In return, Voxy reads more from the disk. With plenty of memory you may want to switch this one off. |
| `voxy-graphics-memory` | Voxy 0.2.16-beta | On AMD cards, Voxy reserved up to 4 GB of graphics memory without asking how much is free. Now it leaves 1.5 GB of the free memory to the game and takes at least 512 MB, which is its own rule for NVIDIA cards. The Java argument `-Dvoxy.geometryBufferSizeOverrideMB=...` still wins. Drivers that do not state their free memory, such as Intel's, are left as they were. |

## Switching a fix off

The first start writes `config/nimmerland_client_boost.properties`, which lists every fix. Remove the `#` in front of a line and restart:

```properties
voxy-memory=false
```

A file from an older version stays as it is, so the lines of newer fixes are missing in it. These fixes are on. To switch one off, add its line yourself, or delete the file: the next start writes a complete one.

The log shows `Running: ...` with all fixes that are on. For each other fix it says why it is off. Search the log for `Nimmerland Client Boost`.

Three fixes need another one: if you switch off `voxy-textures`, `voxy-cleanup` is off too. If you switch off `matching-layers`, `shader-models` is off too. If Iris is installed and `shader-models` is off, `custom-models` is off too. All others work alone.

## When a mod gets an update

A fix runs only if the classes it relies on are exactly the tested ones. Their fingerprints are in `nimmerland_client_boost.fixes.json`. If an update changes one of these classes, the fix is off and the mod works as it does without this patch. The game still starts, and the log shows the new fingerprint.

Somebody then has to check whether the fix is still right for the new version. If it is, put the new fingerprint into `src/main/resources/nimmerland_client_boost.fixes.json` and build again.

Classes of Minecraft and NeoForge have no fingerprints. The patch asks for Minecraft 1.21.1 and NeoForge 21.1.265 or a later 21.1 version. Only 21.1.265 was tested.

## Worth knowing

- After you install or remove this patch, CobbleDex draws all its pictures once more, and the game can stutter during that time. Later changes to the mod list start this only if they can affect Pokémon or add a resource pack of their own. Without `cobbledex-icons`, every change does. A change to your own resource packs always does.
- CobbleDex cuts its recipe pages to the size of the window. With `cobbledex-emi`, they follow a new window size or interface scale only when no screen is open.
- The tests ran with 8 GB of memory for Java. With 6 GB, a test with all four patches ran out of memory while the resource packs were changed. The pack without the patches was not tried with 6 GB.
- Java's space for compiled code can run full with this pack, which causes short pauses. The Java argument `-XX:ReservedCodeCacheSize=512m` makes that space larger. A mod cannot set it. In Prism Launcher it goes into the Java arguments in the settings of the instance.
- Arcadia Admin Panel 2.0.2 can show staff which mods a player has. If the server uses its list of allowed client mods (`clientModAllowed`), add `nimmerland_client_boost`.
- If `"tfc"` is set to `false` in Roxy's `config/roxy-compat.json`, `voxy-textures` and `voxy-cleanup` are off.
- With `voxy-textures`, animated blocks in the far terrain keep the same frame until the game loads its pictures anew. Before, the frame changed with each join. The copy that `voxy-textures` keeps can take 256 to 512 MB. Java can free it when you are in no world and memory runs short.
- ModernFix 5.27.27 has its own version of `zip-listing`. It is marked as beta and runs only if `config/modernfix-mixins.properties` has the line `stability_level=BETA`, although `mixin.perf.resourcepacks` is shown there as `true`. You need only one of the two.

## Build and verification

Put these JARs into `libs/`:

- `Cobblemon-neoforge-1.8.4+1.21.1.jar`
- `cobblemonintegrations-neoforge-1.21.1-1.1.8.jar`
- `cobbledex-rei-emi-jei-neoforge-2.32.18.jar`
- `CobbleGacha-Expanded-NeoForge-4.3-Nimm-v5.jar`
- `voxy-0.2.16-beta+1.21.11.jar`
- `sophisticatedbackpacks-1.21.1-3.26.27.2292.jar`
- `sophisticatedcore-1.21.1-1.5.53.2551.jar`
- `softimprints-neoforge-1.21.1-2.8.0.jar`
- `entityculling-neoforge-1.12.3-mc1.21.1.jar`
- `iris-neoforge-1.8.14-beta.1+mc1.21.1.jar`
- `net.caffeinemc.sodium-neoforge-0.8.15+mc1.21.1-mod.jar`, which lies inside the JAR of Sodium

With Gradle 8.12.1 and Java 21 run `gradle build` here. It also runs three small tests. The first one checks that the list of fixes is complete and that every change in the code belongs to exactly one fix. The second one checks that the index of `zip-listing` finds the same files in the same order as a full search. The third one checks the size of the far terrain for cards with little and much free memory. The finished JAR holds no test classes and no code of other mods.

In the game, version 0.1.1 on Windows: the whole pack started in singleplayer with all 23 fixes running, together with Create Guard, Relics Boost and MoreCulling Boost. The test joined a world, left it and joined it again, and changed the resource packs twice. Each of these happened while CobbleDex was still drawing its pictures, and in the end the set was as complete as without the patch. The log showed no error that the pack does not show without the patches.

Photos of 18,160 blocks, 477 falling blocks and 21,657 items were compared with photos from starts of the same pack without the patches. The only ones that looked different are animated, such as the Safari Teleporter, or change from one start to the next anyway.

In the game, version 0.1.2 on a Linux test machine without a graphics card: the whole pack started with all 28 fixes running.

- **`cobblemon-movements`:** 16,593 movements were asked for 8.2 million values at many moments. Every digit was the same as from Cobblemon's own code.
- **`custom-models`, `shader-models` and `accessory-slots`:** players and ten kinds of creatures were drawn with and without the fixes, with no shaders and with a shader pack, and every face was compared. No corner had moved by more than 0.0000003 blocks. Colour, light and the values for shaders were the same, except for a helper value ("tangent") on faces that show no piece of the picture anyway.
- **`matching-layers`:** twelve creatures and Pokémon with enchanted armor, an outline or glowing lines were photographed and compared with pictures for which Minecraft calculated every corner itself. Without shaders, up to 452 pixels of one creature were wrong before, and now at most 3. With the shader pack MakeUp UltraFast, it is at most 3 as well. Complementary Reimagined lets armor sparkle anew in every picture; apart from that, nothing looked different. Enchanted items in the hotbar and in the hand look the same as before.
- **`voxy-textures`, `voxy-cleanup` and `voxy-resave` with Roxy 0.5.0:** a field with all 18,872 blocks was photographed from 330 blocks away, where Voxy draws it, with and without the fixes, and with them again after a visit to the Nether. The blocks looked the same. Five changes of dimension after the first one stopped the game for 25 seconds in total instead of 46, in one run each on the slow test machine. The first change took 39 seconds in both runs, because Xaero's World Map looked at each of these blocks for the first time.

In the game, version 0.1.3 on the same Linux test machine: with a backpack, a mega bracelet or a Rotom Phone worn, the older Accessories screen stayed empty and the newer one lacked the inventory. With the fix both screens are complete, also with eight accessories at once, and the log has no more errors about them. `accessory-screen` does nothing unless an Accessories screen is open, apart from one check per drawn accessory.

In the game, version 0.1.4 on the same Linux test machine: the whole pack started with `voxy-graphics-memory` running. With the NVIDIA way of asking hidden, the fix read the free memory the AMD way when Voxy asked for its buffer, and the Java argument still won. It runs only when Voxy sets up its drawing, so it costs nothing per frame. Not tested: a real AMD card.

Not tested: a real server with several players, and the new fixes of 0.1.2 on a real graphics card. The gain of `backpack-looks` was not measured. `voxy-resave` helps only if the stored far terrain holds blocks of removed mods.
