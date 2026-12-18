<div align="center">

# NIMM Patches

Find compatibility fixes, performance patches and one-time migration tools for Nimmerland SMP.

Most builds target `Minecraft 1.21.1` · `NeoForge 21.1.265` · `Java 21`

[**Releases**](https://github.com/eslithquinn-ux/NIMM-Patches/releases) · [**Compatibility**](#performance-and-compatibility) · [**ChestDNA**](#removing-chestdna) · [**Villagers**](#mca-reborn-and-easy-villagers) · [**Issues**](https://github.com/eslithquinn-ux/NIMM-Patches/issues)

</div>

> [!IMPORTANT]
> GitHub’s **Latest** label points to just one patch in this collection. Choose the fix by name, then check its required mod versions and installation side. Back up your world and test experimental builds on a copy.

## Performance and compatibility

| Patch | Where it goes | What it does |
| --- | --- | --- |
| [Incendium patcher 1.0.0-test](incendium/) | Run locally, then replace the server JAR | Reduces sentry lookups and scoreboard work in Incendium 5.4.4. Requires your original JAR. [Build instructions](incendium/#build-a-private-copy) |
| [Mounts Unified 1.3.1](https://github.com/eslithquinn-ux/NIMM-Patches/releases/tag/mounts-unified-v1.3.1) · [ZIP](mounts/v1.3.1/Nimmerland-Mounts-Unified-v1.3.1.zip?raw=1) | Paxi datapack on the server, resource pack on clients | Combines Cobblemon 1.8.4 riding, shoulder mounts and model fixes, including Lunala. [Seat audit](mounts/v1.3.1/seat-audit.csv) |
| [Berry Pouch Integration 1.0.1](https://github.com/eslithquinn-ux/NIMM-Patches/releases/tag/berry-pouch-integration-v1.0.1) | Server | Routes CobbleGacha Expanded 4.3 berry rewards into Berry Pouch. Replace 1.0.0 to get the daily reward crash fix. |
| [Accessories Guard 0.2.0](accessories-guard/) · [Previous release](https://github.com/eslithquinn-ux/NIMM-Patches/releases/tag/accessories-guard-v0.1.0) | Server | Retains the last valid size on negative resizes and refreshes both Accessories menus. Use `/accessoriesguard resync` to recover without reconnecting. |
| [Snowstorm Guard 1.0.0](https://github.com/eslithquinn-ux/NIMM-Patches/releases/tag/snowstorm-guard-v1.0.0) | Client | Guards against invalid disc particle emitter bounds in Cobblemon 1.8.4, including the Hyperspace Lumiose crash. |
| [MCA Reborn × Easy Villagers](#mca-reborn-and-easy-villagers) | Client and server | Experimental version check change for MCA 7.8.1 and Easy Villagers 1.1.49. |

**Mounts upgrade** — Remove earlier Unified packs, the standalone Lunala test and the old riding compatibility pack. Use the same unopened ZIP on both sides. Give Unified higher priority than CRE and Nimm Resources. See the [installation guide](mounts/v1.3.1/#install) for folders and checks.

**Incendium upgrade** — Remove the earlier Nimmerland Sentries ZIP and its Paxi load-order entry if installed. Keep just one Incendium JAR in the server’s `mods/` directory. No Nether reset is required.

## Removing ChestDNA

These tools serve different stages of the same migration. Keep a separate restorable backup. Stop here if the original ChestDNA mod is still installed.

| Tool | Where it goes | When to use it |
| --- | --- | --- |
| [ChestDNA Cleanup 1.0.1-alpha](https://github.com/eslithquinn-ux/NIMM-Patches/releases/tag/chestdna-cleanup-v1.0.1-alpha) | Server and client per release instructions | Filters obsolete component keys while reading items after ChestDNA removal. Unloaded saves remain untouched. |
| [ChestDNA Purge 0.1.2-alpha](https://github.com/eslithquinn-ux/NIMM-Patches/releases/tag/chestdna-purge-v0.1.2-alpha) | Dedicated server only | Scans saved data and runs a one-time migration **on the next startup** after explicit confirmation. |

**Use the [0.1.2 startup and recovery guide](https://github.com/eslithquinn-ux/NIMM-Patches/blob/chestdna-purge-v0.1.2-alpha/chestdna-purge/README.md)** for this release. The older source under `main/chestdna-purge/` describes a shutdown migration. Keep Cleanup installed until you have checked the report, reviewed unsupported files and preserved archives, and verified zero active markers. A partial purge can already have changed supported files.

## MCA Reborn and Easy Villagers

[Experimental patch record](https://github.com/eslithquinn-ux/NIMM-Patches/releases/tag/v0.1.0-alpha) · [Seleris’s upstream project](https://github.com/Seleriis/MCA-x-EV) · [Upstream issues](https://github.com/Seleriis/MCA-x-EV/issues) · [GPL-3.0-only](https://www.gnu.org/licenses/gpl-3.0.html)

The downstream build changes the exact `mca` dependency in `META-INF/neoforge.mods.toml` from `[7.8.0-beta.1+1.21.1]` to `[7.8.1+1.21.1]`. It replaces `mca-ev-compat-1.21.1-2.3.1-beta.2.jar` with `mca-ev-compat-1.21.1-2.3.1-nimmerland-test.jar` on both sides. Java compatibility, trader rendering, textures and existing trader data still need in-game verification.

The separate MCA `professionConversionsMap` experiment maps `cobblemon:nurse` to `minecraft:cleric` and `cobbledollars:cobble_merchant` to `minecraft:librarian`. The JAR leaves these settings, Cobblemon and CobbleDollars untouched.

The exact corresponding upstream revision remains unverified. Before redistributing the modified GPL binary, provide the corresponding source, changes, build instructions and license notices. This description and the upstream link alone are insufficient.

## Earlier builds

For rollback or comparison only, see [Riding Compatibility 1.0.0-test](https://github.com/eslithquinn-ux/NIMM-Patches/releases/tag/riding-compatibility-v1.0.0-test), [Mounts 1.0–1.2.1](https://github.com/eslithquinn-ux/NIMM-Patches/releases/tag/mounts-unified-v1.0.0-test), [Mounts 1.3.0 and Lunala](mounts/v1.3.0-test/), [Berry Pouch 1.0.0](https://github.com/eslithquinn-ux/NIMM-Patches/releases/tag/berry-pouch-integration-v1.0.0) and ChestDNA Purge [0.1.0](https://github.com/eslithquinn-ux/NIMM-Patches/releases/tag/chestdna-purge-v0.1.0-alpha) or [0.1.1](https://github.com/eslithquinn-ux/NIMM-Patches/releases/tag/chestdna-purge-v0.1.1-alpha).

When reporting a problem, include the patch version, affected side, dependency versions, reproduction steps and a redacted log or Spark profile. Keep private player data and world saves out of public issues.
