# Nimmerland-Patches

Custom mod patches, compatibility fixes and optimizations for Nimmerland SMP.

## MCA Reborn x Easy Villagers Compat

**Experimental downstream patch; not an official upstream release.**

- Original author: Seleris (as credited in the original mod metadata).
- Upstream source: https://github.com/Seleriis/MCA-x-EV
- Upstream issues: https://github.com/Seleriis/MCA-x-EV/issues
- License: GPL-3.0-only (https://www.gnu.org/licenses/gpl-3.0.html).
- Original artifact: `mca-ev-compat-1.21.1-2.3.1-beta.2.jar`.
- Patched artifact: `mca-ev-compat-1.21.1-2.3.1-nimmerland-test.jar`.

### Modification

The dependency declaration for `mca` in `META-INF/neoforge.mods.toml` was changed from:

```toml
versionRange = "[7.8.0-beta.1+1.21.1]"
```

to:

```toml
versionRange = "[7.8.1+1.21.1]"
```

This bypasses the original exact-version restriction. It is not a renderer or Java compatibility fix. Runtime compatibility, human-shaped trader rendering, texture correctness and preservation of existing trader data remain unverified.

### Target test environment

Minecraft 1.21.1, NeoForge 21.1.265, Java 21, MCA Reborn 7.8.1, Easy Villagers 1.1.49. Install the patched compatibility JAR instead of the original on both client and server. Back up worlds before testing.

### Separate configuration experiment

MCA's `professionConversionsMap` is being tested with `cobblemon:nurse` mapped to `minecraft:cleric` and `cobbledollars:cobble_merchant` mapped to `minecraft:librarian`. This is a separate configuration change, not part of the patched JAR. Cobblemon and CobbleDollars themselves are not modified by this patch. Texture fixes are not confirmed.

### Licensing and source availability

All upstream credit remains with the original authors. The modification above is documented for transparency. This README and upstream link alone do not constitute a complete corresponding-source distribution. Before distributing the modified GPL binary, provide the exact corresponding upstream source, the modification and applicable build instructions and license notices in accordance with GPL-3.0-only. The exact upstream source revision has not yet been verified.

## Nimmerland Mounts Unified

[Download v1.3.1](https://raw.githubusercontent.com/eslithquinn-ux/Nimm-Patches/8f08f6d81ac72cc8188f5349b69f02a1a2a6db6f/mounts/v1.3.1/Nimmerland-Mounts-Unified-v1.3.1.zip) · [Installation, validation and seat audit](mounts/v1.3.1/) · [Previous test build](mounts/v1.3.0-test/)
