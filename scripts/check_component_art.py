import io
import json
import subprocess
import sys
import tarfile
from pathlib import Path
from zipfile import ZipFile
from PIL import Image
from component_sprites import images, patterns, DEST, TIERS
from components import EP, RES, ROOT, PARTS, RANKS


catalog = ROOT/"docs/catalog"
data = json.loads((RES/"extendedpowah-components.json").read_text())
art = dict(images())
assert len(art) == len(data["parts"]) == 306
assert set(art) == {p["id"] for p in data["parts"]}
assert set(art) == {k+"_"+r["id"] for k,_,_ in PARTS for r in RANKS}
unique = {im.tobytes() for im in art.values()}
assert len(unique) == len(art)
for key,im in art.items():
    assert im.size == (16,16) and im.mode == "RGBA"
    assert set(im.getchannel("A").tobytes()) == {0,255},key
    l,t,r,b = im.getbbox()
    assert min(r-l,b-t)>=13,key
    original = Image.open(DEST/(key+".png"))
    assert original.mode=="RGBA" and original.size==im.size and original.tobytes()==im.tobytes(),key
    icon = Image.open(catalog/"items"/(key+".png"))
    assert icon.size==(128,128) and icon.tobytes()==im.resize(icon.size,0).tobytes(),key

silhouettes = set()
symmetric = {"ferrite_tile", "dielectric_mesh", "bifilar_winding", "thermal_fin",
             "laminated_board", "phase_lens", "ceramic_shell", "charge_stack",
             "pressure_valve", "routing_fork", "servo_core"}
for part, pattern in patterns():
    expected = bytes(0 if c == "." else 255 for c in pattern)
    silhouettes.add(expected)
    fixed = set()
    for rank in RANKS:
        tier = rank["id"]
        key = part + "_" + tier
        with Image.open(DEST/(key+".png")) as sprite:
            mask = sprite.getchannel("A")
            assert mask.tobytes() == expected, key
            pixels = [sprite.getpixel((i%16, i//16)) for i in range(256)]
            fixed.add(tuple(px for c,px in zip(pattern,pixels) if c not in "abce"))
            for c,color in zip("abce", TIERS[tier].split(), strict=True):
                assert all(bytes(pixels[i]) == bytes.fromhex(color+"ff")
                           for i,ch in enumerate(pattern) if ch == c), key
    assert len(fixed) == 1, part
    if part in symmetric:
        assert mask.transpose(0).tobytes() == expected, part
    if part == "induction_rotor":
        assert mask.transpose(2).tobytes() == expected
    if part == "ferrite_tile":
        for y in range(5,11):
            for x in range(5,11):
                assert bool(mask.getpixel((x,y))) == (x in (5,10) or y in (5,10))
    if part == "dielectric_mesh":
        for y in range(2,14):
            for x in range(2,14):
                assert bool(mask.getpixel((x,y))) == (x%4 in (1,2) or y%4 in (1,2))
assert len(silhouettes) == 18

def check(card,key,x,y,n,background):
    result = Image.new("RGB",(n,n),background)
    im=art[key].resize((n,n),0)
    result.paste(im,(0,0),im)
    actual=card.crop((x,y,x+n,y+n))
    if n==58:
        label_corner=(0,0,2,4)
        actual.paste(result.crop(label_corner),label_corner)
    assert result.tobytes()==actual.tobytes(),key

def ingredient(card,key,i,width):
    check(card,key,50+i%width*86+(3-width)*42,120+i//width*86+(3-width)*42,58,"#20354c")

for p in data["parts"]:
    with Image.open(catalog/"recipes"/(p["id"]+".png")) as card:
        check(card,p["id"],27,12,76,"#101b2c")
        width=(2 if len(p["inputs"])==4 else 3) if p["station"]=="table" else min(2,len(p["inputs"]))
        for j,v in enumerate(p["inputs"]):
            if v.removeprefix(EP) in art:
                ingredient(card,v.removeprefix(EP),j,width)
assert len(data["upgrades"])==552
for product,v in data["upgrades"].items():
    with Image.open(catalog/"recipes"/(product+".png")) as card:
        ingredient(card,v.removeprefix(EP),1,3 if product.endswith(tuple("_"+r["id"] for r in RANKS[:7])) else 2)
print("306 distinct 16px sprites and catalog icons, 858 recipe cards OK")

if "--baseline" in sys.argv:
    path=DEST.relative_to(ROOT)
    blob=subprocess.check_output(["git","archive","v0.37.1",str(path)],cwd=ROOT)
    with tarfile.open(fileobj=io.BytesIO(blob)) as tar:
        for name in art:
            old=Image.open(tar.extractfile(str(path/(name+".png"))))
            assert old.convert("RGBA").tobytes() not in unique,name
    print("No matches against any v0.37.1 component")
for file in sys.argv[1:]:
    if file=="--baseline":
        continue
    with ZipFile(Path(file)) as jar:
        assert not any("Capture.class" in k for k in jar.namelist())
        for name in art:
            path=DEST/(name+".png")
            assert jar.read(str(path.relative_to(RES)))==path.read_bytes(),name
        print(file,"306 identical embedded PNGs")
