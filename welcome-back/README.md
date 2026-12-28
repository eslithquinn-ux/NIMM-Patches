<p align="center">
  <img src="../docs/icon.png" alt="NIMM Patches icon" width="128">
</p>

# Nimmerland Welcome Back 0.1.0

At the first start of a new Nimmerland, the game finds your older one and asks if it should bring your things over. One click on **Yes**, and they are there.

**Goes on the client only.** The server doesn't need it, and nobody has to have it to join.

## What comes along

- keybinds and settings (`options.txt`)
- explored map and waypoints (`xaero`)
- server list, if the new Nimmerland has none yet
- schematics, screenshots and singleplayer worlds

Mods, `config` and resource packs always come from the new pack. If the disk is too full, screenshots and singleplayer worlds stay behind, and the game says so.

## Good to know

- Your old Nimmerland is only read, never changed.
- It asks once, and only in a game folder that hasn't been on a server or in a world. In your present game it does nothing.
- Found more than one? The button **Not this one** shows the next. The newest comes first.
- It looks beside the new instance and in the usual folders of Prism Launcher, the Modrinth App and CurseForge. An older pack counts as Nimmerland if one of our mods is in it.
- To be asked again in a new folder, delete `config/nimmerland_welcome_back.txt`.

## Speed

It runs only at the title screen of the first start. After that it has no part in the game anymore, so it costs nothing while you play. The files are copied in the background.

## Build

`gradle build` also runs the test of the search and the copying.
