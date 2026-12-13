#!/usr/bin/env python3
"""Publish changed default settings.

Edit the settings file in pack/ (pack/options.txt or a file under pack/config/), run this script, then commit
and push. Players get the new value unless they had changed that setting themselves.
It copies every player-editable file to pack/wildsdefaults/ (read by the wildsdefaults mod) and refreshes
the packwiz hashes.
"""
import hashlib, pathlib, re, shutil, tomllib

pack = pathlib.Path(__file__).resolve().parent.parent / "pack"
SKIP = {"servers.dat"}  # not a settings file


def sha(path):
    return hashlib.sha256(path.read_bytes()).hexdigest()


index = tomllib.loads((pack / "index.toml").read_text())
files = [f for f in index["files"] if not f["file"].startswith("wildsdefaults/")]
shutil.rmtree(pack / "wildsdefaults", ignore_errors=True)
for entry in [f for f in files if f.get("preserve") and f["file"] not in SKIP]:
    target = pack / "wildsdefaults" / entry["file"]
    target.parent.mkdir(parents=True, exist_ok=True)
    shutil.copyfile(pack / entry["file"], target)
    files.append({"file": "wildsdefaults/" + entry["file"]})

out = [f'hash-format = "{index["hash-format"]}"']
for entry in sorted(files, key=lambda f: f["file"]):
    out += ["", "[[files]]", f'file = "{entry["file"]}"', f'hash = "{sha(pack / entry["file"])}"']
    out += [f"{key} = true" for key in ("metafile", "preserve") if entry.get(key)]
(pack / "index.toml").write_text("\n".join(out) + "\n")

toml = (pack / "pack.toml").read_text()
toml, n = re.subn(r'(\[index\][^\[]*?\nhash = ")[0-9a-f]+(")', lambda m: m[1] + sha(pack / "index.toml") + m[2], toml)
assert n == 1, "index hash not found in pack.toml"
(pack / "pack.toml").write_text(toml)
print(f"{sum(f['file'].startswith('wildsdefaults/') for f in files)} default files published")
