#!/usr/bin/env python3
"""Check collection/, and build the site into _site/ and the collection into _data/collection.json.

Usage: python3 scripts/build.py [--check | --add-addresses | --preview]
--check only validates. --add-addresses first lists new artists and works in
collection/addresses.txt; it never takes one off. --preview builds a site that reads
the collection from this computer instead of the published one. Pictures always come
from the bucket. Uses the standard library only.
"""
import base64
import hashlib
import json
import re
import shutil
import sys
from pathlib import Path
from urllib.parse import quote

ROOT = Path(__file__).resolve().parent.parent
SITE, OUT, DATA = ROOT / "site", ROOT / "_site", ROOT / "_data"
BUCKET = "artwork-collector.firebasestorage.app"
FILES = f"https://firebasestorage.googleapis.com/v0/b/{BUCKET}/o/"
COLLECTION = "v1/collection.json"  # a change that would break an app in use goes to v2/
SLUG = re.compile(r"[a-z0-9]+(-[a-z0-9]+)*")
HTTPS = re.compile(r"https://[^\s\"'<>]+", re.I)  # the app drops any other link
OPEN_LICENCE = re.compile(r"Public domain|CC0|CC BY(-SA)? \d\.\d")
ONE_YEAR = re.compile(r"(?:c\. )?(\d{4})")
PICTURE = re.compile(r"pictures/([a-z0-9-]+/[a-z0-9-]+)/(thumb|display|original)-([0-9a-f]{8})\.(webp|jpg|png)")
BOX = {"thumb": 800, "display": 2560}  # px, both sides


def webp_size(b):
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


def check_work(wid, w, artist, subjects):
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
    if w.get("lowRes", True) is not True:
        errors.append(f"{wid}: lowRes is either true or left out")
    for kind in ("thumb", "display", "original"):
        pic = w.get(kind)
        if not pic:
            continue
        if status == "hidden":
            errors.append(f"{wid}: hidden but still has {kind}")
        if not licence or not may_publish:
            errors.append(f"{wid}: has {kind} but its licence isn't confirmed or approved by the owner")
        elif kind != "thumb" and not OPEN_LICENCE.fullmatch(licence):
            errors.append(f"{wid}: has {kind}, but the owner approved only its thumbnail")
        if kind == "original" and status != "gallery":
            errors.append(f"{wid}: has original but isn't in Gallery")
        name = PICTURE.fullmatch(str(pic.get("path")))
        if not name or name[1] != wid or name[2] != kind or (kind in BOX and name[4] != "webp"):
            errors.append(f"{wid}: bad {kind} path {pic.get('path')!r}")
        if any(type(pic.get(key)) is not int or pic[key] < 1 for key in ("w", "h", "bytes")):
            errors.append(f"{wid}: {kind} needs w, h and bytes")
        elif max(pic["w"], pic["h"]) > BOX.get(kind, 10**6):
            errors.append(f"{wid}: {kind} is larger than {BOX[kind]} px")
    return errors


def pictures_of(artists):
    """Every picture that a record names, by its path."""
    return {w[kind]["path"]: w[kind] for a in artists for w in a["works"].values()
            for kind in ("thumb", "display", "original") if w.get(kind, {}).get("path")}


def check_pictures(root, artists):
    """Pictures wait in pictures/ until they are uploaded. Their names must match their content."""
    errors, named = [], pictures_of(artists)
    for file in sorted(f for f in (root / "pictures").rglob("*") if f.is_file()):
        path = file.relative_to(root).as_posix()
        name, content = PICTURE.fullmatch(path), file.read_bytes()
        if not name:
            errors.append(f"{path}: bad picture name")
            continue
        if hashlib.sha256(content).hexdigest()[:8] != name[3]:
            errors.append(f"{path}: the name doesn't match the picture")
        pic = named.get(path)
        if pic and pic.get("bytes") != len(content):
            errors.append(f"{path}: is {len(content)} bytes, the record says {pic.get('bytes')}")
        if pic and name[4] == "webp" and webp_size(content) != (pic.get("w"), pic.get("h")):
            errors.append(f"{path}: is {webp_size(content)}, the record says {pic.get('w')}x{pic.get('h')}")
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
    errors, artists = [], []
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
            errors += check_work(f"{aid}/{slug}", w, artist, settings["subjects"])
        artists.append({"id": aid, "artist": artist, "works": works})
    return {"settings": settings, "artists": artists}, errors


def add_addresses(root, artists):
    path = root / "collection" / "addresses.txt"
    listed = set(path.read_text("utf-8").split())
    new = addresses_of(artists) - listed
    path.write_text("\n".join(sorted(listed | new)) + "\n", "utf-8")
    print(f"{len(new)} new addresses listed")


def fill_in(text, preview):
    """Put the addresses of the bucket into the page and the service worker."""
    collection = "data/collection.json" if preview else FILES + quote(COLLECTION, safe="") + "?alt=media"
    return text.replace("%FILES%", FILES).replace("%COLLECTION%", collection)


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
    errors += check_addresses(ROOT, data["artists"]) + check_pictures(ROOT, data["artists"])
    works = sum(len(a["works"]) for a in data["artists"])
    print(f"{len(data['artists'])} artists, {works} works")
    if errors:
        sys.exit("\n".join(errors))
    preview = "--preview" in sys.argv
    if len(sys.argv) > 1 and not preview:
        return
    DATA.mkdir(exist_ok=True)
    collection = DATA / "collection.json"
    collection.write_text(json.dumps(data, ensure_ascii=False, separators=(",", ":")), "utf-8")
    shutil.rmtree(OUT, ignore_errors=True)
    shutil.copytree(SITE, OUT)
    page, worker = OUT / "index.html", OUT / "sw.js"
    page.write_text(allow_script(fill_in(page.read_text("utf-8"), preview)), "utf-8")
    worker.write_text(fill_in(worker.read_text("utf-8"), preview), "utf-8")
    if preview:
        (OUT / "data").mkdir()
        shutil.copy(collection, OUT / "data")


if __name__ == "__main__":
    main()
