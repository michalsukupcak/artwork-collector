#!/usr/bin/env python3
"""Copy pictures and the collection to the bucket. GitHub Actions runs this (.github/workflows/publish.yml).

Usage: python3 scripts/publish.py pictures <folder> | collection
pictures uploads what is in <folder>/pictures/ and isn't in the bucket yet.
collection publishes _data/collection.json, but only if every picture it names is in the
bucket. Then it deletes pictures that no record names. The bucket keeps deleted files for 30 days.
Needs gcloud, signed in. Uses the standard library only.
"""
import gzip
import json
import subprocess
import sys
import time
import urllib.error
import urllib.request
from concurrent.futures import ThreadPoolExecutor
from datetime import datetime, timedelta, timezone
from pathlib import Path
from urllib.parse import quote, urlencode

import build

API = "https://storage.googleapis.com"
TYPES = {"webp": "image/webp", "jpg": "image/jpeg", "png": "image/png"}
FOREVER = "public, max-age=31536000, immutable"  # a changed picture gets a new name
WAIT = timedelta(days=7)  # new pictures may wait this long for their records


def call(token, method, path, body=None, content_type="application/json", tries=4):
    for n in range(tries):
        req = urllib.request.Request(API + path, body, method=method, headers={
            "Authorization": f"Bearer {token}", "Content-Type": content_type})
        try:
            with urllib.request.urlopen(req, timeout=300) as r:
                return json.loads(r.read() or b"{}")
        except urllib.error.HTTPError as e:
            if e.code not in (408, 429, 500, 502, 503, 504) or n == tries - 1:
                sys.exit(f"{method} {path}: {e.code} {e.read().decode(errors='replace')}")
        except (urllib.error.URLError, ConnectionError, TimeoutError) as e:
            if n == tries - 1:
                sys.exit(f"{method} {path}: {e}")
        time.sleep(2 ** n)


def in_bucket(token):
    """The pictures in the bucket: {path: {size, timeCreated}}."""
    found, page = {}, ""
    while True:
        query = urlencode({"prefix": "pictures/", "fields": "items(name,size,timeCreated),nextPageToken", "pageToken": page})
        answer = call(token, "GET", f"/storage/v1/b/{build.BUCKET}/o?{query}")
        found.update((o["name"], o) for o in answer.get("items", []))
        page = answer.get("nextPageToken")
        if not page:
            return found


def upload(token, name, content, **details):
    line = "artwork-collector-part"
    head = json.dumps({"name": name, **details})
    body = (f"--{line}\r\nContent-Type: application/json; charset=UTF-8\r\n\r\n{head}\r\n"
            f"--{line}\r\nContent-Type: {details['contentType']}\r\n\r\n").encode() + content + f"\r\n--{line}--".encode()
    call(token, "POST", f"/upload/storage/v1/b/{build.BUCKET}/o?uploadType=multipart", body, f"multipart/related; boundary={line}")


def missing(named, there):
    """Pictures that a record names, but that aren't in the bucket or have another size there."""
    return sorted(p for p, pic in named.items() if p not in there or int(there[p]["size"]) != pic["bytes"])


def unused(named, there, now):
    return sorted(p for p, o in there.items()
                  if p not in named and now - datetime.fromisoformat(o["timeCreated"].replace("Z", "+00:00")) > WAIT)


def publish_pictures(token, folder):
    errors = build.check_pictures(folder, [])
    if errors:
        sys.exit("\n".join(errors))
    there = in_bucket(token)
    files = [f for f in sorted((folder / "pictures").rglob("*")) if f.is_file() and f.relative_to(folder).as_posix() not in there]

    def send(file):
        upload(token, file.relative_to(folder).as_posix(), file.read_bytes(),
               contentType=TYPES[file.suffix[1:]], cacheControl=FOREVER)

    with ThreadPoolExecutor(8) as pool:
        list(pool.map(send, files))
    print(f"{len(files)} pictures uploaded, {len(there)} were there before")


def publish_collection(token):
    text = (build.DATA / "collection.json").read_bytes()
    named, there = build.pictures_of(json.loads(text)["artists"]), in_bucket(token)
    gone = missing(named, there)
    if gone:
        sys.exit(f"Nothing was published. {len(gone)} pictures are not in the bucket:\n" + "\n".join(gone[:50]))
    upload(token, build.COLLECTION, gzip.compress(text, mtime=0), contentType="application/json",
           contentEncoding="gzip", cacheControl="no-cache")
    old = unused(named, there, datetime.now(timezone.utc))
    for path in old:
        call(token, "DELETE", f"/storage/v1/b/{build.BUCKET}/o/{quote(path, safe='')}")
    print(f"Collection published with {len(named)} pictures, {len(old)} unused ones deleted")


if __name__ == "__main__":
    if sys.argv[1:] != ["collection"] and (len(sys.argv) != 3 or sys.argv[1] != "pictures"):
        sys.exit(__doc__)
    access = subprocess.run(["gcloud", "auth", "print-access-token"], check=True, capture_output=True, text=True).stdout.strip()
    if sys.argv[1] == "pictures":
        publish_pictures(access, Path(sys.argv[2]))
    else:
        publish_collection(access)
