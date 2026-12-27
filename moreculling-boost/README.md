# Nimmerland MoreCulling Boost 0.1.0

Patch for players, for Minecraft 1.21.1, Java 21 and NeoForge 21.1.265. It needs exactly MoreCulling 1.0.11.

Put `nimmerland-moreculling-boost-0.1.0.jar` into the `mods/` folder and restart. The server does not need it. It saves nothing, so you can remove it at any time.

**Remove it before you update MoreCulling.** With any other version, the start stops with a message that names the version it needs. The patch replaces parts of MoreCulling's code, so it is only safe with the version it was written for.

## What changed

**A shorter start.** MoreCulling hides sides of blocks that nobody can see. For that it has to know the shape of each block, and whether its textures are see-through. MoreCulling 1.0.11 works this out for all blocks at once, after every start and every resource reload (F3 + T, or a change of resource packs). A big pack has very many blocks, and most of them are not even near the player.

With the patch, a block is worked out when it is first drawn. The result is then kept until the next reload. MoreCulling's settings and its rules for hiding sides stay as they are.

On one Windows PC with an NVIDIA graphics card and the whole pack, this work took 6.5 s of each start. With the patch, 0.2 s of it are left at the start.

The work is not gone, it comes later and only for blocks that you meet. So the first look at a new kind of block now costs a little time that was spent at the start before. Create's belts and chutes are the exception: part of their work still happens at the start, because Create 6.0.10 keeps their shapes in lists that are not made for several threads.

## For the owner of the pack: a ModernFix option

ModernFix 5.27.27 can load block models only when they are needed. This is off by default. The line goes into `config/modernfix-mixins.properties`:

```properties
mixin.perf.dynamic_resources=true
```

With MoreCulling 1.0.11 alone, part of the gain is lost: after each reload MoreCulling asks for the model of every block that is not solid, so ModernFix has to load all of these at once. With this patch it no longer does. On the PC named above, the whole pack with this option and all four patches of December 2026 reached the title screen about 18 s sooner than with the patches alone (one start).

With this option, MoreCulling alone also takes every block that is not solid for see-through. The sides that touch such a block are then drawn, even where nobody can see them. With the patch it looks at the textures again. By the code it then hides the same sides as without the option, but no photos were compared with the option switched on.

The option is not part of the patch, and the patch works without it. It changes how all mods load their models, so try it with the whole pack before you give it to players.

## Build and verification

Put `moreculling-neoforge-1.21.1-1.0.11.jar` in `libs/`. With Gradle 8.12.1 and Java 21 run `gradle build` here. The finished JAR does not contain MoreCulling.

A test program outside the game asked MoreCulling's own code and the patch about all 26,684 block states of Minecraft, over three reloads. The shapes, the drawn sides and the see-through blocks were the same every time. Then six threads asked 4.9 million times during twelve reloads, and no answer was wrong. This program is not part of the folder.

The whole pack started in singleplayer together with Create Guard, Relics Boost, Client Boost and MoreCulling Boost. The log showed no error that the pack does not show without them.

Photos of 18,160 blocks, 477 falling blocks and 21,657 items were compared with photos from starts of the same pack without the patches. The only ones that looked different are animated, such as the Safari Teleporter, or change from one start to the next anyway.

Not tested: a real server with several players, an AMD or Intel graphics card, and other versions of MoreCulling.

## Licence

This patch is under GPL-3.0-only. This applies only to this folder. The text is in [LICENSE](LICENSE) and inside the JAR. Its code follows [MoreCulling](https://github.com/FxMorin/MoreCulling) by FX - PR0CESS and 1Foxy2, which has the same licence. It was changed in December 2026. If you pass the JAR on, pass on the source code in this folder or a link to it as well.
