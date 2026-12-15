"""Rebuild v1.3.0-test from the original ZIP and the seven reference archives."""
import argparse
import copy
import hashlib
import json
import math
import zipfile
from pathlib import Path

from validate_mounts import geometry, index, inverse, key, kind, require, sub, transform

# bone, neutral-space coordinates in pixels, optionally pitch compensation
SEATS = {
'bastiodon':[('seat_2','torso',(0,22.3,10))],
'blastoise_mega':[('seat_2','shell',(11.5,46.35,12))],
'brambleghast':[('middle','body',(0,24,5.0))],
'bramblin':[('middle','bramblin',(0,19.85,0))],
'combee_female':[('middle','torso',(0,14.6,1.8))],
'combee_male':[('middle','torso',(0,14.6,1.8))],
'cosmoem':[('middle','body',(0,19.7,0))],
'doublade':[('middle','body',(0,21.5,4))],
'glimmora_mega':[('middle','bulb',(0,37.9,17))],
'gmax_corviknight':[('seat_2','torso',(0,35.6,16.75))],
'hydreigon':[('seat_2','torso',(6,14.6,12.25))],
'metagross_mega':[('seat_2','torso',(9,34.2,-3)),('seat_3','torso',(-9,34.2,-3)),('seat_4','torso',(0,34.2,9.5))],
'salamencemega':[('seat_2','waist',(0,24.8,9.5))],
'sandaconda_gigantamax':[('middle','bone',(0,33.95,16))],
'swampert':[('middle','torso',(0,22.6,-1))],
'tyrantrum':[('seat_2','torso',(0,40.5,20.5))]
}
PITCH = {"hydreigon": -60, "swampert": 5, "tyrantrum": 38,
         "salamencemega": 5, "gmax_corviknight": 40, "blastoise_mega": -10}


def build(original, references, output):
    old = index(original, full=True)
    layers = [index(path) for path in references]
    require(not old["errors"] and not any(layer["errors"] for layer in layers),
            "Check the input archives for invalid paths or JSON")
    data = old["raw"].copy()
    meta = copy.deepcopy(old["obj"]["pack.mcmeta"])
    meta["pack"]["description"] = "Nimmerland Mounts Unified v1.3.0-test | riding locator fixes"
    data["pack.mcmeta"] = json.dumps(meta, ensure_ascii=False).encode()
    providers = {path: layer for layer in layers for path in layer["obj"]}
    redundant = [path for path in old["obj"] if kind(path) in ("posers", "resolvers")
                 and providers.get(path) is layers[5]
                 and layers[5]["digests"][path] == old["digests"][path]]
    require(len(redundant) == 40, "Unexpected Nimm Resources overrides")
    for path in redundant:
        del data[path]

    models = {}
    for path in providers:
        if path.endswith(".geo.json"):
            models.setdefault(key(path), []).append(path)
    for name, plan in SEATS.items():
        paths = models.get("cobblemon:" + name + ".geo", [])
        require(len(paths) == 1 and paths[0] not in data, "Check model source for " + name)
        path = paths[0]
        model = copy.deepcopy(providers[path]["obj"][path])
        bones, transforms, locators, _ = geometry(model)
        root, = [bone["pivot"] for bone in bones.values() if not bone.get("parent")]
        for seat, bone, target in plan:
            require(seat not in locators, "Seat already present on " + name)
            point = [round(x, 5) for x in inverse(transforms[bone], sub(target, root))]
            pitch = PITCH.get(name, 0)
            value = {"offset": point, "rotation": [pitch, 0, 0]} if pitch else point
            bones[bone].setdefault("locators", {})[seat] = value
            require(math.dist(transform(transforms[bone], point), sub(target, root)) < 0.0001,
                    "Unexpected transform for " + name)
        data[path] = json.dumps(model, ensure_ascii=False, allow_nan=False, separators=(",", ":")).encode()

    with zipfile.ZipFile(output, "x") as archive:
        for path, raw in sorted(data.items()):
            entry = zipfile.ZipInfo(path, (2026, 1, 1, 0, 0, 0))
            entry.external_attr = 0o100644 << 16
            archive.writestr(entry, raw, compress_type=zipfile.ZIP_DEFLATED, compresslevel=9)
    print(hashlib.sha256(output.read_bytes()).hexdigest(), output)


if __name__ == "__main__":
    cli = argparse.ArgumentParser(description=__doc__)
    cli.add_argument("original", type=Path)
    cli.add_argument("references", nargs=7, type=Path, help="Reference archives in README order")
    cli.add_argument("--out", type=Path, default=Path("rebuilt.zip"))
    args = cli.parse_args()
    build(args.original, args.references, args.out)
