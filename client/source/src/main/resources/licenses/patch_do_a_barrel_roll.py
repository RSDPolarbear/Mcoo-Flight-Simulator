"""Reproduce the nested Do a Barrel Roll jar shipped inside Mcoo Flight Simulator.

The bundled `do_a_barrel_roll-3.8.4+26.2.jar` is upstream Do a Barrel Roll 3.8.4
with exactly one change: the `entrypoints.modmenu` entry is removed from
`fabric.mod.json`, so ModMenu no longer exposes DaBR's own config screen.
Every other file in the nested jar is byte-identical to upstream.

This script is the corresponding source of that modification. It edits the jar
in place, the same way it was originally applied.

Usage:
    python patch_do_a_barrel_roll.py <upstream do_a_barrel_roll-3.8.4+26.2.jar>

Reference copy of the patched metadata: do_a_barrel_roll-fabric.mod.json
Upstream source: https://github.com/enjarai/do-a-barrel-roll
"""

import json
import shutil
import sys
import zipfile


def main(argv):
    if len(argv) != 2:
        print(__doc__)
        return 2

    path = argv[1]
    tmp = path + ".tmp"
    removed = None

    with zipfile.ZipFile(path, "r") as zin, zipfile.ZipFile(tmp, "w", zipfile.ZIP_DEFLATED) as zout:
        for item in zin.infolist():
            data = zin.read(item.filename)
            if item.filename == "fabric.mod.json":
                mod = json.loads(data.decode("utf-8"))
                removed = mod.get("entrypoints", {}).pop("modmenu", None)
                data = json.dumps(mod, ensure_ascii=False, indent=2).encode("utf-8")
            zout.writestr(item, data)

    if removed is None:
        print("upstream jar has no modmenu entrypoint; nothing to patch")
        return 1

    shutil.move(tmp, path)
    print("removed modmenu entrypoint:", removed)
    print("patched:", path)
    return 0


if __name__ == "__main__":
    raise SystemExit(main(sys.argv))
