#!/usr/bin/env python3
"""Check collection/ and build the site into _site/.

Usage: python3 scripts/build.py [--check]
--check only validates. Uses the standard library only.
"""
import json
import re
import shutil
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
SITE, OUT, IMAGES = ROOT / "site", ROOT / "_site", ROOT / "site" / "images"
SLUG = re.compile(r"[a-z0-9]+(-[a-z0-9]+)*")
MAX_SITE_BYTES = 1_000_000_000  # GitHub Pages allows 1 GB


def webp_size(path):
    b = path.read_bytes()[:30]
    if b[:4] != b"RIFF" or b[8:12] != b"WEBP":
        return None
    kind = b[12:16]
    if kind == b"VP8 ":
        return int.from_bytes(b[26:28], "little") & 0x3FFF, int.from_bytes(b[28:30], "little") & 0x3FFF
    if kind == b"VP8L":
        n = int.from_bytes(b[21:25], "little")
        return (n & 0x3FFF) + 1, ((n >> 14) & 0x3FFF) + 1
    if kind == b"VP8X":
        return int.from_bytes(b[24:27], "little") + 1, int.from_bytes(b[27:30], "little") + 1
    return None


def load():
    errors, artists, used = [], [], set()
    settings = json.loads((ROOT / "collection" / "settings.json").read_text("utf-8"))
    for path in sorted((ROOT / "collection" / "artists").glob("*.json")):
        aid, doc = path.stem, json.loads(path.read_text("utf-8"))
        artist, works = doc["artist"], doc["works"]
        if not SLUG.fullmatch(aid):
            errors.append(f"{aid}: bad artist slug")
        for key in ("name", "sortName", "born", "died"):
            if not artist.get(key):
                errors.append(f"{aid}: missing {key}")
        cover = artist.get("cover")
        if cover and works.get(cover, {}).get("status", "hidden") == "hidden":
            errors.append(f"{aid}: cover {cover} is missing or hidden")
        for slug, w in works.items():
            wid = f"{aid}/{slug}"
            if not SLUG.fullmatch(slug):
                errors.append(f"{wid}: bad work slug")
            if not w.get("title"):
                errors.append(f"{wid}: missing title")
            if w.get("status") not in ("browsing", "gallery", "hidden"):
                errors.append(f"{wid}: bad status {w.get('status')!r}")
            if w.get("subject") not in settings["subjects"]:
                errors.append(f"{wid}: unknown subject {w.get('subject')!r}")
            source = w.get("source", {})
            licence = source.get("licence", "")
            if licence.startswith("CC BY") and not (source.get("credit") and source.get("licenceUrl")):
                errors.append(f"{wid}: {licence} needs source.credit and source.licenceUrl")
            if w.get("status") == "gallery" and not w.get("display"):
                errors.append(f"{wid}: in Gallery without a display picture")
            for kind in ("thumb", "display"):
                pic = w.get(kind)
                if not pic:
                    continue
                if w["status"] == "hidden":
                    errors.append(f"{wid}: hidden but still has {kind}")
                if not licence or (licence == "unconfirmed" and not source.get("approved")):
                    errors.append(f"{wid}: has {kind} but its licence isn't confirmed or approved by the owner")
                if pic["path"] != f"{wid}/{kind}.webp":
                    errors.append(f"{wid}: {kind} path should be {wid}/{kind}.webp")
                    continue
                file = IMAGES / pic["path"]
                used.add(file)
                if not file.is_file():
                    errors.append(f"{wid}: {kind} file is missing")
                elif webp_size(file) != (pic["w"], pic["h"]):
                    errors.append(f"{wid}: {kind} is {webp_size(file)}, the record says {pic['w']}x{pic['h']}")
        artists.append({"id": aid, "artist": artist, "works": works})
    for file in IMAGES.rglob("*"):
        if file.is_file() and file not in used:
            errors.append(f"{file.relative_to(ROOT)}: no record uses this picture")
    return {"settings": settings, "artists": artists}, errors


def main():
    data, errors = load()
    works = sum(len(a["works"]) for a in data["artists"])
    print(f"{len(data['artists'])} artists, {works} works")
    if errors:
        sys.exit("\n".join(errors))
    if "--check" in sys.argv:
        return
    shutil.rmtree(OUT, ignore_errors=True)
    shutil.copytree(SITE, OUT)
    (OUT / "data").mkdir()
    (OUT / "data" / "collection.json").write_text(
        json.dumps(data, ensure_ascii=False, separators=(",", ":")), "utf-8")
    size = sum(f.stat().st_size for f in OUT.rglob("*") if f.is_file())
    print(f"_site is {size / 1e6:.1f} MB")
    if size > MAX_SITE_BYTES:
        sys.exit("The site is over the 1 GB limit of GitHub Pages")


if __name__ == "__main__":
    main()
