import io
import subprocess
import tarfile
from PIL import Image, ImageDraw, ImageFont
from component_sprites import DEST, PARTS, RANKS, images
from components import ROOT

OUT = ROOT/"docs/art"
OUT.mkdir(exist_ok=True)
FAMILY = "/usr/share/fonts/opentype/noto/NotoSansCJK-Bold.ttc"
art = dict(images())


def sheet(title, subtitle, size):
    global canvas, pen
    canvas = Image.new("RGB", size, "#101926")
    pen = ImageDraw.Draw(canvas)
    label(44,54,title,35)
    label(44,103,subtitle,22,"#94b6cd")


def label(x,y,text,n,color="#eef8ff",anchor="lm"):
    pen.text((x,y),text,font=ImageFont.truetype(FAMILY,n),fill=color,anchor=anchor)


def put(im,x,y,scale):
    tile = im.resize((16*scale,16*scale),Image.Resampling.NEAREST)
    canvas.paste(tile,(x,y),tile)


def save(name):
    canvas.save(OUT/(name+".png"))


def grid():
    sheet("工業部品　/　17 段階 × 18 種類","左から原料加工、素材、機能部品の順。下の番号で種類を確認できます。",(1792,1720))
    for j,(_,ja,_) in enumerate(PARTS):
        label(259+85*j,160,f"{j+1:02}",20,"#8ce1ff","mm")
        label(42+291*(j%6),1550+57*(j//6),f"{j+1:02}   {ja}",21)
    for i,r in enumerate(RANKS):
        y=183+78*i
        pen.rectangle((29,y,1760,y+74),"#1d2d44" if i%2==0 else "#172438")
        pen.rectangle((29,y,36,y+74),"#"+r["color"])
        label(48,y+36,r["ja"],20)
        for j,(k,_,_) in enumerate(PARTS):
            put(art[k+"_"+r["id"]],227+85*j,y+5,4)
    save("components")


def compare():
    path=DEST.relative_to(ROOT)
    blob=subprocess.check_output(["git","archive","v0.37.3",str(path)],cwd=ROOT)
    with tarfile.open(fileobj=io.BytesIO(blob)) as tar:
        sheet("光子部品  /  全18種", "左  旧 v0.37.3     →     右  新 v0.37.4", (708, 975))
        for j,(k,ja,_) in enumerate(PARTS):
            x,y=13+230*(j%3),135+139*(j//3)
            name=k+"_photon"
            old=Image.open(tar.extractfile(str(path/(name+".png")))).convert("RGBA")
            label(x+109,y+14,f"{j+1:02}  {ja}",20,anchor="mm")
            for dx,icon in [(5,old),(125,art[name])]:
                pen.rectangle((x+dx,y+34,x+dx+87,y+121),"#8b8b8b")
                put(icon,x+dx+4,y+38,5)
            label(x+109,y+77,"→",22,"#92ddef","mm")
        save("photon-comparison")


def stages():
    sheet("部品の配色　/　3 ティア","左からスターター、光子、プランク。形と材質は共通で、機能部の色だけが変わります。",(1504,1492))
    for j,(k,ja,_) in enumerate(PARTS):
        x,y=33+484*(j%3),142+222*(j//3)
        pen.rounded_rectangle((x,y,x+470,y+210),10,"#203149")
        label(x+19,y+29,f"{j+1:02}   {ja}",22)
        for a,r in enumerate(["starter","photon","planck"]):
            put(art[k+"_"+r],x+15+a*156,y+64,8)
    save("generations")


def motion():
    global canvas, pen
    frames=[]
    parts=["bifilar_winding","thermal_fin","phase_lens","charge_stack","relay_array","servo_core"]
    labels={key:ja for key,ja,_ in PARTS}
    for f in range(9):
        canvas=Image.new("RGB",(690,300),"#151f30")
        pen=ImageDraw.Draw(canvas)
        for row,(tier,name) in enumerate([("axion","アクシオン"),("neutralino","ニュートラリーノ"),("planck","プランク")]):
            y=36+row*88
            label(9,y+40,name,15)
            for j,key in enumerate(parts):
                x=141+j*92
                if not row:
                    label(x+40,22,labels[key],13,anchor="mm")
                with Image.open(DEST/(key+"_"+tier+".png")) as src:
                    put(src.crop((0,16*f,16,16*f+16)),x,y,5)
        frames.append(canvas)
    frames[0].save(OUT/"motion.gif",save_all=True,append_images=frames[1:],duration=[1600]+[100]*8,loop=0,disposal=2)


if __name__ == "__main__":
    motion()
    grid()
    compare()
    stages()
