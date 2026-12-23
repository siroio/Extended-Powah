import io
import json
import subprocess
import sys
import tarfile
from pathlib import Path
from zipfile import ZipFile
from PIL import Image
from component_sprites import images, patterns, DEST, TIERS, META, texture
from components import EP, RES, ROOT, PARTS, RANKS


catalog = ROOT/"docs/catalog"
data = json.loads((RES/"extendedpowah-components.json").read_text())
art = dict(images())
assert len(art) == len(data["parts"]) == 306
assert set(art) == {p["id"] for p in data["parts"]}
assert set(art) == {k+"_"+r["id"] for k,_,_ in PARTS for r in RANKS}
unique = {im.tobytes() for im in art.values()}
assert len(unique) == len(art)
animated=set()
for key,im in art.items():
    assert im.size == (16,16) and im.mode == "RGBA"
    assert set(im.getchannel("A").tobytes()) == {0,255},key
    l,t,r,b = im.getbbox()
    assert min(r-l,b-t)>=13,key
    original = Image.open(DEST/(key+".png"))
    strip=texture(key,im)
    assert original.mode=="RGBA" and original.size==strip.size and original.tobytes()==strip.tobytes(),key
    part,tier=key.rsplit("_",1)
    meta=DEST/(key+".png.mcmeta")
    if tier in {r["id"] for r in RANKS[-5:]}:
        animated.add(key)
        assert json.loads(meta.read_text())==META
        pattern=dict(patterns())[part]
        frames=set()
        moved=set()
        for y in range(0,144,16):
            frame=original.crop((0,y,16,y+16))
            frames.add(frame.tobytes())
            assert frame.getchannel("A").tobytes()==im.getchannel("A").tobytes()
            changed={j for j in range(256) if frame.getpixel((j%16,j//16))!=im.getpixel((j%16,j//16))}
            assert (not changed if not y else 0<len(changed)<sum(c in "abce" for c in pattern)),key
            moved |= changed
        assert len(frames)==9 and moved=={j for j,c in enumerate(pattern) if c in "abce"},key
    else:
        assert not meta.exists() and original.size==(16,16)
    assert original.crop((0,0,16,16)).tobytes()==im.tobytes()
    icon = Image.open(catalog/"items"/(key+".png"))
    assert icon.size==(128,128) and icon.tobytes()==im.resize(icon.size,0).tobytes(),key

assert len(animated)==90
def check_copper(sprite, points):
    copper = {"o":"69321e", "r":"ae512a", "g":"de7436", "y":"f8ab52"}
    for x,y,c in points:
        assert bytes(sprite.getpixel((x,y))) == bytes.fromhex(copper[c]+"ff"), (x,y)


silhouettes = set()
symmetric = {"ferrite_tile", "dielectric_mesh",
             "laminated_board", "phase_lens", "charge_stack",
             "pressure_valve", "routing_fork", "servo_core"}
for part, pattern in patterns():
    expected = bytes(0 if c == "." else 255 for c in pattern)
    silhouettes.add(expected)
    fixed = set()
    for rank in RANKS:
        tier = rank["id"]
        key = part + "_" + tier
        with Image.open(DEST/(key+".png")) as sprite:
            sprite=sprite.crop((0,0,16,16))
            mask = sprite.getchannel("A")
            assert mask.tobytes() == expected, key
            pixels = [sprite.getpixel((i%16, i//16)) for i in range(256)]
            if part == "bifilar_winding":
                assert all(pattern[y*16+1:y*16+13]=="#"*12 for y in (0,3,12,15))
                assert all(pattern[y*16+x]=="#" for x in (1,12) for y in (1,2,13,14))
                lead = [(13,y,c) for y,c in enumerate("gggro",10)]+[(14,y,"o") for y in range(9,15)]
                check_copper(sprite, lead)
                assert all(not mask.getpixel((15,y)) for y in range(16))
            if part == "thermal_fin":
                for x in (4,7,10,13):
                    assert mask.crop((x-1,0,x+2,1)).tobytes() == bytes([0,255,0])
                    assert bytes(sprite.getpixel((x,1))) == bytes.fromhex("e4e5deff")
                    assert all(bytes(sprite.getpixel((x-4,y))) == bytes.fromhex("211f25ff") for y in (5,6,7))
                check_copper(sprite, [(2,9,"y"), (10,9,"y")])
                check_copper(sprite, [(x,10,"g") for x in range(3,10)])
            if part=="ceramic_shell":
                assert all(pattern[y*16:y*16+13]=="#"*13 for y in (5,8,11,14))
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
    if "v0.37.3" in sys.argv:
        sys.argv.remove("v0.37.3")
    blob=subprocess.check_output(["git","archive","v0.37.3",str(path)],cwd=ROOT)
    expected=set(art)
    changed = set()
    with tarfile.open(fileobj=io.BytesIO(blob)) as tar:
        for name in art:
            old = tar.extractfile(str(path/(name+".png"))).read()
            if old != (DEST/(name+".png")).read_bytes():
                changed.add(name)
                assert Image.open(io.BytesIO(old)).convert("RGBA").tobytes() not in unique, name
    assert changed == expected and len(changed) == 306, changed ^ expected
    print("v0.37.3 comparison OK, 306 changed, 90 animations")
for file in sys.argv[1:]:
    if file=="--baseline":
        continue
    with ZipFile(Path(file)) as jar:
        assert not any("Capture.class" in k for k in jar.namelist())
        for name in art:
            path=DEST/(name+".png")
            meta=str(path.relative_to(RES))+".mcmeta"
            assert (meta in jar.namelist())==(name in animated)
            if name in animated: assert jar.read(meta)==(RES/meta).read_bytes()
            assert jar.read(str(path.relative_to(RES)))==path.read_bytes(),name
        print(file,"306 identical embedded PNGs")

with Image.open(ROOT/"docs/art/motion.gif") as gif:
    assert gif.n_frames==9
    samples=[set() for _ in range(18)]
    for f in range(gif.n_frames):
        gif.seek(f)
        assert gif.info["duration"]==(1600 if f==0 else 100)
        frame=gif.convert("RGB")
        for j,sample in enumerate(samples):
            x,y=141+j%6*92,36+j//6*88
            sample.add(frame.crop((x,y,x+80,y+80)).tobytes())
    assert all(len(sample)==9 for sample in samples)

with Image.open(ROOT/"docs/screenshots/1.21.1-machines.png") as screen:
    buckets=[]
    for i,rank in enumerate(RANKS[7:]):
        left,top=(480+54*i,126) if i<9 else (480,396)
        slot=screen.crop((left,top,left+48,top+48)).convert("RGB")
        with Image.open(catalog/"items"/("coolant_bucket_"+rank["id"]+".png")) as icon:
            assert slot.tobytes()==icon.convert("RGB").tobytes()
        buckets.append(slot)
    assert len({slot.tobytes() for slot in buckets})==10
    changed={(x,y) for x in range(48) for y in range(48) if len({slot.getpixel((x,y)) for slot in buckets})>1}
    assert changed=={(x,y) for x in range(48) for y in range(48)
                     if 6<=y<18 and (15<=x<33 or 9<=y<15 and 9<=x<39)}
print("18 GIF samples and 10 in-game coolant buckets OK")
