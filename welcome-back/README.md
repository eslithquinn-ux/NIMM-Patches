<p align="center">
  <img src="../docs/icon.png" alt="NIMM Patches icon" width="128">
</p>

# Nimmerland Welcome Back 0.2.0

At the first start of a new Nimmerland, the game finds your older one and asks if it should bring your things over. One click on **Yes**, and they are there.

**Goes on the client only.** The server doesn't need it, and nobody has to have it to join.

## What comes along

- keybinds and settings (`options.txt`)
- explored map and waypoints (`xaero`)
- server list, if the new Nimmerland has none yet
- resource packs you added yourself, switched on in the same order as before
- shader packs with their settings
- schematics, screenshots and singleplayer worlds

Mods and `config` always come from the new pack. So does Nimm-Resources: older copies of it stay behind, and the new one stays on top of all other packs. Packs the new Nimmerland already has are not replaced. If the disk is too full, resource packs, shader packs, screenshots or singleplayer worlds stay behind, and the game says which.

Shaders are off at first, also if they were on before. The shader you used last is already chosen, so you only have to switch shaders on in the video settings.

## Good to know

- Your old Nimmerland is only read, never changed.
- It asks once, and only in a game folder that hasn't been on a server or in a world. In your present game it does nothing.
- Found more than one? The button **Not this one** shows the next. The newest comes first.
- It looks beside the new instance and in the usual folders of Prism Launcher, the Modrinth App and CurseForge. An older pack counts as Nimmerland if one of our mods is in it.
- To be asked again in a new folder, delete `config/nimmerland_welcome_back.txt`.

## Speed

It runs only at the title screen of the first start. After that it has no part in the game anymore, so it costs nothing while you play. The files are copied in the background. If you had resource packs of your own switched on, the game loads its resources once more afterwards, with the usual loading bar.

## Build

`gradle build` also runs the test of the search and the copying.
