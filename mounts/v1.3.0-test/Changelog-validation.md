# Nimmerland Mounts Unified v1.3.0-test

## Changes

- Reviewed all 130 CSV rows. The 105 earlier fixes remain present. Of the 25 remaining models, 16 received 18 new locators, six already met their form requirements or were exempt, and three remain open. See audit.csv.
- Preserved all 664 original geometry files byte for byte, including 788 seat-like locators. Each new override matches its source geometry after removing only the new locators. No changes to riding settings, shoulder mounts, animations, textures or stats.
- Updated the pack description. Removed 20 poser and 20 resolver copies with byte-identical fallbacks in **Nimm Resources v1.10-test**. Keep this exact resource pack enabled. Revalidate before changing versions or priority.

## Static validation

The output passed ZIP member CRC, strict JSON and preservation checks. There are 833 files, including 829 JSON or metadata files. The reference profile contains 1,028 species, 449 form keys, 1,620 models and 10,837 resolver variations. Of 1,714 model checks, 1,691 had the required locators, 20 had no seat requirements and three lacked geometry. A further 38 species/form entries could not be mapped. These results depend on the assumed stack. No game was launched.

Still needed for the CSV exceptions are the ATM Bloodmoon Ursaluna pack, Ancient Ring species and riding definitions, and the Armored Mewtwo LL model and poser. Manaphy and Phione also lacked models in the reference profile. See review.csv for unresolved resources, legacy definitions, seven multiple-root models and upstream duplicate locators including Magnezone seat_1. Static lookup can miss code, redirects and conditional variants.

## First gameplay checks

1. On a test instance, replace v1.2.1 with the new ZIP on both the data and resource sides of Paxi. Give Unified highest priority in both. Confirm the effective order and check reload logs. Six species have competing riding settings across distinct addition files. Verify Absol, Fearow, Latias, Latios, Lugia and Vikavolt. Their balance was left intact.
2. Test two riders on Hydreigon during takeoff, idle and landing. Neutral separation is 0.451 blocks horizontally, rising to 0.643 or more at the sampled body pitches. Check Mega Blastoise at the shell edge (4/81 probes at 40°), Bastiodon (0.625 blocks), rolling Bramblin and four riders on Mega Metagross.
3. Check earlier close pairs on Bronzong, Dewgong and Dragonite including both Megas, and Revavroom. Compare forms, scale extremes, shoulder behavior, attacks and flight.

The probe uses transformed cuboids, bone hierarchy, reference scale and 81 vertical samples over a 0.30-block radius per new seat. Selected pitch tests approximate poses. The coarse five-point screen flagged 1,114 of 1,581 existing and new seat/scale combinations. Gaps and protrusions in unposed geometry are review hints. Neither screen reproduces animation blending, player pose or collision.

## Recheck with Python 3.10+

Use the original and candidate first, then references from lowest to highest priority. Substitute local paths. Here mega-1.4.jar is Mega Showdown 1.4 for Cobblemon 1.8.4, nimmermore.jar is 0.4.4-alpha and riding.zip is Nimmerland Riding Compatibility v1.0.0-test. Installed addon versions and Paxi order were unavailable.

```sh
python3 validate_mounts.py Nimmerland-Mounts-Unified-v1.2.1-test.zip \
  Nimmerland-Mounts-Unified-v1.3.0-test.zip cobblemon-1.8.4.jar mega-1.4.jar \
  horretsextendedmega-neoforge-1.7.8.jar nimmermore.jar CRE-Datapack-v0.0.5-V2.zip \
  Nimm-Resources-v1.10-test.zip riding.zip --csv Nimmerland-Missing-Seats-v1.2.1.csv --out results
```

Validation details include coverage, priority, CSV reconciliation, new locator coordinates, probe results and review findings. Check review.csv even after a successful run. Archive SHA-256 is `27b4b6176124e648c82988187f44d4a721258f7458c2ff3aca919b88bb8b9a88`.
