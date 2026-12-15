# Nimm ChestDNA Purge 0.1.2-alpha

Temporary dedicated-server migration for Minecraft 1.21.1, NeoForge 21.1.265 and Java 21. No client install. **Shutdown no longer runs a purge.** Old scans and interrupted 0.1.1 jobs never authorize a new purge.

### Before starting

Keep an independent backup and rehearse on a copy. Stop other writers, disable auto-restart and allow space for a full world copy plus staged files. Check your host allows a long startup before the server becomes ready. A startup timeout can interrupt migration.

With the server stopped, check `<world>.chestdnapurge/` next to the world folder. If `RECOVERY_REQUIRED` or `STARTED.txt` exists, see Recovery first. Replace the old Purge JAR in `mods/`. Keep Cleanup 1.0.1-alpha installed if the original ChestDNA is already gone.

### Queue once using either method

- **Offline File Manager** — Create `<world>.chestdnapurge/START_ONCE.txt` containing only `start confirm`. Start the server once.
- **Console or level-4 player** — Run `/chestdnapurge start confirm`, then `/stop`. Wait for shutdown to finish and start the server once. The command creates the same file. To cancel before startup, move that file away while stopped.

An optional `/chestdnapurge scan` previews disk saves while online and may race a live save. Wait for the preview to finish before queueing. Use `/chestdnapurge status` and `/chestdnapurge report` while online.

### Monitor and verify

At startup Minecraft locks the selected world. Before reading level.dat, Purge renames the request to `STARTED.txt`, rescans, stages and verifies changes, then copies and verifies the whole world except session.lock before replacing any file. No backup is needed when nothing changes. Follow the console log or `status.txt` in the same folder. The server continues loading after completion.

Read the final `PURGE` status and the run's `changes.tsv`, `preserved.tsv` and any `unsupported.txt`. A `PARTIAL` result may have changed supported files. Review all exceptions. Verify zero active markers with a fresh scan, preferably offline using `java -jar mods/nimmerland-chestdna-purge-0.1.2-alpha.jar scan <world>`. Keep Cleanup installed until verification and archive review are complete.

### Recovery

Keep the server stopped. Never remove the mod to bypass a recovery block.

- If `RECOVERY_REQUIRED` exists, follow its instructions first. Restore the verified `backup/` over the world, check original hashes in `changes.tsv` and only then remove the recovery marker.
- If `STARTED.txt` remains, the next startup blocks instead of repeating work. Review `status.txt` and the run folder. After recovery and resolving the cause, rename it to `START_ONCE.txt` for an explicit retry. If migration already finished, move `STARTED.txt` outside the report folder and verify with a scan before proceeding.

### Coverage

The standalone JAR also accepts offline `start confirm <world>`, `status <world>` and `report <world>`. For LZ4 use the server or add Minecraft's lz4-java to the classpath and run `dev.nimm.purge.Migration`.

Only verified ChestDNA origin compounds and empty removal markers are stripped from binary NBT, including nested data, player saves, all dimensions, MCA regions and external MCC chunks. Opaque blobs, external stores and text encodings need separate review. Datapacks and configuration are backed up unchanged. Malformed NBT, unsupported codecs, links and payloads over 128 MiB stop migration.

- Sable 2.0.6 sublevels use a separate sector layout. Purge validates pointer tables and preserves them unchanged. Occupied plot records and referenced external payloads are checked for components. Missing or ambiguous sidecars, invalid pointers and unknown flags stop the pass.
- Cobbreeding pasture and player files and Aeronautics Toolgun v8/v9 NBT archives are checked. Toolgun archives are limited to 64 MiB compressed and decoded.
- See `preserved.tsv` for read-only stores. Portable Blueprints, Better Chat, admin logs and raid records get a text marker check. Suspect, invalid UTF-8 or oversized text and unknown files yield `PARTIAL` and `unsupported.txt`. A purge can still change supported files. Review these findings before removing Cleanup. Known LSS terrain caches, locks and desert temple state are excluded by path.
- `ARCHIVES PRESERVED` means active counts exclude `inventorybackups/`. The index is counted separately and IBK3 v1 frame lengths and CRCs are checked. Compressed history is not decoded. Keep the entire folder together because item hashes link the records. Even a zero active count cannot certify old backups. Before removing Cleanup, keep this folder outside the stopped world as an archive if it may contain old items. This keeps old history out of the active restore menu. Never restore old items without Cleanup and a new scan.

On a test copy, verify a post-purge scan has zero active markers and no unresolved files. Restart without the three ChestDNA mods and inspect players, vessels, containers and restored blueprints before repeating on the real world.

Build with Java 21 and Gradle 8.12.1 using `gradle clean build`.
