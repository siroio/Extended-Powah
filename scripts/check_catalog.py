"""Compare all embedded item and recipe PNGs against the catalog."""
import base64
import hashlib
import json
import re
import sys
from collections import Counter
from pathlib import Path
from components import build, RES, RANKS, DATA

catalog = Path(__file__).resolve().parents[1] / "docs/catalog"
index = (catalog / "index.html").read_text(encoding="utf-8")
entries = json.loads(re.search(r"const entries = (\[.*?\n\])", index, re.S)[1])
assert len(entries) == len({row[0] for row in entries}) == 971
data = build()
assert data == json.loads((RES/"extendedpowah-components.json").read_text())
assert [r[0] for r in entries[665:]] == [p["id"] for p in data["parts"]]
powah = json.loads(Path(__file__).with_name("powah_ja.json").read_text())
by_id = {r[0]:r for r in entries}
for p in data["parts"]:
    row = by_id[p["id"]]
    assert row[1] == p["ja"] and row[6] == p["count"]
    for ingredient in p["inputs"]:
        if ingredient.startswith("powah:"):
            assert powah[ingredient] in row[4],row[0]
        if ingredient.startswith("extendedpowah:"):
            assert by_id[ingredient.split(":")[1]][1] in row[4],row[0]
for key, part in data["upgrades"].items():
    assert by_id[part.split(":")[1]][1] in by_id[key][4],key
assert powah["powah:capacitor_basic_tiny"] == "基本型キャパシタ (小型)"
assert powah["powah:capacitor_basic"] == "基本型キャパシタ"
assert powah["powah:dielectric_casing"] == "誘電体ケーシング"
for rank in RANKS[:7]:
    for key in data["upgrades"]:
        if key.endswith("_"+rank["id"]):
            assert powah[rank["capacitor"]]+" ×2" in by_id[key][4],key
            assert powah["powah:dielectric_casing"]+" ×1" in by_id[key][4],key
for family in DATA["families"]:
    if family["start"] in powah:
        assert powah[family["start"]]+" ×1" in by_id[family["id"]+"_photon"][4]
for key, recipe in json.loads((RES.parent/"energizing.json").read_text()).items():
    for item in recipe["ingredients"]:
        if item.startswith("powah:"):
            assert powah[item] in by_id[key][4],key
expected = Counter()
for row in entries:
    for folder in ("items", "recipes"):
        path = catalog / folder / (row[0] + ".png")
        expected[hashlib.sha256(path.read_bytes()).digest()] += 1

embedded = Counter()
with Path(sys.argv[1]).open(encoding="utf-8") as source:
    for line in source:
        if re.search(r"<(?:script|link|input|form|iframe|object|video|audio)\b|href=|url\(", line, re.I):
            raise ValueError("Unexpected external resource or interactive element")
        data = re.findall(r"""src=['"]data:image/png;base64,([^'"]+)""", line)
        assert line.count("<img ") == line.count("src=") == len(data)
        for payload in data:
            png = base64.b64decode(payload, validate=True)
            assert png.startswith(b"\x89PNG\r\n\x1a\n") and png[-8:-4] == b"IEND"
            embedded[hashlib.sha256(png).digest()] += 1
assert not expected - embedded, "Missing or mismatched PNGs"
print(f"971 items, 971 recipes, {sum(embedded.values())} embedded PNGs, offline")
