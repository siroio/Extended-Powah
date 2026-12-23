from pathlib import Path
from PIL import Image, ImageColor
from components import RES, PARTS, RANKS

DEST = RES/"assets/extendedpowah/textures/item"
METAL = dict(zip("#odmswurgy",("0c1024","1e2440","374563","657ea1","accee4","f8ffff","692e27","bf5827","ff9d36","ffe89b")))


def colors(hexcode):
    base = ImageColor.getrgb("#"+hexcode)
    def mix(target, amount):
        return tuple(round(v+(t-v)*amount) for v,t in zip(base,target))
    palette = {k:ImageColor.getrgb("#"+v) for k,v in METAL.items()}
    palette.update(a=mix((25,10,66),.74), b=mix((19,21,71),.58 if hexcode in ("fff6bf","c9d0dc") else .43), c=base,
                   e=mix((225,255,255),.60 if hexcode in ("9d8067","52698a") else .38), h=mix((250,255,255),.84))
    if hexcode=="fff6bf":
        palette.update(e=base,c=(254,225,96),b=(103,82,132),a=(44,36,83),g=(196,88,41),y=(255,178,84),h=(219,249,255))
    if hexcode in ("ff8523","ffb042","ff7552"):
        palette.update(g=(168,60,42),y=(255,218,135),r=(103,37,45),u=(63,26,52))
    return palette


def patterns():
    art = Path(__file__).with_name("component_pixels.txt").read_text().strip().split("\n\n")
    for (key,_,_),block in zip(PARTS,art,strict=True):
        name,*lines = block.splitlines()
        assert key == name
        rows = []
        for line in lines:
            variants = line.split()
            assert len(variants) in (1,2,3)
            assert max(map(len,variants))<=16,(key,line)
            rows.append([variants[min(i,len(variants)-1)].ljust(16,".") for i in range(3)])
        assert len(rows)<=16
        for i in range(3):
            yield key,i,[r[i] for r in rows]


def sprite(rows, color):
    palette = colors(color)
    im = Image.new("RGBA",(16,16))
    y0 = (16-len(rows))//2
    for y,row in enumerate(rows,y0):
        for x,symbol in enumerate(row):
            if symbol!=".":
                im.putpixel((x,y),palette[symbol]+(255,))
    return im


def images():
    for key,group,rows in patterns():
        for i,rank in enumerate(RANKS):
            if group == (i>=7)+(i>=12):
                yield key+"_"+rank["id"],sprite(rows,rank["color"])


if __name__=="__main__":
    for name,im in images():
        im.save(DEST/(name+".png"))
