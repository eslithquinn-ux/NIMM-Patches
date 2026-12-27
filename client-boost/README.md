# Nimmerland Client Boost 0.1.1

Speed patch for players, for Minecraft 1.21.1, Java 21 and NeoForge 21.1.265. It holds 23 fixes for the mods of the pack. Each fix has its own switch. The tables below name the mods and the tested versions. You do not need all of these mods: if one is missing, only its fixes are off.

Put `nimmerland-client-boost-0.1.1.jar` into the `mods/` folder and restart. Servers do not need it, and it does nothing there. It changes no other mod's file and no world, so you can remove it at any time.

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

## What changed

### Shorter start

| Fix | Mod | What was slow, and what changes |
|---|---|---|
| `event-log` | NeoForge 21.1.265 | NeoForge prepared a log message for every event it gave to a mod, and then threw it away. These messages are now refused before they are put together. |
| `cobblemon-animations` | Cobblemon 1.8.4 | Cobblemon read its animation files one after the other. They are now read on several processor cores at once. |
| `zip-listing` | Minecraft 1.21.1 | For every folder it needed, Minecraft searched through all files of a zipped resource pack. Now Minecraft makes an index of each pack once after opening it, and looks there. |
| `block-highlights` | Resourceful Lib 3.0.12 | The start waited while the outlines of some blocks were prepared. This now happens in the background. |
| `backpack-shapes` | Sophisticated Backpacks 3.26.27 | Each time the models were loaded, the outlines of all backpack blocks in all their states were worked out. Now an outline is worked out when it is needed. Without ModernFix, Minecraft needs all of them when you enter a world, so the work only moves there. |
| `unchanged-config` | Entity Texture Features 7.2.6 | The mod wrote its settings file again at every start. Now it writes only when something in it has changed. |
| `cobbledex-modlist` | CobbleDex 2.32.18 | CobbleDex made a new list of all mods for every spawn file it read. Now it makes the list once. |

### Joining and changing dimension

| Fix | Mod | What was slow, and what changes |
|---|---|---|
| `voxy-textures` | Voxy 0.2.16-beta with Roxy 0.4.2.1 | At every join and every change of dimension, Voxy copied all block pictures back from the graphics card, and the game stopped for that moment. Now the copy is made once and used again until the game loads its pictures anew. |
| `voxy-cleanup` | Voxy 0.2.16-beta with Roxy 0.4.2.1 | At the same moments, Voxy made Java clean up its whole memory at once, and the game stood still. Java now does this by itself while you play. |
| `voxy-resave` | Voxy 0.2.16-beta with Roxy 0.4.2.1 | If the stored far terrain holds blocks of a mod that is gone, Voxy saved its whole list of blocks again at the same moments. Now it saves the list only when something has changed. |
| `evolution-items` | Cobblemon Integrations 1.1.8 | For each evolution that needs an item, every item in the game was tried. Now only the items that the evolution names are tried. |
| `tool-items` | Farmer's Delight 1.3.4 | For each recipe with a tool, every item in the game was asked whether it can be used as that tool. Now this is asked once per tool, and again only after you join a world or the data packs are loaded anew. |
| `cobbledex-keys` | CobbleDex 2.32.18 | After joining, the game stopped while CobbleDex collected the names of all its Pokémon pictures. This now happens in the background. |
| `cobbledex-names` | CobbleDex 2.32.18 | CobbleDex tidied up the same few thousand names again and again while it filled the recipe viewer. Now it remembers the results. |
| `cobbledex-emi` | CobbleDex 2.32.18 with EMI 1.1.24 | CobbleDex asked EMI to start loading again, although EMI was already loading the same data. It also did that when a screen changed the scale of the interface. These requests are left out. |

### While playing

| Fix | Mod | What was slow, and what changes |
|---|---|---|
| `glow-layers` | Cobblemon 1.8.4 with Iris 1.8.14-beta.1 | Cobblemon made new drawing instructions for every glowing part of a Pokémon in every frame, and Iris kept memory for each of them for some seconds. Now the same instructions are used again. |
| `footprints` | Soft Imprints 2.8.0 | To find out where feet touch the ground, the mod drew you in first person and creatures in the air once more in every frame, unseen. Now this happens only when the result is used, and in the air at most once per tick. |
| `gacha-machines` | CobbleGacha Expanded 4.3 (Nimm-v3 or v4), with Sodium 0.8.15 and EntityCulling 1.12.3 | Machines within 48 blocks were drawn even behind you or behind a wall. Now they are left out while you cannot see them. With a shader pack they still throw their shadow. |
| `menu-poses` | FancyMenu 3.11.2 | FancyMenu noted place, size and rotation of everything that was drawn, also in the 3D world. Only menus and the HUD need these notes, so it now takes them only there. |
| `backpack-looks` | Sophisticated Backpacks 3.26.27 | The look of a backpack was read from its data again in every frame. Now it is kept until the data changes. |
| `cobbledex-icons` | CobbleDex 2.32.18 | After any change to mods or resource packs, CobbleDex drew all its Pokémon pictures again while you played. Now only changes that can affect Pokémon count. Drawing is faster, and it waits until a screen is open or you have not moved for three seconds. |

### Less memory

| Fix | Mod | What was slow, and what changes |
|---|---|---|
| `cobblemon-formulas` | Cobblemon 1.8.4 | The animation files repeat the same formulas very often, and each one took memory of its own. Now equal formulas share one. |
| `voxy-memory` | Voxy 0.2.16-beta with Roxy 0.4.2.1 | With about 4 GB or more for Java, Voxy kept up to 512 MB of far terrain in memory for each open dimension. Now it is half of that. In return, Voxy reads more from the disk. With plenty of memory you may want to switch this one off. |

## Switching a fix off

The first start writes `config/nimmerland_client_boost.properties`, which lists every fix. Remove the `#` in front of a line and restart:

```properties
voxy-memory=false
```

The log shows `Running: ...` with all fixes that are on. For each other fix it says why it is off. Search the log for `Nimmerland Client Boost`.

One fix needs another one: if you switch off `voxy-textures`, `voxy-cleanup` is off too. All others work alone.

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
- `CobbleGacha-Expanded-NeoForge-4.3-Nimm-v4.jar`
- `sophisticatedbackpacks-1.21.1-3.26.27.2292.jar`
- `sophisticatedcore-1.21.1-1.5.53.2551.jar`
- `softimprints-neoforge-1.21.1-2.8.0.jar`
- `entityculling-neoforge-1.12.3-mc1.21.1.jar`

With Gradle 8.12.1 and Java 21 run `gradle build` here. It also runs two small tests. The first one checks that the list of fixes is complete and that every change in the code belongs to exactly one fix. The second one checks that the index of `zip-listing` finds the same files in the same order as a full search. The finished JAR holds no test classes and no code of other mods.

In the game: the whole pack started in singleplayer with all 23 fixes running, together with Create Guard, Relics Boost and MoreCulling Boost. The test joined a world, left it and joined it again, and changed the resource packs twice. Each of these happened while CobbleDex was still drawing its pictures, and in the end the set was as complete as without the patch. The log showed no error that the pack does not show without the patches.

Photos of 18,160 blocks, 477 falling blocks and 21,657 items were compared with photos from starts of the same pack without the patches. The only ones that looked different are animated, such as the Safari Teleporter, or change from one start to the next anyway.

Not tested: a real server with several players, another graphics card, and any system other than Windows. The gain of `backpack-looks` was not measured. `voxy-resave` helps only if the stored far terrain holds blocks of removed mods.
