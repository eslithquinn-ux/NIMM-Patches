#!/usr/bin/env python3
"""Checks that every patch mod carries the NIMM patch icon, and puts it into a jar that lacks it.

  python3 tools/patch_icon.py check               all source folders of this repository
  python3 tools/patch_icon.py check a.jar b.jar   finished jars
  python3 tools/patch_icon.py stamp in.jar out.jar
"""
import re
import sys
import tomllib
import zipfile
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
ICON = (ROOT / "docs/icon.png").read_bytes()
TOML = "META-INF/neoforge.mods.toml"


def problem(read):
    """Returns what is wrong with a mod, or None. read(name) gives a file's bytes or None."""
    toml = read(TOML)
    if toml is None:
        return f"has no {TOML}"
    for mod in tomllib.loads(toml.decode())["mods"]:
        want = mod["modId"] + "_icon.png"
        if mod.get("logoFile") != want:
            return f'needs logoFile="{want}" under [[mods]]'
        if read(want) != ICON:
            return f"{want} is missing or is not docs/icon.png"
    return None


def folder_reader(folder):
    return lambda name: (folder / name).read_bytes() if (folder / name).is_file() else None


def jar_reader(jar):
    names = set(jar.namelist())
    return lambda name: jar.read(name) if name in names else None


def check(jars):
    if jars:
        found = {}
        for path in jars:
            with zipfile.ZipFile(path) as jar:
                found[path] = problem(jar_reader(jar))
    else:
        tomls = sorted(ROOT.glob(f"*/src/main/resources/{TOML}"))
        found = {t.relative_to(ROOT).parts[0]: problem(folder_reader(t.parent.parent)) for t in tomls}
    for name, wrong in found.items():
        print(f"{'WRONG' if wrong else 'ok':5} {name}{': ' + wrong if wrong else ''}")
    return 1 if any(found.values()) or not found else 0


def stamp(source, target):
    if Path(source).resolve() == Path(target).resolve():
        sys.exit("The new jar needs another path than the old one.")
    with zipfile.ZipFile(source) as jar:
        if any(re.fullmatch(r"META-INF/[^/]+\.(SF|RSA|DSA|EC)", n, re.I) for n in jar.namelist()):
            sys.exit("This jar is signed, a change would break the signature. Build it from source.")
        toml = jar.read(TOML).decode()
        mods = tomllib.loads(toml)["mods"]
        if len(mods) != 1 or "logoFile" in mods[0]:
            sys.exit("Only for jars with one mod and no icon yet. Change the source of this one.")
        icon = mods[0]["modId"] + "_icon.png"
        toml, count = re.subn(r"(?m)^\[\[mods\]\][ \t]*(\r?\n)", rf'[[mods]]\1logoFile="{icon}"\1', toml)
        if count != 1:
            sys.exit(f"Could not find the [[mods]] line in {TOML}.")
        with zipfile.ZipFile(target, "w", zipfile.ZIP_DEFLATED) as out:
            for entry in jar.infolist():
                out.writestr(entry, toml if entry.filename == TOML else jar.read(entry))
            out.writestr(zipfile.ZipInfo(icon, (1980, 2, 1, 0, 0, 0)), ICON, zipfile.ZIP_DEFLATED)
    return check([target])


if __name__ == "__main__":
    args = sys.argv[1:]
    if args[:1] == ["check"]:
        sys.exit(check(args[1:]))
    if args[:1] == ["stamp"] and len(args) == 3:
        sys.exit(stamp(args[1], args[2]))
    sys.exit(__doc__)
