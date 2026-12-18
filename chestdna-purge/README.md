# Nimm ChestDNA Purge 0.1.1-alpha

Temporary dedicated-server mod for Minecraft 1.21.1, NeoForge 21.1.265 and Java 21. No client install.

1. Rehearse on a copy. Keep the existing Cleanup 1.0.1-alpha patch installed if the original ChestDNA is already gone. Disable auto-restart, stop external writers and allow enough time and disk space for a full world copy plus staged changed files.
2. Install the JAR in server `mods/`. As console or a level-4 operator, run `/chestdnapurge scan`. Check `/chestdnapurge status` and `/chestdnapurge report`. This read-only preview sees disk saves and can race a live save.
3. Run `/chestdnapurge start confirm`, then `/stop`. After players and worlds close, the mod locks and rescans the saves. Before replacing any file it copies and verifies the whole world except `session.lock`. Wait for the process to finish.
4. Read `<world>.chestdnapurge/status.txt` and the run's `changes.tsv`. Review any `unsupported.txt` before uninstalling. With the server stopped, check for zero remaining markers using `java -jar mods/nimmerland-chestdna-purge-0.1.1-alpha.jar scan <world>`. Only after verification remove ChestDNA if present, Cleanup and Purge together. Restart and check inventories.

The JAR also accepts offline `start confirm <world>`, `status <world>` and `report <world>`. For LZ4 use the server or add Minecraft's lz4-java to the classpath and run `dev.nimm.purge.Migration`.

Only verified ChestDNA origin compounds and empty removal markers are stripped from binary NBT, including nested data, player saves, all dimensions, MCA regions and external MCC chunks. Opaque blobs, external stores and text encodings need separate review. Datapacks and configuration are backed up unchanged. Malformed NBT, unsupported codecs, links and payloads over 128 MiB stop migration.

If interrupted, keep the server stopped. If `RECOVERY_REQUIRED` exists, restore that run's verified `backup/` over the world, check the original hashes in `changes.tsv` and only then remove the marker. Without a marker, rescan before retrying. Keep backups outside the active world.

Build with Java 21 and Gradle 8.12.1 using `gradle clean build`.

### Upgrading from 0.1.0-alpha

Replace the old Purge JAR with this version while stopped. Keep Cleanup installed and run a **fresh scan**. Do not start a purge with the old JAR. Always keep an independent backup.

- Sable 2.0.6 sublevels use a separate sector layout. Purge validates pointer tables and preserves them unchanged. Occupied plot records and referenced external payloads are checked for components. Missing or ambiguous sidecars, invalid pointers and unknown flags stop the pass.
- Cobbreeding pasture and player files and Aeronautics Toolgun v8/v9 NBT archives are checked. Toolgun archives are limited to 64 MiB compressed and decoded.
- See `preserved.tsv` for read-only stores. Portable Blueprints, Better Chat, admin logs and raid records get a text marker check. Suspect, invalid UTF-8 or oversized text and unknown files yield `PARTIAL` and `unsupported.txt`. A purge can still change supported files. Review these findings before removing Cleanup. Known LSS terrain caches, locks and desert temple state are excluded by path.
- `ARCHIVES PRESERVED` means active counts exclude `inventorybackups/`. The index is counted separately and IBK3 v1 frame lengths and CRCs are checked. Compressed history is not decoded. Keep the entire folder together because item hashes link the records. Even a zero active count cannot certify old backups. Before removing Cleanup, keep this folder outside the stopped world as an archive if it may contain old items. This keeps old history out of the active restore menu. Never restore old items without Cleanup and a new scan.

On a test copy, verify a post-purge scan has zero active markers and no unresolved files. Restart without the three ChestDNA mods and inspect players, vessels, containers and restored blueprints before repeating on the real world.
