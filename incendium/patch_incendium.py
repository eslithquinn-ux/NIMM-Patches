#!/usr/bin/env python3
"""Build a private Nimmerland server copy from the original Incendium 5.4.4 JAR."""

import argparse
import re
from copy import copy
from hashlib import sha256
from io import BytesIO
from pathlib import Path
from zipfile import BadZipFile, ZipFile

SOURCE_SHA256 = "285a4f69fe2391f2175f7fc9316d727a39c79bdd214923c59284d569bce656f4"
# Hash of sorted filenames and uncompressed entry hashes from the tested build.
CONTENT_SHA256 = "a58108c14e284ad380d624983cd2010b1a5bf3a586046540d31ad1f3867be814"
OUTPUT = "Incendium_1.21.x_v5.4.4-Nimmerland-v1.0.0-test.jar"


def path(name):
    return f"data/incendium/function/{name}.mcfunction"


def edits(source):
    def read(name):
        return source.read(path(name)).decode("utf-8")

    changes = {}
    sentry = "entity/sentry/"
    main = read(sentry + "main")
    life = read(sentry + "life")

    # Preserve the original selectors as fallbacks for unusual entity offsets.
    tail = main[main.rindex("as @e["):]
    marker = tail.split()[1]
    near_marker = marker.replace("limit=", "distance=..4,limit=")
    main = main[:-len(tail)] + "run function incendium:entity/sentry/lookup"
    guard = ("# No attack targets or particle recipients beyond this distance.\n"
             "execute unless entity @a[distance=..520,limit=1] run return 0\n\n")
    changes[sentry + "main"] = main.replace("\n\n", "\n\n" + guard, 1)
    changes[sentry + "lookup"] = (
        "# Remain at the sentry's eyes, even when executing as the marker.\n"
        f"execute as {near_marker} run return run function incendium:entity/sentry/life\n"
        f"execute {tail}\n"
    )

    yaw, = (line for line in life.splitlines() if "type=blaze" in line)
    blaze = yaw.split()[-2]
    near_blaze = blaze.replace("limit=", "distance=..4,limit=")
    changes[sentry + "yaw"] = (
        f"execute as {near_blaze} run return run data get entity @s Rotation[0]\n"
        f"return run data get entity {blaze} Rotation[0]\n"
    )
    life = life.replace(yaw, yaw.split(" run ")[0] + " run function incendium:entity/sentry/yaw")
    life = re.sub(r"^# .*rotation.*$", "execute unless score @s in.sentry_totems matches 1.. run return 0",
                  life, flags=re.MULTILINE)
    changes[sentry + "life"] = re.sub(
        r"if entity @s\[scores=\{in\.sentry_totems=(\d+\.\.)\}\]",
        r"if score @s in.sentry_totems matches \1", life
    )

    # Keep the original ID assignment and rollover routine. Decode all 15 bits
    # without repeatedly modifying the entity's own score.
    eid = "technical/entity_id/"
    changes["player/init"] = read("player/init").replace(eid + "init", eid + "check")
    changes[eid + "check"] = read(eid + "check").replace("32768..", "32767..")
    init = read(eid + "init").split("# Get bit")[0]
    init += "# Decode from high to low. Clear obsolete tags on entities unloaded at rollover.\n"
    init += "scoreboard players operation #val in.dummy = @s in.eid\n"
    for index in reversed(range(15)):
        bit = 1 << index
        tag = f"in.eid_{index}"
        test = "execute if score #val in.dummy matches "
        init += f"{test}{bit}.. run tag @s add {tag}\n"
        init += f"{test}..{bit - 1} if entity @s[tag={tag}] run tag @s remove {tag}\n"
        if index:
            init += f"{test}{bit}.. run scoreboard players remove #val in.dummy {bit}\n"
    changes[eid + "init"] = init

    # Select eligible entities once for both shield effects.
    clock = read("clocks/main").splitlines(keepends=True)
    first = next(i for i, line in enumerate(clock) if "in.cd_shield" in line)
    changes["clocks/main"] = "".join(clock[:first]) + (
        "execute as @e[scores={in.cd_shield=1..}] run function incendium:player/shield_clear\n"
    )
    changes["player/shield_clear"] = "".join(
        f"execute if predicate incendium:holding/{shield}_shield run effect clear @s {effect}\n"
        for shield, effect in (("radiation", "poison"), ("necrotic", "wither"))
    )
    for name in ("player/main", "hovering_inferno/spell/detonate"):
        body = re.sub(r"^.*in\.(?:immunity|prism|spell_card)\b.*\n", "", read(name), flags=re.MULTILINE)
        changes[name] = re.sub(
            r"unless entity @s\[scores=\{(in\.cd_\w+)=-1\.\.\}\]",
            r"unless score @s \1 matches -1..", body
        )
    for branch in ("branch", "branch_obs"):
        name = "item/sentrys_wrath/short_lightning/" + branch
        changes[name] = read(name).replace("incendium:short_lightning/",
                                           "incendium:item/sentrys_wrath/short_lightning/")
    return {path(key): value.encode("utf-8") for key, value in changes.items()}


def build(data):
    if sha256(data).hexdigest() != SOURCE_SHA256:
        raise ValueError("Use the original, unmodified Incendium 5.4.4 JAR. SHA-256 mismatch.")
    result = BytesIO()
    with ZipFile(BytesIO(data)) as source, ZipFile(result, "w") as out:
        changes = edits(source)
        out.comment = source.comment
        for entry in source.infolist():
            content = changes.pop(entry.filename, None)
            if content is None:
                content = source.read(entry)
            out.writestr(copy(entry), content, compresslevel=9)
        for name in sorted(changes):
            entry = copy(source.getinfo(path("entity/sentry/main")))
            entry.filename = name
            out.writestr(entry, changes[name], compresslevel=9)

    # Reading every member also checks the ZIP CRC. Ignore zlib version differences.
    digest = sha256()
    with ZipFile(result) as built:
        for name in sorted(built.namelist()):
            digest.update(name.encode("utf-8") + b"\0" + sha256(built.read(name)).digest())
    if digest.hexdigest() != CONTENT_SHA256:
        raise ValueError("Output differs from the tested build. No file written.")
    return result.getvalue()


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("original", type=Path, help="Path to the unmodified JAR outside mods/")
    parser.add_argument("--check", action="store_true", help="Build and verify in memory only")
    args = parser.parse_args()
    output = args.original.with_name(OUTPUT)
    try:
        data = build(args.original.read_bytes())
        if args.check:
            print("Verified all entries against the tested build. No file written.")
            return
        with output.open("xb") as target:
            try:
                target.write(data)
                target.flush()
            except BaseException:
                target.close()
                output.unlink()
                raise
    except (OSError, ValueError, BadZipFile) as exc:
        parser.error(str(exc))
    print(f"Verified and saved {output}\nSHA-256 {sha256(data).hexdigest()}")


if __name__ == "__main__":
    main()
