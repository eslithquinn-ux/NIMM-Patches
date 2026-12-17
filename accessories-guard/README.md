# Nimmerland Accessories Guard 0.2.0

Server-side patch for Minecraft 1.21.1, Java 21 and NeoForge 21.1.265. Tested with Accessories 1.1.0-beta.54+1.21.1, Accessories Compatibility Layer 0.1.13, Curios 9.6.1 and owo 0.12.15.6-beta.1+1.21.

Stop the server, back up the world, replace Guard 0.1.0 with `nimmerland-accessories-guard-0.2.0.jar` in the server's `mods/` directory and restart. Keep your existing Accessories dependencies. Clients do not need Guard.

If the screen reports a mismatch, dismiss the error, put down any cursor item and run **`/accessoriesguard resync`**. Open Accessories again. Any player can refresh their own data once every 60 server ticks. Recovery uses the normal close path for a lingering self menu and refuses other menus. It never forces a screen open.

## What changed

Both variants reject a different accessory slot count on the client. A negative resize still retains the actual inventory size and logs once per negative episode. When the retained size has not changed, Accessories can drop that update from its incremental sync queue. This can leave an existing mismatch unresolved. The original cause of the intermittent mismatch has not been isolated.

Guard sends the native full holder snapshot to the owner after slot construction and before NeoForge sends the open payload. This includes actual sizes, equipment, cosmetics, modifiers and display preferences. It leaves access checks, target-entity menus and client validation alone. Repeated opens within 10 ticks are coalesced, with one extra refresh for a changed count and a fresh window in another dimension. No polling, retries or new network channel.

## Build and verification

Put the four dependency JARs above in `libs/`. With Gradle 8.12.1 and Java 21 run `gradle build` and `gradle -PgameTests runGuardTest` here. Tests use an isolated dedicated server under `build/guard-test/`. The JAR excludes test classes and third-party libraries.

The GameTest captures packet order, feeds real open data into both menu factories and restores a deliberately stale second server-side holder. It exercises rapid ring changes, negative and positive modifiers, equipment and cosmetics, cursor protection, self recovery, unrelated menus, throttling and Nether travel.

Before deployment, test both visible screens with an unmodified client on a staging server. Toggle unused slots, rapidly equip and remove actual modifier items, cross dimensions, switch variants and verify cursor, crafting grid, equipment and cosmetics after closing. Check recovery without relogging and confirm a second player receives no private snapshot. Incompatible client slot definitions may still fail validation.
