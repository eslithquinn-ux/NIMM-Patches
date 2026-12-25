# Technical notes

Details about the MCA Reborn patch, and the older builds.
For normal use, the [README](README.md) is enough.

## MCA Reborn and Easy Villagers

[Experimental patch record](https://github.com/eslithquinn-ux/NIMM-Patches/releases/tag/v0.1.0-alpha) · [Seleris’s upstream project](https://github.com/Seleriis/MCA-x-EV) · [Upstream issues](https://github.com/Seleriis/MCA-x-EV/issues) · [GPL-3.0-only](https://www.gnu.org/licenses/gpl-3.0.html)

The downstream build changes the exact `mca` dependency in `META-INF/neoforge.mods.toml` from `[7.8.0-beta.1+1.21.1]` to `[7.8.1+1.21.1]`. It replaces `mca-ev-compat-1.21.1-2.3.1-beta.2.jar` with `mca-ev-compat-1.21.1-2.3.1-nimmerland-test.jar` on both sides. Java compatibility, trader rendering, textures and existing trader data still need in-game verification.

The separate MCA `professionConversionsMap` experiment maps `cobblemon:nurse` to `minecraft:cleric` and `cobbledollars:cobble_merchant` to `minecraft:librarian`. The JAR leaves these settings, Cobblemon and CobbleDollars untouched.

The exact corresponding upstream revision remains unverified. Before redistributing the modified GPL binary, provide the corresponding source, changes, build instructions and license notices. This description and the upstream link alone are insufficient.

## Earlier builds

For rollback or comparison only, see [Riding Compatibility 1.0.0-test](https://github.com/eslithquinn-ux/NIMM-Patches/releases/tag/riding-compatibility-v1.0.0-test), [Mounts 1.0–1.2.1](https://github.com/eslithquinn-ux/NIMM-Patches/releases/tag/mounts-unified-v1.0.0-test), [Mounts 1.3.0 and Lunala](mounts/v1.3.0-test/), [Berry Pouch 1.0.0](https://github.com/eslithquinn-ux/NIMM-Patches/releases/tag/berry-pouch-integration-v1.0.0) and ChestDNA Purge [0.1.0](https://github.com/eslithquinn-ux/NIMM-Patches/releases/tag/chestdna-purge-v0.1.0-alpha) or [0.1.1](https://github.com/eslithquinn-ux/NIMM-Patches/releases/tag/chestdna-purge-v0.1.1-alpha).

When reporting a problem, include the patch version, affected side, dependency versions, reproduction steps and a redacted log or Spark profile. Keep private player data and world saves out of public issues.
