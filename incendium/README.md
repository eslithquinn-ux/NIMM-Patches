# Incendium 5.4.4 server patcher · 1.0.0-test

Build a private server JAR from your own [Incendium](https://modrinth.com/datapack/incendium) installation. The script runs offline using Python 3.9+ and its standard library. The server needs no Python installation or extra mod.

[Download the Python script](https://raw.githubusercontent.com/eslithquinn-ux/Nimm-Patches/main/incendium/patch_incendium.py) · [Inspect the source](patch_incendium.py)

## Build a private copy

1. Put `patch_incendium.py` and a copy of `Incendium_1.21.x_v5.4.4.jar` in an empty folder outside the game or server. Keep the original for rollback.
2. Open a terminal there. On Windows, use `py -3` in place of `python3`.

```sh
python3 patch_incendium.py "Incendium_1.21.x_v5.4.4.jar"
```

3. The script writes `Incendium_1.21.x_v5.4.4-Nimmerland-v1.0.0-test.jar` beside the input. It checks every entry against the tested build, refuses other inputs and never overwrites an existing output. Add `--check` to verify in memory without saving.

Expected original SHA-256 is `285a4f69fe2391f2175f7fc9316d727a39c79bdd214923c59284d569bce656f4`. If it differs, check your version and download source. Compression libraries can produce different output archive hashes for identical contents.

## Install or roll back

1. Back up the world and stop the server. Test a copy first.
2. Move the original JAR out of `mods/` and put **only the generated JAR** in its place. If present, remove `Nimmerland-Incendium-Sentries-v0.1.0-test.zip` from `config/paxi/datapacks/` and its entry from `datapack_load_order.json`.
3. Restart. Leave client installations unchanged. Check startup logs, visit a pipeline and test sentry targeting, life particles and Sentry’s Wrath. Verify new Nether terrain and structures in the test world. There is no need to reset the Nether.
4. If Spark is installed, compare `/spark profiler start --timeout 300` before and after with similar player counts and loaded areas. To roll back, stop the server and swap the generated JAR for the original.

## Changes and evidence

- Sentries look locally for life markers and nearby blazes first, with the original wider search as a fallback. Sentry tick effects pause when nobody in that dimension is within 520 blocks. Cosmetic marker rotation resumes when a player returns.
- Entity IDs use the existing 15-bit range, including first join and rollover. Reassignment clears stale bit tags. The patch also consolidates shield checks and removes unused scoreboard writes.
- Two Sentry’s Wrath branches now call the existing lightning hit function. The patch leaves the inactive castle pearl path and the Hovering Inferno held-item check alone. Their intended behavior needs gameplay review.
- Only 13 function files differ or are new. All 344 structure templates, world generation, loot, loader metadata and license files matched the original. The patch performs no save migration, orphan cleanup or extra scoreboard wipe.

In an isolated Minecraft 1.21.1 / NeoForge 21.1.265 / Java 21 GameTest with Paxi, 260 synthetic sentries, 261 markers and a simulated observer, the median sentry pass over 41 measurements fell from **23.19 ms to 5.63 ms**. Without an observer the patched pass took **0.41 ms**. These measurements cover the sentry functions only. Live server TPS, full combat and new chunk generation still need verification.

Checks passed for missing and distant markers, overlapping sentries, negative rotation, shield effects, player and mob ID rollover, both lightning hit paths, and an unmatched marker. A separate static check covered all 32,767 positive ID encodings.

## Permissions

Incendium belongs to Stardust Labs. This unofficial tool contains no bundled Incendium JAR or assets. The license inside the original JAR permits modified server use and prohibits redistribution of modified copies. Keep generated JARs private and out of public modpacks, commits and release assets.
