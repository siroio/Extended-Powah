import json
from pathlib import Path
from PIL import Image
from components import PARTS, RANKS, RES

DEST = RES / "assets/extendedpowah/textures/item"
PALETTE = json.loads(Path(__file__).with_name("component_palette.json").read_text())
MATERIALS = PALETTE["materials"]
TIERS = PALETTE["tiers"]


def patterns():
    source = Path(__file__).with_name("component_pixels.txt").read_text().removesuffix("\n")
    for (key, _, _), block in zip(PARTS, source.split("\n\n"), strict=True):
        name, *rows = block.splitlines()
        if name != key or len(rows) != 16 or any(len(row) != 16 for row in rows):
            raise ValueError(f"Invalid 16x16 pattern for {key}")
        yield key, "".join(rows)


def images():
    for key, pattern in patterns():
        fixed = MATERIALS["global"] | MATERIALS.get(key, {})
        for rank in RANKS:
            tier = rank["id"]
            colors = fixed | dict(zip("abce", TIERS[tier].split(), strict=True))
            pixels = {k: bytes.fromhex(v + "ff") for k, v in colors.items()}
            pixels["."] = bytes(4)
            yield key+"_"+tier, Image.frombytes("RGBA", (16, 16), b"".join(pixels[c] for c in pattern))


if __name__ == "__main__":
    for name, image in images():
        image.save(DEST / (name + ".png"))
