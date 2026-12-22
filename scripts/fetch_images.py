"""Fetch images for the Artwork Collector, one at a time.

Usage: python3 -I fetch_images.py <items.json> <new_empty_dir>
items.json: [{"id": "john-martin/the-deluge", "url": "https://..."}, ...]
Writes 001.jpg, 002.webp, ... plus manifest.json (read by the resize script) and failed.json.
"""
import json, sys, time, urllib.error, urllib.request
from pathlib import Path

UA = "ArtworkCollector/1.0 (https://github.com/michalsukupcak/artwork-collector; personal art collection)"
EXT = {"image/jpeg": "jpg", "image/png": "png", "image/webp": "webp", "image/tiff": "tif"}
PAUSE = 0.4  # seconds between requests


def get(url, tries=4):
    for n in range(tries):
        req = urllib.request.Request(url, headers={"User-Agent": UA})
        try:
            with urllib.request.urlopen(req, timeout=90) as r:
                return r.headers.get_content_type(), r.read()
        except urllib.error.HTTPError as e:
            if e.code in (429, 503) and n < tries - 1:
                ra = (e.headers.get("Retry-After") or "").strip()
                wait = int(ra) if ra.isdigit() else 30 * (n + 1)
                print(f"  {e.code}, waiting {min(wait, 300)} s", flush=True)
                time.sleep(min(wait, 300))
                continue
            raise
        except (urllib.error.URLError, ConnectionError, TimeoutError) as e:
            # resets and lost tunnels usually come from the workspace's proxy: wait, then retry
            if n < tries - 1:
                print(f"  {e}, waiting {60 * (n + 1)} s", flush=True)
                time.sleep(60 * (n + 1))
                continue
            raise


def main(items_path, out_dir):
    items = json.loads(Path(items_path).read_text())
    out = Path(out_dir)
    out.mkdir(parents=True, exist_ok=True)
    manifest, failed = [], []
    for i, it in enumerate(items, 1):
        try:
            ctype, data = get(it["url"])
            if not ctype.startswith("image/"):
                raise ValueError("not an image: " + ctype)
            name = f"{i:03d}.{EXT.get(ctype, 'bin')}"
            (out / name).write_bytes(data)
            manifest.append({**it, "file": name, "bytes": len(data)})
        except Exception as e:
            failed.append({**it, "error": str(e)})
        print(f"{i}/{len(items)} {it['id']}", flush=True)
        time.sleep(PAUSE)
    (out / "manifest.json").write_text(json.dumps(manifest, indent=1))
    (out / "failed.json").write_text(json.dumps(failed, indent=1))
    print(f"{len(manifest)} ok, {len(failed)} failed")


if __name__ == "__main__":
    main(*sys.argv[1:3])
