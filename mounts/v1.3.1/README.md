# Nimmerland Mounts Unified v1.3.1

[Download the merged ZIP](https://raw.githubusercontent.com/eslithquinn-ux/Nimm-Patches/8f08f6d81ac72cc8188f5349b69f02a1a2a6db6f/mounts/v1.3.1/Nimmerland-Mounts-Unified-v1.3.1.zip) · [Seat audit](seat-audit.csv) · [Checksum](SHA256SUMS.txt)

One combined pack for Minecraft 1.21.1, NeoForge, Cobblemon 1.8.4 and Paxi. Includes the standalone Lunala correction.

### Install

1. Remove older Unified copies and the standalone Lunala test. Keep CRE v0.0.5 V2 and Nimm Resources v1.10-test enabled.
2. Place the same unopened **Nimmerland-Mounts-Unified-v1.3.1.zip** in the server or single-player instance’s `config/paxi/datapacks/` and each client’s `config/paxi/resourcepacks/`. Give Unified higher priority than CRE, Nimm Resources and any older riding compatibility pack.
3. Restart, confirm the pack is enabled on both sides, then remount. Test in a separate world before live use.

### Changes

- 34 species use the explicit `seat_1` anchor when an underlying model lacks `middle`. Covers Lunala, 17 matching CRE overrides and 16 related cases. Both names point to the same bone, coordinates and rotation in the checked Unified models.
- 14 mixed species remain unchanged. Some of their forms lack `seat_1` or place it elsewhere. See **seat-audit.csv** for the exact models.
- Consolidated seven repeated targets into one entry each. All 171 species-addition targets are unique within the ZIP. Existing geometry, riding stats, passenger counts, form data and shoulder settings are preserved.

### Verification

ZIP integrity, strict JSON, 680 byte-identical geometry files and 1,714 static model checks passed the before-and-after comparison. No Minecraft session was run. Actual pack priority, rider clipping and animated movement still need in-game testing. Start with Lunala at idle, takeoff and glide, then check Groudon, Keldeo, Luxray and Wailord.

### Scope and limitations

The problem this change targets is a missing named locator when a different client model wins. Cobblemon can generate a generic hitbox midpoint for `middle`. The patch selects an explicit existing locator only where every checked form that inherits the CRE seat can keep its original transform. If Unified already provided both identical names, the rendered position can stay the same. The cause of the reported low rider is unconfirmed. Existing distinct anchors, including Virizion’s, are untouched.

Base and Mega settings for Dewgong, Drifblim, Flygon, Luxray, Noivern and Serperior now share one file per species. Two lower Luxray paths are filtered to prevent old base rules from returning. Wailord retains its shoulder flag and all 19 seats. Identical-looking models with separate resource IDs remain available to their individual resolvers.

The reference stack still contains competing riding rules for Absol, Fearow, Latias, Latios, Lugia and Vikavolt. Unavailable models include Manaphy, Phione and Armored Mewtwo LL. These existing external findings limit coverage. The audit lists only the 48 species with an identified missing-`middle` risk and a numbered alternative.

### Reproduce

From this directory in a checkout, use Python 3.10+ and the reference archives below, in ascending priority. Substitute local paths. The script reuses the preceding version’s validator and original ZIP, checks the standalone Lunala binding and writes to a new directory. It stops on unexpected inputs or any change to existing seat transforms, balance, geometry or form coverage.

```sh
python3 build.py cobblemon-1.8.4.jar mega-1.4.jar \
  horretsextendedmega-neoforge-1.7.8.jar nimmermore.jar \
  CRE-Datapack-v0.0.5-V2.zip Nimm-Resources-v1.10-test.zip riding.zip --out rebuilt
```

The short names refer to Mega Showdown 1.4 for Cobblemon 1.8.4, Nimmermore 0.4.4-alpha and Nimmerland Riding Compatibility v1.0.0-test. The ZIP is deterministic with the same inputs and compression library.
