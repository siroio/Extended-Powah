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


UPPER = {"axion","neutralino","gravitino","inflaton","planck"}
META = {"animation":{"frametime":2,"frames":[{"index":0,"time":32},*range(1,9)]}}


def projection(part, x, y):
    if part == "charge_stack":
        return x//5, y, x
    if part in {"field_harness","routing_fork","pressure_valve"}:
        return y, abs(2*x-15), x
    if part in {"bifilar_winding","thermal_fin","etched_filament","relay_array"}:
        return x, y
    if part in {"laminated_board","dielectric_mesh","servo_core","ceramic_shell"}:
        return y, x if y%2 == 0 else -x
    if part == "induction_rotor":
        return (2*x-15)**2+(2*y-15)**2, x, y
    return x+y, x


def texture(name, image):
    part,tier = name.rsplit("_",1)
    if tier not in UPPER:
        return image
    pattern = dict(patterns())[part]
    active = sorted((i for i,c in enumerate(pattern) if c in "abce"),
                    key=lambda i: projection(part,i%16,i//16))
    strip = Image.new("RGBA",(16,144))
    strip.paste(image)
    for step in range(8):
        frame = image.copy()
        for j,i in enumerate(active):
            distance = abs(8*j//len(active)-step)
            if distance <= 1:
                point = i%16,i//16
                weight = (32,11)[distance]
                frame.putpixel(point,tuple(v+(255-v)*weight//100 for v in image.getpixel(point)))
        strip.paste(frame,(0,16*(step+1)))
    return strip


if __name__ == "__main__":
    for name,image in images():
        strip = texture(name,image)
        strip.save(DEST/(name+".png"))
        if strip.height > 16:
            (DEST/(name+".png.mcmeta")).write_text(json.dumps(META)+"\n")
