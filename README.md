<p align="center">
  <img src="docs/icon.png" alt="NIMM Patches icon" width="128">
</p>

# NIMM Patches

Small fixes for mods on Nimmerland SMP. Each one is separate, so take only what you need.

`Minecraft 1.21.1` · `NeoForge 21.1.265`

> [!IMPORTANT]
> Pick your fix from the list below. The **Latest** label on GitHub only marks one of them. Back up your world first.

## Fixes

| Fix | Goes on | What it does |
|---|---|---|
| [Mounts Unified 1.3.1](mounts/v1.3.1/) | Server and players | Riding, shoulder mounts and model fixes for Cobblemon 1.8.4, including Lunala |
| [Berry Pouch Integration 1.0.1](https://github.com/eslithquinn-ux/NIMM-Patches/releases/tag/berry-pouch-integration-v1.0.1) | Server | Puts berries from CobbleGacha Expanded 4.3 into the Berry Pouch and fixes the daily reward crash |
| [Relics Boost 0.1.1](relics-boost/) | Server and players | Saves searches that Relics 0.12.13 or 0.12.15 and Curios 9.6.1 repeat many times per tick, for example for the Glitchy Mantle |
| [Accessories Guard 0.2.0](accessories-guard/) | Server | Fixes the Accessories slot mismatch. If it still shows up, use `/accessoriesguard resync`. |
| [Create Guard 0.1.0](create-guard/) | Server and players | Fixes a rare crash at the start when add-ons for Create 6.0.10 register blocks at the same time, and a memory leak with the Schematicannon |
| [Snowstorm Guard 1.0.0](https://github.com/eslithquinn-ux/NIMM-Patches/releases/tag/snowstorm-guard-v1.0.0) | Players | Stops a Cobblemon 1.8.4 particle crash, such as the one in Hyperspace Lumiose |
| [Client Boost 0.1.1](client-boost/) | Players | Shorter start, fewer freezes and more FPS with 23 fixes for the mods of the pack. Each fix has its own switch. |
| [Incendium patcher 1.0.0-test](incendium/) | Server | Makes Incendium 5.4.4 lighter. You run it on your own Incendium file. |
| [MoreCulling Boost 0.1.0](moreculling-boost/) | Players | Shortens the start with MoreCulling 1.0.11. Remove it before you update MoreCulling. |
| [MCA Reborn × Easy Villagers](https://github.com/eslithquinn-ux/NIMM-Patches/releases/tag/v0.1.0-alpha) | Server and players | Experimental: lets MCA 7.8.1 and Easy Villagers 1.1.49 run together |

**Before you update:**

- **Mounts:** remove older Unified packs, the Lunala test and the old riding compatibility pack. Use the same ZIP on both sides, without unpacking it, and rank it above CRE and Nimm Resources. [Install guide](mounts/v1.3.1/#install)
- **Incendium:** remove the old Nimmerland Sentries ZIP and keep only one Incendium file. The Nether does not need a reset.

## Removing ChestDNA

Two tools clean up after ChestDNA. Make a separate backup first, and don't start while ChestDNA is still installed.

1. **[Cleanup 1.0.1-alpha](https://github.com/eslithquinn-ux/NIMM-Patches/releases/tag/chestdna-cleanup-v1.0.1-alpha)** filters the leftovers out of items while you play. The release says where it goes.
2. **[Purge 0.1.2-alpha](https://github.com/eslithquinn-ux/NIMM-Patches/releases/tag/chestdna-purge-v0.1.2-alpha)** (server only) removes them from the saved world at the next start, after you confirm.

Follow the [Purge 0.1.2 guide](https://github.com/eslithquinn-ux/NIMM-Patches/blob/chestdna-purge-v0.1.2-alpha/chestdna-purge/README.md) step by step. Keep Cleanup installed until the report shows zero leftovers and you have checked the files it could not handle.

## Help

[Report a problem](https://github.com/eslithquinn-ux/NIMM-Patches/issues) with the name and version of the fix, your mod versions and a log. Leave out private player data and world saves.

## Credits and licence

The MCA × Easy Villagers fix is a changed build of [Seleris's MCA-x-EV](https://github.com/Seleriis/MCA-x-EV), licensed under [GPL-3.0-only](https://www.gnu.org/licenses/gpl-3.0.html). Read the [notes on sharing it](TECHNICAL.md#mca-reborn-and-easy-villagers) before you pass the file on.

MoreCulling Boost follows the code of [MoreCulling](https://github.com/FxMorin/MoreCulling) by FX - PR0CESS and 1Foxy2 and is licensed under [GPL-3.0-only](https://www.gnu.org/licenses/gpl-3.0.html), like MoreCulling itself.

[Technical notes and older builds](TECHNICAL.md)
