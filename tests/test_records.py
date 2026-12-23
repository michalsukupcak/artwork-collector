"""What scripts/build.py must refuse. Run: python3 -m unittest discover tests"""
import json
import shutil
import sys
import tempfile
import unittest
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent.parent / "scripts"))
import build

THUMB = "ann-painter/the-lake/thumb.webp"


def webp(w, h):
    """The first 30 bytes of a WebP picture, which is all the check reads."""
    return (b"RIFF\0\0\0\0WEBPVP8X" + bytes(8) + (w - 1).to_bytes(3, "little") + (h - 1).to_bytes(3, "little"))


class Records(unittest.TestCase):
    def setUp(self):
        self.root = Path(tempfile.mkdtemp())
        self.addCleanup(shutil.rmtree, self.root)
        self.doc = {
            "artist": {"name": "Ann Painter", "sortName": "Painter", "born": 1800, "died": 1870,
                       "nationality": "English", "status": "browsing", "cover": "the-lake",
                       "links": [{"label": "Wikipedia", "url": "https://example.org/ann"}]},
            "works": {"the-lake": {
                "title": "The Lake", "year": "1834", "sortYear": 1834, "rank": 1, "attribution": "by",
                "subject": "landscape", "status": "browsing",
                "source": {"site": "Commons", "pageUrl": "https://example.org/lake",
                           "imageUrl": "https://example.org/lake.jpg", "licence": "Public domain"},
                "thumb": {"path": THUMB, "w": 500, "h": 400}}}}
        self.lake = self.doc["works"]["the-lake"]
        self.picture = self.root / "site" / "images" / THUMB
        self.picture.parent.mkdir(parents=True)
        self.picture.write_bytes(webp(500, 400))
        (self.root / "collection" / "artists").mkdir(parents=True)
        self.write("collection/settings.json", json.dumps({"subjects": ["landscape"]}))
        self.write("collection/addresses.txt", "ann-painter\nann-painter/the-lake\n")

    def write(self, path, text):
        (self.root / path).write_text(text, "utf-8")

    def errors(self, text=None):
        self.write("collection/artists/ann-painter.json", text or json.dumps(self.doc))
        data, errors = build.load(self.root)
        return errors + build.check_addresses(self.root, data["artists"])

    def refused(self, words, text=None):
        errors = self.errors(text)
        self.assertTrue(any(words in e for e in errors), f"{words!r} is not in {errors}")

    def test_a_good_collection_passes(self):
        self.assertEqual(self.errors(), [])

    def test_a_painting_cannot_disappear(self):
        self.doc["works"] = {}
        del self.doc["artist"]["cover"]
        shutil.rmtree(self.picture.parent)
        self.refused("ann-painter/the-lake: its record is gone")

    def test_an_artist_cannot_disappear(self):
        self.write("collection/addresses.txt", "ann-painter\nann-painter/the-lake\nbob-painter\n")
        self.refused("bob-painter: its record is gone")

    def test_an_address_cannot_change(self):
        self.doc["works"] = {"a-lake": self.lake}
        self.refused("ann-painter/the-lake: its record is gone")

    def test_listing_new_addresses_never_takes_one_off(self):
        self.write("collection/addresses.txt", "ann-painter\nann-painter/lost\n")
        self.errors()
        build.add_addresses(self.root, build.load(self.root)[0]["artists"])
        self.assertEqual((self.root / "collection/addresses.txt").read_text().split(),
                         ["ann-painter", "ann-painter/lost", "ann-painter/the-lake"])

    def test_a_painting_written_twice_is_refused(self):
        lake = json.dumps(self.lake)
        self.refused("written twice: the-lake",
                     f'{{"artist": {json.dumps(self.doc["artist"])}, "works": {{"the-lake": {lake}, "the-lake": {lake}}}}}')

    def test_a_picture_cannot_disappear(self):
        with self.subTest("from the record"):
            thumb = self.lake.pop("thumb")
            self.refused("its thumbnail is gone")
            self.lake["thumb"] = thumb
        with self.subTest("from the folder"):
            self.picture.unlink()
            self.refused("thumb file is missing")

    def test_a_hidden_painting_keeps_its_record_but_no_picture(self):
        self.lake["status"] = "hidden"
        del self.doc["artist"]["cover"]
        self.refused("hidden but still has thumb")
        del self.lake["thumb"]
        self.picture.unlink()
        self.assertEqual(self.errors(), [])

    def test_wrong_years_are_refused(self):
        for year, sort_year, words in (("1834", "1834", "should be a year"), ("1834", 1843, "sortYear says 1843"),
                                       ("c. 1834", 1835, "sortYear says 1835"), ("unknown", 1950, "outside the artist's life"),
                                       ("", 1834, "missing year")):
            with self.subTest(year=year, sort_year=sort_year):
                self.lake.update(year=year, sortYear=sort_year)
                self.refused(words)

    def test_only_safe_links_are_accepted(self):
        for url in ("http://example.org", "javascript:alert(1)", 'https://example.org/"onclick', None):
            with self.subTest(url=url):
                self.lake["source"]["pageUrl"] = url
                self.refused("bad source.pageUrl")

    def test_a_picture_needs_an_open_licence_or_the_owners_approval(self):
        source = self.lake["source"]
        for licence in ("", "unconfirmed", "CC BY-NC 4.0", "CC BY-ND 4.0"):
            with self.subTest(licence=licence):
                source.update(licence=licence, credit="Ann", licenceUrl="https://example.org/by")
                self.refused("licence isn't confirmed")
        source.update(licence="unconfirmed", approved="2026-12-22")
        self.assertEqual(self.errors(), [])

    def test_a_creative_commons_photo_names_its_photographer(self):
        self.lake["source"]["licence"] = "CC BY-SA 4.0"
        self.refused("needs source.credit")


if __name__ == "__main__":
    unittest.main()
