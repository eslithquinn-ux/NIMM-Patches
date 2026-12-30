<p align="center">
  <img src="docs/icon.png" alt="NIMM Patches icon" width="128">
</p>

# NIMM Patches

**A collection of targeted fixes, compatibility patches, optimizations and migration tools developed for Nimmerland SMP.**

`Minecraft 1.21.1` · `NeoForge 21.1.265` · `Java 21`

These are **independent projects**, not one combined mod. Install only the fixes that match your mod versions and setup. Some patches are client-only, some are server-only, and some work on both sides.

> [!IMPORTANT]
> **Read the individual guide before installing anything.** The GitHub **Latest** release badge does *not* identify the newest version of every patch in this collection. Back up your world before changing server mods, datapacks or saved data. Experimental fixes are not guaranteed to work in every modpack.

## Patch collection

### Performance & stability

| Patch | Install on | Purpose |
| --- | --- | --- |
| [Client Boost 0.1.4](client-boost/) | Client | 30 individually configurable fixes for startup, rendering, resource loading, memory use and stuttering across mods in the Nimmerland pack. Also repairs the empty Accessories screen. |
| [Relics Boost 0.1.1](relics-boost/) | Client and/or server | Reduces repeated searches in Relics and Curios, including Glitchy Mantle checks and creative-tab work. Supports the specifically tested Relics and Curios versions. |
| [MoreCulling Boost 0.1.0](moreculling-boost/) | Client | Defers block-shape and texture checks until needed to reduce startup and resource-reload work. **Requires MoreCulling 1.0.11 exactly.** |
| [Create Guard 0.2.0](create-guard/) | Client and/or server | Addresses a rare concurrent registration crash with Create 6.0.10 and a Schematicannon update-related client memory leak, and makes funnels with a filter faster on big storages. |
| [Server Boost 0.1.0](server-boost/) | Server | Does the autosave in small steps, so the game no longer stands still every five minutes. Sable no longer writes flying builds that have not changed, and skips worlds without any. |
| [Snowstorm Guard 1.0.0](https://github.com/eslithquinn-ux/NIMM-Patches/releases/tag/snowstorm-guard-v1.0.0) | Client | Experimental protection against invalid disc-particle emitter bounds in Cobblemon 1.8.4, including a reported Hyperspace Lumiose crash. |

### Compatibility & gameplay

| Patch | Install on | Purpose |
| --- | --- | --- |
| [Welcome Back 0.2.0](welcome-back/) | Client | At the first start of a new Nimmerland, finds the older one and brings keybinds, settings, map, waypoints, server list, resource packs and shaders over with one click. |
| [Accessories Guard 0.2.0](accessories-guard/) | Server | Helps recover from Accessories slot-count desynchronization without requiring players to rejoin; includes `/accessoriesguard resync`. |
| [Berry Pouch Integration 1.0.1](https://github.com/eslithquinn-ux/NIMM-Patches/releases/tag/berry-pouch-integration-v1.0.1) | Server | Integrates CobbleGacha Expanded 4.3 berries with Berry Pouch and fixes a daily-reward claiming crash. **Live testing remains pending.** |
| [Mounts Unified 1.3.1](mounts/v1.3.1/) | Server and client (Paxi) | Combined Cobblemon riding and shoulder-mount data/resource pack, including a Lunala seat correction and compatibility adjustments for custom models. |
| [MCA Reborn × Easy Villagers](https://github.com/eslithquinn-ux/NIMM-Patches/releases/tag/v0.1.0-alpha) | Server and client | **Experimental** compatibility build for MCA Reborn 7.8.1 and Easy Villagers 1.1.49. See [technical and redistribution notes](TECHNICAL.md#mca-reborn-and-easy-villagers). |

### World maintenance & specialized tools

| Tool | Install on | Purpose |
| --- | --- | --- |
| [ChestDNA Cleanup 1.0.1-alpha](https://github.com/eslithquinn-ux/NIMM-Patches/releases/tag/chestdna-cleanup-v1.0.1-alpha) | Server and client | Filters obsolete ChestDNA item-data markers while affected NBT is decoded. It does **not** proactively rewrite all saved data. |
| [ChestDNA Purge 0.1.2-alpha](https://github.com/eslithquinn-ux/NIMM-Patches/releases/tag/chestdna-purge-v0.1.2-alpha) | Server only | **One-time, high-risk migration tool** for removing supported ChestDNA markers from world saves. Requires independent backups, inspection and verification. |
| [Incendium 5.4.4 Patcher 1.0.0-test](incendium/) | Offline patcher; generated file on server | Creates a **private** optimized copy from your own Incendium 5.4.4 file, targeting sentry-related work. Does not bundle Incendium. |

## Important installation notes

**General**
- Use the exact Minecraft, NeoForge, Java and dependency versions documented for each patch.
- Do not install every patch just because it is listed here.
- Check whether a patch belongs on the client, server or both. A dedicated-server-only fix should not be placed in the client mod folder.
- Remove or update version-locked patches **before** upgrading their target mods. In particular, Create Guard and MoreCulling Boost enforce specific versions; Relics Boost also checks supported dependency versions.
- Use each patch's own README for tested versions, setup, known limitations and rollback instructions. Performance figures are measurements from specific test setups, not guaranteed FPS/TPS gains.

**Mounts Unified**
- Remove older Unified copies, the standalone Lunala test and the obsolete riding compatibility pack.
- Install the **same unopened ZIP** in the server's `config/paxi/datapacks/` and each client's `config/paxi/resourcepacks/`.
- Give Unified priority over CRE and Nimm Resources. See the [complete install guide and seat audit](mounts/v1.3.1/).

**Incendium**
- The [patcher](incendium/) modifies *your own* original Incendium file locally. Keep a rollback copy, install only one Incendium file, and remove the older Nimmerland Sentries override if present.
- **Do not redistribute the generated modified Incendium JAR.** The upstream terms permit private modified use but restrict redistribution of modified copies.

**ChestDNA migration**
- Cleanup and Purge solve **different** problems. Cleanup filters data as it is loaded; Purge changes supported saved-world data.
- Never run Purge on your only world copy. Rehearse on a copy, make an independent backup and inspect all unsupported or preserved stores.
- **Purge 0.1.2-alpha runs during startup, not shutdown.** Follow the [0.1.2 release instructions](https://github.com/eslithquinn-ux/NIMM-Patches/releases/tag/chestdna-purge-v0.1.2-alpha), not older 0.1.1-alpha startup/shutdown instructions. Review reports and verify zero active markers before removing Cleanup.
- Existing historical Inventory Backups archives may still contain old item metadata. Keep and handle them separately.

## Credits & acknowledgements

NIMM Patches exists to solve compatibility and performance problems encountered while running **Nimmerland SMP**. These patches are not official updates from the projects they target.

**Nimmerland project & repository maintenance:** [eslithquinn-ux](https://github.com/eslithquinn-ux).

**Contributed patches:** [MinakKru](https://github.com/MinakKru) authored the merged pull requests introducing [Create Guard (#10)](https://github.com/eslithquinn-ux/NIMM-Patches/pull/10), [Relics Boost (#11)](https://github.com/eslithquinn-ux/NIMM-Patches/pull/11), [Client Boost (#12)](https://github.com/eslithquinn-ux/NIMM-Patches/pull/12) and [MoreCulling Boost (#13)](https://github.com/eslithquinn-ux/NIMM-Patches/pull/13). Subsequent compatibility updates to Client Boost and Relics Boost are recorded in [PR #14](https://github.com/eslithquinn-ux/NIMM-Patches/pull/14).

**Upstream projects and creators**
- **[MoreCulling](https://github.com/FxMorin/MoreCulling)** by **FX - PR0CESS and 1Foxy2**. MoreCulling Boost follows its code and retains **GPL-3.0-only**, with the license in [moreculling-boost/LICENSE](moreculling-boost/LICENSE).
- **[MCA-x-EV](https://github.com/Seleriis/MCA-x-EV)** by **Seleris**. The MCA Reborn × Easy Villagers compatibility JAR is a **modified upstream build** governed by **GPL-3.0-only**; the corresponding-source and redistribution obligations are explained in [TECHNICAL.md](TECHNICAL.md#mca-reborn-and-easy-villagers).
- **[Incendium](https://modrinth.com/datapack/incendium)** by **Stardust Labs**. The Incendium tool patches a user's own legally obtained copy without redistributing Incendium assets.
- The teams and contributors behind **[Cobblemon](https://cobblemon.com/)**, **[Create](https://github.com/Creators-of-Create/Create)**, **[NeoForge](https://neoforged.net/)** and the other original mods named in the patch guides. All original mod names, assets and rights remain with their respective owners.

A compatibility patch or integration **does not imply endorsement** by an upstream developer. Consult each project's original license and documentation; **this repository is not covered by one blanket license**. Any directory-specific license or modified-third-party license obligations still apply.

## Adding or updating a patch

Every patch mod carries the NIMM patch icon, so players can spot our patches in the mod list. Copy [`docs/icon.png`](docs/icon.png) into the mod, name it in `neoforge.mods.toml` and run `python3 tools/patch_icon.py check` before you push or release. The steps are in [AGENTS.md](AGENTS.md), and AI assistants have to follow them too.

## Issues, source & history

Found a bug? [Open an issue](https://github.com/eslithquinn-ux/NIMM-Patches/issues) and include the **patch name and version**, relevant mod versions, client/server side, reproduction steps and a **redacted** log or Spark profile. Do not upload private player information or world saves.

- [All releases](https://github.com/eslithquinn-ux/NIMM-Patches/releases)
- [Technical notes, licensing details and previous builds](TECHNICAL.md)

*Made for Nimmerland SMP. Take the fix you need, not another dozen problems you don't.* ♡
