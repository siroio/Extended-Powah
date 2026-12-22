from PIL import Image, ImageColor
from components import RES, PARTS, RANKS

DEST = RES/"assets/extendedpowah/textures/item"
SHAPES = [
    "....bbbbbb../..bbttttttb./.btttwwttttb/bttttttttbbb/bbbbbbbbbssb/bssswwsssbb./.bsssssbb.../..bbbbb.....",
    ".....w....../..t....tt.../....ttt..w../...twwtt..../.wtttsttts../.ttstttwttt./tttstwttsbst/ssssstsssss./..t.......t.",
    "..tttttttt../.twwwwwwwwt./tttttttttttt/tsssssssssst/tsttttttttst/tstbssssbtst/tsttttttttst/tsssssssssst/tttttttttttt/.ssssssssss.",
    "......tttt.../.....twwwwt../....twtssstt./...twtstttst/..twtstt.tst/.twtsts..tst/twtsts...tt./ttsts..../tsts...../sts......",
    "....b..b..b./..btbtbtbtbt/.btbtbtbtbtb/tbtbtbtbtbt./btbtbtbtbtb./tbtbtbtbtbt./btbtbtbtbtb./tbtbtbtbtbt./.b..b..b....",
    ".........ttw/......tttt.s/.....tw....s/.ttttt...tt./tt......tt../s..tttttt.../s.tw......tt/ttt...ttttt./.....tt...../.wtttt......",
    "..bbbbbbbb../.bttttttttb./btwtstwtsttb/btwtstwtsttb/btwtstwtsttb/btwtstwtsttb/btwtstwtsttb/.bttttttttb./..bbbbbbbb../..t......t../.tt......tt.",
    ".t..t..t..t./.w..w..w..w./.w..w..w..w./.t..t..t..t./.t..t..t..t./.s..s..s..s./bbbbbbbbbbbb/bttttttttttb/bbbbbbbbbbbb/..ss....ss..",
    ".tttttttttt./.tbbbbbbbtb./.tbtwwwtbtb./.tbtbbbtbtb./.tbtbbbtbtb./.tbtttttbtb./.tbbbbbbbtb./.tttttttttt./.bbbbbbbbbb./.ssssssssss./.tttttttttt.",
    "....bbbb..../..bbttttbb../.bttwwttttb./.btwwtttttb./btwwtttttttb/btwtttttttsb/bttttttttssb/btttttttsssb/.bttttssssb./.btsssssssb./..bbssssbb../....bbbb....",
    "....tttt..../..ttwttttt../ttwwtttttttt/tbbttttttbbt/tstbbbbbbtst/tsttttttttst/.tssttttsst./.tttssssttt./..tbtssstb../...tbttbt.../....tbbt..../.....tt.....",
    ".....tttt.../....twtt..../.tt.tts...../ttt.btbb..../.ttbbwwbbttt/..tbw..wbttt/tttbw..wbt../tttbbwwbbtt./....bbtb.ttt/.....stt.tt./....ttwt..../...tttt.....",
    "...bb..bb.../..bbbbbbbb../..bwwwwwwb../..bttttttb../..bssssssb../..bttttttb../..bssssssb../..bttttttb../..bssssssb../..bttttttb../..bbbbbbbb..",
    "..t......t../.t..t..t..t./t..t....t..t/t.t..ww..t.t/t.t..tt..t.t/.t..tbbt..t./..t..bb..t../.....bb...../.....bb...../....tbbt..../...tttttt...",
    "....tttt..../...twtttt.../....bbbb..../.....bb...../bb..tttt..bb/bbtbtwwtbtbb/bbtbttttbtbb/bbtbtsstbtbb/bb..tttt..bb/.....bb...../....bbbb....",
    "tt...tt...tt/wt...wt...wt/tt...tt...tt/.tt..tt..tt./..tt.tt.tt../...tttttt.../....bbbb..../....bwwb..../....bttb..../....bbbb..../.....tt...../.....tt.....",
    "..b.b.b.b.../..b.b.b.b.../bbttttttttbb/..tbbbbbbt../bbtbwwwwbtbb/..tbwttwbt../bbtbwttwbtbb/..tbwwwwbt../bbtbbbbbbtbb/..tttttttt../..b.b.b.b.../..b.b.b.b...",
    "ttt......ttt/twt......twt/tttb....bttt/.bttb..bttb./..bttbbttb../...btwwtb.../....twwt..../...bttttb.../..bttbbttb../.bttb..bttb./tttb....bttt/tst......tst",
]


def sprite(shape, color):
    rgb = ImageColor.getrgb("#"+color)
    palette = {"b":(70,87,108),"t":rgb,"s":tuple(int(v*.53) for v in rgb),
               "w":tuple((v+490)//3 for v in rgb)}
    image = Image.new("RGBA",(16,16))
    rows = shape.split("/")
    pixels = {(x+2,y+(16-len(rows))//2):c for y,row in enumerate(rows) for x,c in enumerate(row) if c!="."}
    for x,y in pixels:
        for dx,dy in [(0,1),(0,-1),(1,0),(-1,0)]:
            image.putpixel((x+dx,y+dy),(16,20,34,255))
    for (x,y),c in pixels.items():
        v = 34 if (x,y-1) not in pixels or (x-1,y) not in pixels else -24 if (x,y+1) not in pixels else 0
        image.putpixel((x,y),tuple(min(255,max(0,k+v)) for k in palette[c])+(255,))
    return image


if __name__ == "__main__":
    for rank in RANKS:
        for (key,_,_),shape in zip(PARTS,SHAPES,strict=True):
            sprite(shape,rank['color']).save(DEST/(key+"_"+rank["id"]+".png"))
