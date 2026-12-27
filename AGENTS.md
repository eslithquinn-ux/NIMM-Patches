# Rules for NIMM Patches

For everyone who works in this repository, people and AI assistants alike.

## Every patch mod carries the NIMM patch icon

The icon is [`docs/icon.png`](docs/icon.png). No patch mod is pushed, released, handed over or installed without it.

1. Copy `docs/icon.png` unchanged to `<folder>/src/main/resources/<modid>_icon.png`. Do not draw a new one, and do not resize or recolour it.
2. In `src/main/resources/META-INF/neoforge.mods.toml`, put this line right under `[[mods]]`. Further down it would belong to another section and the game would not show the icon.

   ```toml
   [[mods]]
   logoFile="<modid>_icon.png"
   ```

3. Check the source folders, then the finished jar. Both must say `ok`. It needs Python 3.11 or newer and nothing else.

   ```sh
   python3 tools/patch_icon.py check
   python3 tools/patch_icon.py check path/to/the.jar
   ```

If only a finished jar of our own exists, without source (Berry Pouch Integration, Snowstorm Guard, ChestDNA Cleanup), this writes a copy with the icon. Nothing else in the jar changes:

```sh
python3 tools/patch_icon.py stamp old.jar new.jar
```

- **Data and resource packs** (Mounts Unified): the picture is `pack.png` next to `pack.mcmeta`. Use `docs/icon.png` for it in the next version.
- **Patched copies of other people's mods** (MCA Reborn × Easy Villagers, Incendium) keep the icon and the credits of their authors.

## Every change

- Update the patch's own README, and the table in the main [README](README.md) when a patch is new or its version changes.
- Test it for server lag before it goes live.
- State where it belongs: client, server or both. Put it on the live server only when Es says so.
