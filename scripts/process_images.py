"""Resize fetched images to WebP.

Usage: python3 -I process_images.py <fetched_dir> <out_dir> thumb|display
Needs Pillow. Reads manifest.json from fetch_images.py.
"""
import io, json, sys
from pathlib import Path
from PIL import Image, ImageCms, ImageOps

BOX = {"thumb": 500, "display": 2000}
QUALITY = {"thumb": 82, "display": 86}
SRGB = ImageCms.createProfile("sRGB")

def to_srgb(im):
    icc = im.info.get("icc_profile")
    if icc:
        try:
            im = ImageCms.profileToProfile(im, ImageCms.ImageCmsProfile(io.BytesIO(icc)), SRGB, outputMode="RGB")
        except Exception:
            pass
    return im.convert("RGB")

def main(src, out, mode):
    src, out, box = Path(src), Path(out), BOX[mode]
    report = {"ok": [], "failed": []}
    for item in json.loads((src / "manifest.json").read_text()):
        try:
            with Image.open(src / item["file"]) as im:
                im = ImageOps.exif_transpose(im)
                orig = im.size
                im = to_srgb(im)
                im.thumbnail((box, box), Image.Resampling.LANCZOS)  # fits the box, keeps proportions, never crops
                dest = out / item["id"] / f"{mode}.webp"
                dest.parent.mkdir(parents=True, exist_ok=True)
                im.save(dest, "WEBP", quality=QUALITY[mode], method=6)
                report["ok"].append({"id": item["id"], "source_px": orig, "out_px": im.size,
                                     "bytes": dest.stat().st_size, "path": str(dest.relative_to(out))})
        except Exception as e:
            report["failed"].append({"id": item.get("id"), "file": item.get("file"), "error": str(e)})
    (out / f"report-{mode}.json").write_text(json.dumps(report, indent=1))
    print(f"{len(report['ok'])} ok, {len(report['failed'])} failed")

if __name__ == "__main__":
    main(*sys.argv[1:4])
