#!/usr/bin/env python3
"""Check collection/ and build the site into _site/.

Usage: python3 scripts/build.py [--check | --add-addresses]
--check only validates. --add-addresses first lists new artists and works in
collection/addresses.txt; it never takes one off. Uses the standard library only.
"""
import base64
import hashlib
import json
import re
import shutil
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
SITE, OUT = ROOT / "site", ROOT / "_site"
SLUG = re.compile(r"[a-z0-9]+(-[a-z0-9]+)*")
HTTPS = re.compile(r"https://[^\s\"'<>]+", re.I)  # the app drops any other link
OPEN_LICENCE = re.compile(r"Public domain|CC0|CC BY(-SA)? \d\.\d")
ONE_YEAR = re.compile(r"(?:c\. )?(\d{4})")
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


def no_duplicates(pairs):
    """JSON keeps only the last of two equal keys, so a painting could vanish unseen."""
    keys = [k for k, _ in pairs]
    twice = sorted({k for k in keys if keys.count(k) > 1})
    if twice:
        raise ValueError(f"written twice: {', '.join(twice)}")
    return dict(pairs)


def is_text(value):
    return isinstance(value, str) and bool(value.strip())


def is_link(value):
    return isinstance(value, str) and bool(HTTPS.fullmatch(value))


def check_artist(aid, artist, works):
    errors = []
    if not SLUG.fullmatch(aid):
        errors.append(f"{aid}: bad artist slug")
    for key in ("name", "sortName", "nationality"):
        if not is_text(artist.get(key)):
            errors.append(f"{aid}: missing {key}")
    for key in ("born", "died"):
        if type(artist.get(key)) is not int:
            errors.append(f"{aid}: {key} should be a year, not {artist.get(key)!r}")
    if artist.get("status") not in ("details", "browsing"):
        errors.append(f"{aid}: bad status {artist.get('status')!r}")
    for link in artist.get("links", []):
        if not is_link(link.get("url")):
            errors.append(f"{aid}: bad link {link.get('url')!r}")
    cover = artist.get("cover")
    if cover and works.get(cover, {}).get("status", "hidden") == "hidden":
        errors.append(f"{aid}: cover {cover} is missing or hidden")
    return errors


def check_work(wid, w, artist, subjects, images):
    errors = []
    if not SLUG.fullmatch(wid.split("/")[1]):
        errors.append(f"{wid}: bad work slug")
    for key in ("title", "year"):
        if not is_text(w.get(key)):
            errors.append(f"{wid}: missing {key}")
    status = w.get("status")
    if status not in ("browsing", "gallery", "hidden"):
        errors.append(f"{wid}: bad status {status!r}")
    if w.get("attribution") not in ("by", "attributed"):
        errors.append(f"{wid}: bad attribution {w.get('attribution')!r}")
    if w.get("subject") not in subjects:
        errors.append(f"{wid}: unknown subject {w.get('subject')!r}")
    if type(w.get("rank")) is not int:
        errors.append(f"{wid}: bad rank {w.get('rank')!r}")

    sort_year, born, died = w.get("sortYear"), artist.get("born"), artist.get("died")
    if type(sort_year) is not int:
        errors.append(f"{wid}: sortYear should be a year, not {sort_year!r}")
    else:
        if type(born) is int and type(died) is int and not born <= sort_year <= died:
            errors.append(f"{wid}: sortYear {sort_year} is outside the artist's life, {born}-{died}")
        one = ONE_YEAR.fullmatch(str(w.get("year")))
        if one and int(one[1]) != sort_year:
            errors.append(f"{wid}: year says {w['year']}, sortYear says {sort_year}")

    source = w.get("source", {})
    licence = source.get("licence", "")
    for key in ("pageUrl", "imageUrl"):
        if not is_link(source.get(key)):
            errors.append(f"{wid}: bad source.{key} {source.get(key)!r}")
    if licence.startswith("CC BY") and not (source.get("credit") and is_link(source.get("licenceUrl"))):
        errors.append(f"{wid}: {licence} needs source.credit and source.licenceUrl")
    may_publish = OPEN_LICENCE.fullmatch(licence) or source.get("approved")

    if status == "gallery" and not w.get("display"):
        errors.append(f"{wid}: in Gallery without a display picture")
    if status != "hidden" and may_publish and not w.get("thumb"):
        errors.append(f"{wid}: its thumbnail is gone from the record")
    for kind in ("thumb", "display"):
        pic = w.get(kind)
        if not pic:
            continue
        if status == "hidden":
            errors.append(f"{wid}: hidden but still has {kind}")
        if not licence or not may_publish:
            errors.append(f"{wid}: has {kind} but its licence isn't confirmed or approved by the owner")
        if pic.get("path") != f"{wid}/{kind}.webp":
            errors.append(f"{wid}: {kind} path should be {wid}/{kind}.webp")
            continue
        file = images / pic["path"]
        if not file.is_file():
            errors.append(f"{wid}: {kind} file is missing")
        elif webp_size(file) != (pic.get("w"), pic.get("h")):
            errors.append(f"{wid}: {kind} is {webp_size(file)}, the record says {pic.get('w')}x{pic.get('h')}")
    return errors


def addresses_of(artists):
    return {a["id"] for a in artists} | {f"{a['id']}/{slug}" for a in artists for slug in a["works"]}


def check_addresses(root, artists):
    """collection/addresses.txt lists every page there has ever been, so none can go unnoticed."""
    listed = set((root / "collection" / "addresses.txt").read_text("utf-8").split())
    there = addresses_of(artists)
    return [f"{a}: its record is gone or its address changed. Put it back. Only if the owner asked for the "
            "removal, delete its line from collection/addresses.txt" for a in sorted(listed - there)] + [
            f"{a}: new, so run python3 scripts/build.py --add-addresses" for a in sorted(there - listed)]


def load(root=ROOT):
    errors, artists, used = [], [], set()
    images = root / "site" / "images"
    settings = json.loads((root / "collection" / "settings.json").read_text("utf-8"))
    for path in sorted((root / "collection" / "artists").glob("*.json")):
        aid = path.stem
        try:
            doc = json.loads(path.read_text("utf-8"), object_pairs_hook=no_duplicates)
        except ValueError as e:
            errors.append(f"{path.name}: {e}")
            continue
        artist, works = doc["artist"], doc["works"]
        errors += check_artist(aid, artist, works)
        for slug, w in works.items():
            errors += check_work(f"{aid}/{slug}", w, artist, settings["subjects"], images)
            used |= {images / w[kind]["path"] for kind in ("thumb", "display") if w.get(kind, {}).get("path")}
        artists.append({"id": aid, "artist": artist, "works": works})
    for file in images.rglob("*"):
        if file.is_file() and file not in used:
            errors.append(f"{file.relative_to(root)}: no record uses this picture")
    return {"settings": settings, "artists": artists}, errors


def add_addresses(root, artists):
    path = root / "collection" / "addresses.txt"
    listed = set(path.read_text("utf-8").split())
    new = addresses_of(artists) - listed
    path.write_text("\n".join(sorted(listed | new)) + "\n", "utf-8")
    print(f"{len(new)} new addresses listed")


def allow_script(html):
    """Name the page's only script in its content security policy, by its hash."""
    scripts = re.findall(r"<script>(.*?)</script>", html, re.S)
    if len(scripts) != 1 or html.count("SCRIPT_HASH'") != 1:
        sys.exit("site/index.html should have one script and one SCRIPT_HASH")
    digest = base64.b64encode(hashlib.sha256(scripts[0].encode()).digest()).decode()
    return html.replace("SCRIPT_HASH'", f"sha256-{digest}'")


def main():
    data, errors = load()
    if "--add-addresses" in sys.argv:
        add_addresses(ROOT, data["artists"])
    errors += check_addresses(ROOT, data["artists"])
    works = sum(len(a["works"]) for a in data["artists"])
    print(f"{len(data['artists'])} artists, {works} works")
    if errors:
        sys.exit("\n".join(errors))
    if len(sys.argv) > 1:
        return
    shutil.rmtree(OUT, ignore_errors=True)
    shutil.copytree(SITE, OUT)
    page = OUT / "index.html"
    page.write_text(allow_script(page.read_text("utf-8")), "utf-8")
    (OUT / "data").mkdir()
    (OUT / "data" / "collection.json").write_text(
        json.dumps(data, ensure_ascii=False, separators=(",", ":")), "utf-8")
    size = sum(f.stat().st_size for f in OUT.rglob("*") if f.is_file())
    print(f"_site is {size / 1e6:.1f} MB")
    if size > MAX_SITE_BYTES:
        sys.exit("The site is over the 1 GB limit of GitHub Pages")


if __name__ == "__main__":
    main()
