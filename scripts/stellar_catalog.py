"""Render the stellar recipes with generated Minecraft models and Noto Sans CJK JP."""
import json
import math
import re
import sys
from collections import Counter
from functools import lru_cache
from pathlib import Path

import numpy as np
from PIL import Image, ImageDraw, ImageFont

ROOT = Path(__file__).resolve().parents[1]
GENERATED = ROOT / "build/1.21.1/generated/equipment"
ASSETS = ROOT / "src/main/resources/assets/extendedpowah"
JAVA = ROOT / "src/main/java/dev/extendedpowah"
CATALOG = ROOT / "docs/catalog"
OUTPUT = Path(sys.argv[1]) if len(sys.argv) > 1 else CATALOG
FONT = Path("/usr/share/fonts/opentype/noto")
BG, PANEL, SLOT = "#091321", "#14253a", "#1b3148"
TEXT, MUTED, CYAN, GOLD = "#eaf3ff", "#aec6df", "#62f3e4", "#ffd470"
SIZE = 512


def read(path):
    return json.loads(path.read_text(encoding="utf-8"))


def render_model(item):
    models = GENERATED / "assets/extendedpowah/models"
    model = read(models / f"item/{item}.json")
    if "elements" not in model:
        model = read(models / (model["parent"].split(":")[1] + ".json"))
    textures = {}
    for name, ref in model["textures"].items():
        path = ASSETS / "textures" / (ref.split(":")[1] + ".png")
        textures[name] = np.array(Image.open(path).convert("RGBA"))
    camera = np.array([1, math.sqrt(2/3), -1])
    camera /= np.linalg.norm(camera)
    right = np.array([1, 0, 1]) / math.sqrt(2)
    view = np.stack([right, np.cross(camera, right), camera], axis=1)
    faces = []
    for element in model["elements"]:
        lo, hi = np.array(element["from"]), np.array(element["to"])
        rotation = np.eye(3)
        pivot = np.zeros(3)
        if "rotation" in element:
            turn = element["rotation"]
            pivot = np.array(turn["origin"])
            a = math.radians(turn["angle"])
            i = "xyz".index(turn["axis"])
            j, k = (i + 1) % 3, (i + 2) % 3
            rotation[j,j] = rotation[k,k] = math.cos(a)
            rotation[j,k], rotation[k,j] = math.sin(a), -math.sin(a)
        for axis, pair in enumerate([("west","east"), ("down","up"), ("north","south")]):
            for side, direction in enumerate(pair):
                normal = rotation[axis] * (side * 2 - 1)
                if normal @ camera <= 1e-7:
                    continue
                u,v = [(2,1),(0,2),(0,1)][axis]
                corners = np.array([lo,lo,lo], dtype=float)
                corners[:,axis] = (lo,hi)[side][axis]
                corners[1,u], corners[2,v] = hi[u], hi[v]
                coords = ((corners - pivot) @ rotation + pivot) @ view
                uv = corners[:,[u,v]].copy()
                if direction in ("north","east"):
                    uv[:,0] = 16 - uv[:,0]
                if direction != "up":
                    uv[:,1] = 16 - uv[:,1]
                tex = textures[element["faces"][direction]["texture"][1:]]
                light = 1 if not element["shade"] else .58 + .42*max(0, normal @ [.14,.91,-.39])
                faces.append((coords,uv,tex,light))
    points = np.vstack([np.array([a,b,c,b+c-a]) for (a,b,c), *_ in faces])
    center = (points.min(0) + points.max(0))/2
    scale = (SIZE - 24)/np.ptp(points[:,:2],axis=0).max()
    pixels = np.zeros((SIZE,SIZE,4),dtype=np.uint8)
    depth = np.full((SIZE,SIZE),-np.inf)
    for coords,uv,tex,light in faces:
        a,b,c = (coords-center)*scale + SIZE/2
        corners = np.array([a,b,c,b+c-a])
        x,y = np.floor(corners.min(0)[:2]).astype(int)
        r,s = np.ceil(corners.max(0)[:2]).astype(int)
        assert 0 <= x < r <= SIZE and 0 <= y < s <= SIZE
        yy,xx = np.mgrid[y:s,x:r]
        inv = np.linalg.inv(np.stack([b-a,c-a])[:,:2])
        p,q = np.stack([xx+.5-a[0],yy+.5-a[1]],axis=-1).dot(inv).transpose(2,0,1)
        z = a[2]+p*(b[2]-a[2])+q*(c[2]-a[2])
        mask = (p>=0)&(p<=1)&(q>=0)&(q<=1)&(z>depth[y:s,x:r])
        sample = uv[0]+p[mask,None]*(uv[1]-uv[0])+q[mask,None]*(uv[2]-uv[0])
        tx,ty = np.clip(sample.astype(int),0,15).T
        color = tex[ty,tx].copy()
        color[:,:3] = color[:,:3]*light
        pixels[y:s,x:r][mask] = color
        depth[y:s,x:r][mask] = z[mask]
    icon = Image.fromarray(pixels).resize((256,256),Image.Resampling.LANCZOS)
    assert icon.getbbox() and all(0 < n < 256 for n in icon.getbbox())
    icon.save(OUTPUT / f"items/{item}.png")


@lru_cache(None)
def font(size,bold):
    weight = "Bold" if bold else "Regular"
    f = ImageFont.truetype(str(FONT / f"NotoSansCJK-{weight}.ttc"),size,index=0)
    assert f.getname()[0].endswith("JP")
    return f


def parts(line):
    return [(k,int(n or 1)) for k,n in re.findall(r'new Part\("(\w+)"(?:,(\d+))?\)',line)]


def recipes():
    for key in ["field_refinery","star_loom"]:
        recipe = read(GENERATED / f"data/extendedpowah/recipe/{key}.json")
        grid = [recipe["key"][c]["item"].split(":")[1] for row in recipe["pattern"] for c in row]
        assert recipe["result"] == dict(id="extendedpowah:"+key,count=1) and len(grid)==9
        note = "直下に場蓄積セル。東西の外装と赤石信号で工程を選択。" if key=="field_refinery" else "人工宇宙と残光海で使用。三場合流核を中央に置く。"
        yield (key,1),"作業台（3×3）",list(Counter(grid).items()),[],grid,"製作時の電力不要",[note]
    source = (JAVA / "FieldIndustry.java").read_text()
    routes = re.findall(r'^    [A-Z]+\((\d+),.*?List.of\((.*?\))\),\s*(new Part.*)\)[,;]$',source,re.M)
    assert len(routes)==7
    for signal,(exp,inputs,outputs) in enumerate(routes,1):
        result,*extra = parts(outputs)
        shell = ["鉄ブロック","黒曜石","遮光ガラス","ヒッグスコア"][(signal-1)//2]
        field = "消費  DE ×1"
        if signal%2==0:
            field += "　生成  "+["AM","GW","VE"][signal//2-1]+" ×16"
        notes = [f"直下に場蓄積セル　｜　東西に{shell}を各1個　｜　{field}",
                 "場の単位倍率　通常 1 ／ 光子 10^12 ／ 重力子 10^48 ／ プランク 10^192"]
        if signal==7:
            notes[0] += "、AM・GW・VE 各8（光子以上）"
            notes.append("北か南の同じ量子資源庫　鉄インゴット 10^12個 ＋ ネザークォーツ 10^16個")
        yield result,f"場分離炉　信号 {signal}",parts(inputs),extra,None,f"10^{exp} FE ＋ 10^{int(exp)//2} Q",notes
    pair = [("confluence_core",1),("stellar_nucleus",1)]
    yield ("horizon_key",1),"星織機　人工宇宙",pair,[],None,"10^960 FE ＋ 10^956 Q",[
        "西に点火済みパルサー、東に宇宙の種。製造ごとに種が1段階成長（上限3）。",
        "地上で鍵を使用すると残光海へ移動。もう一度使うと帰還。"]
    yield ("horizon_shard",8),"星織機　残光海",[("casimir_plate",4),("ve_lens",1)],[],None,"10^256 FE ＋ 10^252 Q",[
        "星織機の上空を開ける。通常は8個、発光晶塔のあるチャンクでは16個（原点から水平32ブロック以上）。",
        "残光海の地層採掘量は通常の8倍。"]
    yield ("stellar_crown",1),"星織機　人工宇宙",pair+[("horizon_shard",32)],[],None,"10^1200 FE ＋ 10^1196 Q",[
        "西に点火4回のパルサー、東に段階3以上の宇宙の種。",
        "北か南の同じ量子資源庫　ダイヤモンド 10^16個 ＋ 量子合金 10^20個",
        "完成した冠を段階3の種に使うと 10^1400 FE まで成長。"]


def page(number, row, labels):
    (key,count),method,inputs,extra,grid,cost,notes = row
    width,height = 1720,840
    canvas = Image.new("RGB",(width,height),BG)
    draw = ImageDraw.Draw(canvas)

    def text(x,y,string,size=32,color=TEXT,limit=1600,anchor="lm",bold=False):
        while size>=26:
            face = font(size,bold)
            rect = draw.textbbox((x,y),string,font=face,anchor=anchor)
            if rect[2]-rect[0] <= limit:
                break
            size -= 1
        assert size>=26 and rect[0]>=14 and rect[2]<=width-14 and rect[1]>=12 and rect[3]<=height-12,(key,string,rect)
        draw.text((x,y),string,font=face,fill=color,anchor=anchor)

    def icon(name,x,y,size):
        path = Path(f"items/{name}.png")
        source = OUTPUT/path if (OUTPUT/path).exists() else CATALOG/path
        image = Image.open(source).convert("RGBA").resize((size,size),Image.Resampling.LANCZOS)
        canvas.paste(image,(x-size//2,y-size//2),image)

    text(60,48,f"{number}　/　{method}",31,CYAN,bold=True)
    text(60,124,labels[key],56,bold=True)
    text(1660,50,cost,35,GOLD,800,"rm",True)
    if not grid:
        text(1660,121,"対応する研究を適用すると FE・Q は半額",28,MUTED,800,"rm")
    draw.line((55,183,1665,183),"#36506b",2)
    if grid:
        for slot, material in enumerate(grid):
            x,y = 124+129*(slot%3),270+129*(slot//3)
            draw.rectangle((x-61,y-61,x+61,y+61),fill=SLOT)
            icon(material,x,y,104)
    else:
        draw.rectangle((60,210,446,589),fill=PANEL)
        text(253,254,method.split("　")[0],32,CYAN,360,"mm",True)
        icon("field_refinery" if "信号" in method else "star_loom",253,400,212)
        text(253,544,method.split("　")[1],36,TEXT,355,"mm",True)
    text(515,243,"必要素材" if grid else "投入枠",30,MUTED)
    for index,(part,qty) in enumerate(inputs):
        y = 314 + 79*index
        icon(part,552,y,69)
        text(605,y,labels[part],33,TEXT,480)
        text(1210,y,f"× {qty}",33,GOLD,112,"rm",True)
    draw.rectangle((1272,210,1660,589),fill=PANEL)
    text(1466,253,"完成品",29,MUTED,360,"mm")
    icon(key,1466,396,216)
    text(1466,545,f"× {count}",37,GOLD,360,"mm",True)
    draw.line((55,615,1665,615),"#36506b",2)
    y = 655
    if extra:
        (byproduct,qty), = extra
        icon(byproduct,93,y,61)
        text(144,y,f"副産物　{labels[byproduct]} × {qty}",31,CYAN)
        y += 53
    for note in notes:
        text(60,y,note,30,TEXT if "資源庫" not in note else GOLD)
        y += 49
    canvas.save(OUTPUT/f"recipes/{key}.png")
    ingredients = "、".join(f"{labels[k]} ×{n}" for k,n in inputs)
    byproducts = "".join(f"副産物 {labels[k]} ×{n}。" for k,n in extra)
    return [key,labels[key],method,0 if grid else 10,ingredients,cost,count,"68f6e1",byproducts+" ".join(notes)]


def main():
    for sub in ("items","recipes"):
        (OUTPUT/sub).mkdir(parents=True,exist_ok=True)
    lang = read(ROOT/"src/main/templates/assets/extendedpowah/lang/ja_jp.json")
    labels = {k.split(".")[-1]:v for k,v in lang.items() if k.startswith(("item.","block.")) and k.count(".")==2}
    rows = list(recipes())
    for (key,_), *_ in rows:
        render_model(key)
    index = CATALOG/"index.html"
    source = index.read_text(encoding="utf-8")
    match = re.search(r"const entries = (\[.*?\n\])",source,re.S)
    original = json.loads(match[1])
    entries = original[:653]+[page(i,row,labels) for i,row in enumerate(rows,654)]+original[665:]
    assert len(entries)==len({r[0] for r in entries})==len(original)
    dump = "[\n"+",\n".join("  "+json.dumps(r,ensure_ascii=False,separators=(",",":")) for r in entries)+"\n]"
    (OUTPUT/"index.html").write_text(source[:match.start(1)]+dump+source[match.end(1):],encoding="utf-8")
    print("stellar items, 12 models and 12 recipe images")


if __name__=="__main__":
    main()
