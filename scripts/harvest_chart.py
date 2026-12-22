"""Generate the upgrade chart from the shipped rank data and Japanese guide."""
import json
import re
from pathlib import Path

from PIL import Image, ImageDraw, ImageFont

root = Path(__file__).resolve().parents[1]
ranks = json.loads((root/"src/main/resources/extendedpowah-extraction.json").read_text())["ranks"]
rows = [line.strip("|").split(" | ") for line in (root/"docs/extraction.md").read_text().splitlines()
        if re.match(r"^\| \d+ \|", line)]
assert len(rows) == len(ranks) == 11
image = Image.new("RGB", (1880, 1190), "#081321")
draw = ImageDraw.Draw(image)
white, cyan, gold = "#ecf5ff", "#64f5e5", "#ffce75"


def write(x, y, text, width, size=31, color=white):
    font = ImageFont.truetype("/usr/share/fonts/opentype/noto/NotoSansCJK-Bold.ttc", size, index=0)
    assert draw.textlength(text, font=font) <= width, text
    draw.text((x, y), text, font=font, fill=color, anchor="lm")


write(52, 65, "真空ゆらぎ抽出機・量子鉱石増幅機", 1310, 52)
write(1550, 65, "0.35.0", 270, 36, cyan)
write(52, 140, "強化時に結晶1個と資源庫の素材を消費。右端のFEとQは各機の運転1回分。", 1760, 32)
columns = [55, 145, 505, 985, 1120, 1290, 1480, 1670, 1845]
for i, title in enumerate(["Lv.", "結晶", "強化素材", "枠数", "抽出/枠", "増幅/個", "FE/回", "Q/回"]):
    write(columns[i], 212, title, columns[i+1]-columns[i], 30, cyan)
for i, (row, rank) in enumerate(zip(rows, ranks)):
    values = [cell.strip() for cell in row]
    assert values[3:] == [str(rank["lanes"])] + ["10^"+str(n) for n in
                         (rank["roll"],rank["factor"],rank["energy"],rank["energy"]-8)]
    y = 282 + i*74
    draw.rectangle((38,y-37,1842,y+36),fill="#14283c" if i%2==0 else "#0c1c30")
    for j, value in enumerate(values):
        write(columns[j], y, value, columns[j+1]-columns[j]-8, 30, gold if j==6 else cyan if j in (4,5) else white)
write(52, 1119, "Lv.2で系統を選択　　Lv.5で見本を優先　　人工宇宙では同じ費用で出力16倍", 1770, 34, cyan)
image.save(root/"docs/catalog/crafting/extraction.png")
