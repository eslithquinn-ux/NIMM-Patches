# Nimm ChestDNA Purge 0.1.0-alpha

Temporary dedicated-server mod for Minecraft 1.21.1, NeoForge 21.1.265 and Java 21. No client install.

1. Rehearse on a copy. Keep the existing Cleanup 1.0.1-alpha patch installed if the original ChestDNA is already gone. Disable auto-restart, stop external writers and allow enough time and disk space for a full world copy plus staged changed files.
2. Install the JAR in server `mods/`. As console or a level-4 operator, run `/chestdnapurge scan`. Check `/chestdnapurge status` and `/chestdnapurge report`. This read-only preview sees disk saves and can race a live save.
3. Run `/chestdnapurge start confirm`, then `/stop`. After players and worlds close, the mod locks and rescans the saves. Before replacing any file it copies and verifies the whole world except `session.lock`. Wait for the process to finish.
4. Read `<world>.chestdnapurge/status.txt` and the run's `changes.tsv`. Review any `unsupported.txt` before uninstalling. With the server stopped, check for zero remaining markers using `java -jar mods/nimmerland-chestdna-purge-0.1.0-alpha.jar scan <world>`. Only after verification remove ChestDNA if present, Cleanup and Purge together. Restart and check inventories.

The JAR also accepts offline `start confirm <world>`, `status <world>` and `report <world>`. For LZ4 use the server or add Minecraft's lz4-java to the classpath and run `dev.nimm.purge.Migration`.

Only verified ChestDNA origin compounds and empty removal markers are stripped from binary NBT, including nested data, player saves, all dimensions, MCA regions and external MCC chunks. Opaque blobs, external stores and text encodings need separate review. Datapacks and configuration are backed up unchanged. Malformed NBT, unsupported codecs, links and payloads over 128 MiB stop migration.

If interrupted, keep the server stopped. If `RECOVERY_REQUIRED` exists, restore that run's verified `backup/` over the world, check the original hashes in `changes.tsv` and only then remove the marker. Without a marker, rescan before retrying. Keep backups outside the active world.

Build with Java 21 and Gradle 8.12.1 using `gradle clean build`.
