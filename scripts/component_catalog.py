from components import *
from PIL import Image, ImageDraw, ImageFont
from functools import lru_cache
from collections import Counter
import re

LABELS = {'minecraft:amethyst_shard': 'アメジストの欠片', 'minecraft:blast_furnace': '溶鉱炉', 'minecraft:blaze_powder': 'ブレイズパウダー', 'minecraft:blaze_rod': 'ブレイズロッド', 'minecraft:blue_ice': '青氷', 'minecraft:brick': 'レンガ', 'minecraft:bucket': 'バケツ', 'minecraft:cauldron': '大釜', 'minecraft:coal': '石炭', 'minecraft:copper_ingot': '銅インゴット', 'minecraft:diamond': 'ダイヤモンド', 'minecraft:diamond_boots': 'ダイヤモンドのブーツ', 'minecraft:diamond_chestplate': 'ダイヤモンドのチェストプレート', 'minecraft:diamond_helmet': 'ダイヤモンドのヘルメット', 'minecraft:diamond_leggings': 'ダイヤモンドのレギンス', 'minecraft:diamond_pickaxe': 'ダイヤモンドのツルハシ', 'minecraft:diamond_sword': 'ダイヤモンドの剣', 'minecraft:emerald': 'エメラルド', 'minecraft:ender_eye': 'エンダーアイ', 'minecraft:ender_pearl': 'エンダーパール', 'minecraft:furnace': 'かまど', 'minecraft:ghast_tear': 'ガストの涙', 'minecraft:glass': 'ガラス', 'minecraft:glowstone_dust': 'グロウストーンダスト', 'minecraft:gold_ingot': '金インゴット', 'minecraft:golden_apple': '金のリンゴ', 'minecraft:grindstone': '砥石', 'minecraft:hopper': 'ホッパー', 'minecraft:iron_boots': '鉄のブーツ', 'minecraft:iron_chestplate': '鉄のチェストプレート', 'minecraft:iron_helmet': '鉄のヘルメット', 'minecraft:iron_ingot': '鉄インゴット', 'minecraft:iron_leggings': '鉄のレギンス', 'minecraft:iron_pickaxe': '鉄のツルハシ', 'minecraft:iron_sword': '鉄の剣', 'minecraft:lapis_lazuli': 'ラピスラズリ', 'minecraft:lava_bucket': '溶岩入りバケツ', 'minecraft:magma_block': 'マグマブロック', 'minecraft:nether_star': 'ネザースター', 'minecraft:netherite_scrap': 'ネザライトの欠片', 'minecraft:obsidian': '黒曜石', 'minecraft:prismarine_crystals': 'プリズマリンクリスタル', 'minecraft:prismarine_shard': 'プリズマリンの欠片', 'minecraft:quartz': 'ネザークォーツ', 'minecraft:redstone': 'レッドストーンダスト', 'minecraft:scaffolding': '足場', 'minecraft:smithing_table': '鍛冶台', 'minecraft:spyglass': '望遠鏡', 'minecraft:stonecutter': '石切台', 'minecraft:water_bucket': '水入りバケツ'}
CAT = ROOT/"docs/catalog"
index = CAT/"index.html"
source = index.read_text()
match = re.search(r"const entries = (\[.*?\n\])",source,re.S)
rows = json.loads(match[1])[:665]
old = {r[0]:r for r in rows}
data = build()
assert data == json.loads((RES/"extendedpowah-components.json").read_text())
LABELS.update({EP+r[0]:r[1] for r in rows})
LABELS.update({EP+p["id"]:p["ja"] for p in data["parts"]})
LABELS.update(json.loads(Path(__file__).with_name("powah_ja.json").read_text()))


@lru_cache(None)
def font(n):
    return ImageFont.truetype("/usr/share/fonts/opentype/noto/NotoSansCJK-Bold.ttc",n,layout_engine=ImageFont.Layout.BASIC)

def label(x,y,s,n=23,c="#eff6ff",width=800):
    while font(n).getlength(s)>width:
        n-=1
    pen.text((x,y),s,c,font(n),anchor="lm")

@lru_cache(None)
def icon(key,n):
    return Image.open(CAT/"items"/(key+".png")).convert("RGBA").resize((n,n),Image.Resampling.NEAREST)

def paste(key,x,y,n):
    im=icon(key,n)
    canvas.paste(im,(x,y),im)

def save(group,key):
    canvas.save(CAT/group/(key+".png"),compress_level=2)

def card(key,i,station,items,qty,fee="",note="",bill=None):
    global canvas,pen
    rank=RANKS[i]
    name=LABELS[EP+key]
    color="#"+rank["color"]
    amounts=Counter(items)
    detail="、".join(f"{LABELS[k]} ×{v}" for k,v in amounts.items())
    if bill:
        detail+=" ／ 実物搬入 "+"、".join(bill)
    row=[key,name,station,max(0,i-6),detail,fee,qty,color[1:],note]
    if key in old:
        old[key][:]=row
    else:
        rows.append(row)
    canvas=Image.new("RGB",(1152,444),"#101b2c")
    pen=ImageDraw.Draw(canvas)
    pen.rectangle((0,0,8,443),color)
    paste(key,27,12,76)
    label(121,49,name+f"  ×{qty}",34,width=620)
    label(756,49,station,26,"#8de6ff",375)
    table=station.startswith("作業台")
    w=2 if table and len(items)==4 else 3 if table else 3 if len(amounts)>4 else min(2,len(amounts))
    grid=items if table else list(amounts)
    for j in range(w*w):
        x=35+j%w*86+(3-w)*42
        y=104+j//w*86+(3-w)*42
        pen.rounded_rectangle((x,y,x+79,y+79),7,"#20354c")
        if j<len(grid):
            k=grid[j]
            if k.startswith(EP):
                paste(k[len(EP):],x+15,y+16,58)
            label(x+6,y+12,chr(65+list(amounts).index(k)),17,"#9af4ff")
    for j,(k,v) in enumerate(amounts.items()):
        y=123+j*36
        label(313,y,chr(65+j),20,"#9af4ff")
        label(349,y,LABELS[k]+f"  ×{v}",24,width=400 if bill else 764)
    if bill:
        label(743,118,"量子資源庫   /   実物搬入",20,"#ffcf78")
        for j,line in enumerate(bill):
            label(743,158+36*j,line,21,width=390)
    pen.line((35,379,1117,379),"#39536e",2)
    label(35,410,fee or rank["ja"],22,"#ffcf78",391)
    label(443,410,note,21,"#bfdbec",686)
    save("recipes",key)

def machine_icons():
    screen=Image.open(ROOT/"docs/screenshots/1.21.1-machines.png").convert("RGB")
    assert screen.size==(1440,810)
    def slot(key,x,y):
        left,top=480+54*x,126+54*y
        screen.crop((left,top,left+48,top+48)).save(CAT/"items"/(key+".png"))
    for j,family in enumerate(["coolant_bucket","magnetic_coil","photon_collector","particle_accelerator","plasma_source"]):
        for i,rank in enumerate(RANKS[7:]):
            x,y=(i,j) if i<9 else (j,5)
            slot(family+"_"+rank["id"],x,y)
    for x,key in enumerate(["magnetic_coil","photon_collector","particle_accelerator","assembly_matrix"],5):
        slot(key,x,5)


machine_icons()

for p in data["parts"]:
    key=p["id"]
    canvas=Image.open(RES/"assets/extendedpowah/textures/item"/(key+".png")).crop((0,0,16,16)).resize((128,128),Image.Resampling.NEAREST)
    save("items",key)
for p in data["parts"]:
    st=p["station"]
    i=p["rank"]
    station="作業台" if st=="table" else LABELS["powah:energizing_orb"] if st=="orb" else next(f["ja"] for f in DATA["families"] if f["id"]==st)
    note="同じ記号のマスには同じ素材を配置" if st=="table" else "オーブに各素材を入れて通電" if st=="orb" else RANKS[max(0,i-1)]["ja"]+"以上の加工機"
    card(p["id"],i,station,p["inputs"],p["count"],f'{p["energy"]:,} FE' if p["energy"] else "",note)
for i,r in enumerate(RANKS):
    for f in DATA["families"]:
        family=f["id"]
        key=family+"_"+r["id"]
        part=data["upgrades"].get(key)
        if not part:
            continue
        prev=EP+family+"_"+RANKS[i-1]["id"] if i and (i!=7 or f["kind"] in ("gear","factory")) else f.get("workshopStart",f["start"]) if i==0 else f["start"]
        if i<7:
            iron="minecraft:iron_ingot"
            cap=r["capacitor"]
            card(key,i,"作業台",[iron,part,iron,cap,prev,cap,iron,"powah:dielectric_casing",iron],1,note="中央に本体、上に部品、左右にキャパシタ")
            continue
        tier=i-6
        qty=8 if f["kind"]=="pipe" else 4 if family=="magnetic_coil" else 1
        n=4 if family in ("plasma_source","coolant_bucket") else 8 if family=="crystal" and tier==5 else 1
        bill=[]
        if f.get("materials") and (f["kind"]!="factory" or tier>1):
            bill=[LABELS[k]+f" ×{v}×10^{10+2*tier}" for k,v in zip(f["materials"]+[r["material"],f["component"]],[16,8,4,2,1,1])]
        e=r["exponent"]
        coil=tier-1 if bill or tier>5 else 0
        note=("最低コイル T"+str(coil) if coil else "標準コイル可")+("   /   位相同期 "+str(min(5,tier*2-5))+"層" if bill and tier>=3 else "")
        card(key,i,"量子組立炉"+("・実物搬入" if bill else ""),[prev]*(1 if tier==1 else qty)+[part]*n,qty,f"10^{e} FE  +  10^{e-4} Q",note,bill)
LABELS.update({"minecraft:netherite_ingot":"ネザライトインゴット","minecraft:echo_shard":"残響の欠片",
               "minecraft:copper_block":"銅ブロック","minecraft:netherite_block":"ネザライトブロック",
               "minecraft:beacon":"ビーコン","minecraft:glowstone":"グロウストーン","ae2:singularity":"AE2 特異点","ae2:engineering_processor":"工学プロセッサ",
               "minecraft:piston":"ピストン","minecraft:smooth_stone":"滑らかな石","minecraft:crafting_table":"作業台"})
for key,recipe in json.loads((ROOT/"src/main/energizing.json").read_text()).items():
    if any(k.startswith("extendedpowah:magnetic_coil_") for k in recipe["ingredients"]) and not any(k.startswith("powah:") for k in recipe["ingredients"]):
        row=old[key].copy()
        card(key,row[3]+6,row[2],recipe["ingredients"],recipe["count"],row[5],"オーブに各素材を入れて通電")
        old[key][:]=row
    if any(k.startswith("powah:") for k in recipe["ingredients"]):
        tier,color=old[key][3],old[key][7]
        card(key,tier+6,LABELS["powah:energizing_orb"],recipe["ingredients"],recipe["count"],
             f'{recipe["energy"]:,} FE',"オーブに各素材を入れて通電")
        old[key][7]=color
assert len(rows)==len({r[0] for r in rows})==971
index.write_text(source[:match.start(1)]+"[\n"+",\n".join("  "+json.dumps(r,ensure_ascii=False,separators=(",",":")) for r in rows)+"\n]"+source[match.end(1):])

canvas=Image.new("RGB",(1810,1690),"#101b2c")
pen=ImageDraw.Draw(canvas)
label(46,56,"部品工程表　/　17段階 × 18部品",38)
for j,(_,ja,_) in enumerate(PARTS):
    x=229+87*j
    label(x+12,123,f"{j+1:02}",22,"#85dfff")
    label(46+292*(j%6),1525+52*(j//6),f"{j+1:02}   {ja}",22,width=281)
for i,r in enumerate(RANKS):
    y=149+78*i
    pen.rectangle((28,y,1780,y+74),"#1a2b40" if i%2==0 else "#152236")
    pen.rectangle((28,y,36,y+74),"#"+r["color"])
    label(48,y+36,r["ja"],21,width=168)
    for j,(part,_,_) in enumerate(PARTS):
        paste(part+"_"+r["id"],224+87*j,y+6,64)
save("crafting","components")

for t in range(1,11):
    canvas=Image.new("RGB",(1152,444*5))
    for j,m in enumerate(MACHINES):
        canvas.paste(Image.open(CAT/"recipes"/(m+"_"+RANKS[t+6]["id"]+".png")),(0,444*j))
    save("crafting","factory-"+str(t))
for group,ranks,title in [("gear",RANKS[7:],"量子組立炉　/　前段装備と同段階の部品を各1個"),("gear-workshop",RANKS[:7],"作業台　/　上中央に置く部品"),("upper-tiers",RANKS[12:],"上位結晶　/　前段結晶と同段階の二重巻線を各1個")]:
    gear=group!="upper-tiers"
    lines=[f for f in DATA["families"] if f["kind"]=="gear"] if gear else [f for f in DATA["families"] if f["id"] in ("crystal","capacitor","magnetic_coil","energy_cell","reactor")]
    canvas=Image.new("RGB",(1720,218+98*len(lines)),"#101b2c")
    pen=ImageDraw.Draw(canvas)
    label(43,56,title,32,width=1550)
    for j,r in enumerate(ranks):
        x=545+j*1140//len(ranks)
        label(x,143,r["ja"],19,"#9fefff",110)
        for a,f in enumerate(lines):
            key=f["id"]+"_"+r["id"]
            y=186+98*a
            if not j:
                part=data["upgrades"][key]
                paste(part[len(EP):],39,y,76)
                label(135,y+25,f["ja"],24)
                label(135,y+59,LABELS[part].split("・")[-1],20,"#9fefff")
            paste(key,x,y,80)
    save("crafting",group)


def overview(title,width,height):
    global canvas,pen
    canvas=Image.new("RGB",(width,height),"#101b2c")
    pen=ImageDraw.Draw(canvas)
    pen.rectangle((0,0,9,height),"#65e5dc")
    label(43,46,title,32,width=width-320)
    label(width-260,46,"EXTENDED POWAH!",21,"#8de6ff")


overview("基礎設備と素材　/　001–014",1620,550)
for i,row in enumerate(rows[:14]):
    x,y=34+224*(i%7),98+222*(i//7)
    pen.rectangle((x,y,x+208,y+206),"#20354c")
    label(x+12,y+21,f"{i+1:03}",18,"#8de6ff")
    paste(row[0],x+44,y+25,120)
    label(x+12,y+175,row[1],22,width=184)
save(".","index-1")

overview("充放電・加工・配管・熱源・冷却液　/　080–154",1430,1790)
for col,rank in enumerate(RANKS[7:12]):
    label(538+181*col,116,rank["ja"],23,"#9fefff")
for i in range(15):
    y=150+i*108
    group=rows[79+i*5:84+i*5]
    pen.rectangle((32,y,1398,y+101),"#20354c" if i%2==0 else "#17283c")
    label(50,y+51,f"{80+i*5:03}–{84+i*5:03}",20,"#8de6ff")
    label(166,y+51,group[0][1].split("・",1)[1],24,width=342)
    for col,row in enumerate(group):
        paste(row[0],534+181*col,y+3,96)
save(".","index-3")

overview("超流動冷却液と熱発電機　/　強化前の出力",1520,681)
for j,text in enumerate(["熱発電機","超流動冷却液","水源に対する倍率","同段階の出力（FE/t）","Powah! 冷却温度"]):
    label(44,[200,347,465,530,595][j],text,25)
for j,rank in enumerate(RANKS[7:12]):
    x=417+220*j
    label(x,104,rank["ja"],26,"#9fefff")
    paste("thermo_generator_"+rank["id"],x,141,120)
    paste("coolant_bucket_"+rank["id"],x,286,120)
    label(x,465,"10^"+str([6,12,24,40,64][j]),26)
    label(x,530,"10^"+str([20,38,70,112,176][j]),26,"#ffcf78")
    label(x,595,"−"+str([200,240,260,270,273][j])+" °C",26)
save(".","coolant")
