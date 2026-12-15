# Nimmerland Mounts Unified v1.3.0-test

[Download the test pack](Nimmerland-Mounts-Unified-v1.3.0-test.zip) · [Read the changelog and validation notes](Changelog-validation.md) · [Review all 25 cases](audit.csv) · [Download detailed results](validation-details.zip)

For Minecraft 1.21.1, NeoForge, Cobblemon 1.8.4 and Paxi. Keep Nimm Resources v1.10-test enabled. Check the validation notes before testing. Gameplay, clipping and installed pack order remain unverified.

## Optional Lunala seat test

[Download the Lunala datapack](Nimmerland-Lunala-Seat-Test.zip). This separate test for CRE v0.0.5 V2 changes Lunala’s rider locator from `middle` to the existing torso locator `seat_1`. All seat coordinates and riding stats stay unchanged. In-game placement remains unverified.

Keep Unified installed. Place the unopened ZIP in `config/paxi/datapacks/` on the test server or single-player instance. Give it higher data pack priority than CRE and Unified. Restart, remount Lunala and compare rider placement while idle, flying and gliding. To revert, remove only the Lunala ZIP and restart.

## Rebuild

Use Python 3.10+ and local copies of the original ZIP and seven reference archives. The aliases and exact order below match the validation notes. Replace each filename with its local path. Keep the output separate from your inputs. The builder refuses to overwrite an existing file.

```sh
python3 build_mounts.py Nimmerland-Mounts-Unified-v1.2.1-test.zip \
  cobblemon-1.8.4.jar mega-1.4.jar horretsextendedmega-neoforge-1.7.8.jar \
  nimmermore.jar CRE-Datapack-v0.0.5-V2.zip Nimm-Resources-v1.10-test.zip \
  riding.zip --out rebuilt.zip
```

Run the [validator](validate_mounts.py) as described in the [validation notes](Changelog-validation.md), using rebuilt.zip as the candidate. The original missing-seat CSV is optional for validation. Supply it with `--csv` to repeat the 130-row reconciliation.
