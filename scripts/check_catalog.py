"""Compare all embedded item and recipe PNGs against the catalog."""
import base64
import hashlib
import json
import re
import sys
from collections import Counter
from pathlib import Path

catalog = Path(__file__).resolve().parents[1] / "docs/catalog"
index = (catalog / "index.html").read_text(encoding="utf-8")
entries = json.loads(re.search(r"const entries = (\[.*?\n\])", index, re.S)[1])
assert len(entries) == len({row[0] for row in entries}) == 971
from components import build, RES
data = build()
assert data == json.loads((RES/"extendedpowah-components.json").read_text())
assert [r[0] for r in entries[665:]] == [p["id"] for p in data["parts"]]
by_id = {r[0]:r for r in entries}
for p in data["parts"]:
    row = by_id[p["id"]]
    assert row[1] == p["ja"] and row[6] == p["count"]
    for ingredient in p["inputs"]:
        if ingredient.startswith("extendedpowah:"):
            assert by_id[ingredient.split(":")[1]][1] in row[4],row[0]
for key, part in data["upgrades"].items():
    assert by_id[part.split(":")[1]][1] in by_id[key][4],key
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
