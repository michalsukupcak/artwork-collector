"""Make the app's pictures from fetched images.

Usage: python3 -I process_images.py <fetched_dir> <out_dir> browsing|gallery
Needs Pillow. Reads manifest.json from fetch_images.py.
Writes <artist>/<work>/<kind>-<hash>.<ext> and records/<artist>.json, which holds the picture fields of each record.

Kinds: thumb and display (WebP), and for gallery also original, the fetched file unchanged.
An item can also have:
  "size": [w, h]            real size of the source, when the fetched copy was enlarged: nothing is made larger
  "trim": [l, t, r, b]      fractions to cut off each side: a frame, wall or margin, never the painting
"""
import hashlib, io, json, sys
from concurrent.futures import ProcessPoolExecutor
from pathlib import Path
from PIL import Image, ImageCms, ImageOps

Image.MAX_IMAGE_PIXELS = 400_000_000  # museum scans are large
BOX = {"thumb": (800, 82), "display": (2560, 88)}  # longest side in px, WebP quality
LOW_RES = 1200  # px on the long side
ORIGINAL_EXT = {"JPEG": "jpg", "PNG": "png", "WEBP": "webp"}
SRGB = ImageCms.createProfile("sRGB")


def to_srgb(im):
    icc = im.info.get("icc_profile")
    if icc:
        try:
            im = ImageCms.profileToProfile(im, ImageCms.ImageCmsProfile(io.BytesIO(icc)), SRGB, outputMode="RGB")
        except Exception:
            pass
    return im.convert("RGB")


def save(out, work_id, kind, ext, data, size):
    path = f"{work_id}/{kind}-{hashlib.sha256(data).hexdigest()[:8]}.{ext}"
    (out / path).parent.mkdir(parents=True, exist_ok=True)
    (out / path).write_bytes(data)
    return {"path": "pictures/" + path, "w": size[0], "h": size[1], "bytes": len(data)}


def encode(im, fmt, **options):
    buf = io.BytesIO()
    im.save(buf, fmt, **options)
    return buf.getvalue()


def make(item, src, out, mode):
    """Writes one work's pictures and returns the fields for its record."""
    file, out = Path(src) / item["file"], Path(out)
    fields = {}
    with Image.open(file) as opened:
        fmt = opened.format
        im = to_srgb(ImageOps.exif_transpose(opened))
    if mode == "gallery":
        if fmt in ORIGINAL_EXT:
            fields["original"] = save(out, item["id"], "original", ORIGINAL_EXT[fmt], file.read_bytes(), im.size)
        else:
            fields["original"] = save(out, item["id"], "original", "jpg", encode(im, "JPEG", quality=95), im.size)
    real = max(item.get("size") or im.size) / max(im.size)  # below 1 if the fetched copy was enlarged
    if item.get("trim"):
        left, top, right, bottom = item["trim"]
        w, h = im.size
        im = im.crop((round(w * left), round(h * top), round(w * (1 - right)), round(h * (1 - bottom))))
    limit = round(max(im.size) * min(real, 1))
    for kind in ("display", "thumb"):
        box, quality = BOX[kind]
        box = min(box, limit)
        im.thumbnail((box, box), Image.Resampling.LANCZOS)  # fits the box, keeps proportions, never crops
        fields[kind] = save(out, item["id"], kind, "webp", encode(im, "WEBP", quality=quality, method=4), im.size)
    if limit < LOW_RES:
        fields["lowRes"] = True
    return fields


def main(src, out, mode):
    if mode not in ("browsing", "gallery"):
        sys.exit("The last argument is browsing or gallery")
    items = json.loads((Path(src) / "manifest.json").read_text())
    records, failed = {}, []
    with ProcessPoolExecutor() as pool:
        for item, job in [(i, pool.submit(make, i, src, out, mode)) for i in items]:
            artist, work = item["id"].split("/")
            try:
                records.setdefault(artist, {})[work] = job.result()
            except Exception as e:
                failed.append({"id": item["id"], "file": item["file"], "error": str(e)})
    folder = Path(out) / "records"
    folder.mkdir(parents=True, exist_ok=True)
    for artist, works in records.items():
        (folder / f"{artist}.json").write_text(json.dumps(works, indent=1, ensure_ascii=False))
    (Path(out) / "failed.json").write_text(json.dumps(failed, indent=1))
    print(f"{sum(map(len, records.values()))} ok, {len(failed)} failed")


if __name__ == "__main__":
    main(*sys.argv[1:4])
