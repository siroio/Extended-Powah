# 16×16部品の設計と検査

[光子部品18種の新旧比較](photon-comparison.png) ・ [3ティアの拡大図](generations.png) ・ [全306種](components.png) ・ [反射の見本](motion.gif)

## 形と材質の見分け方

角のある巻枠から右に下りる銅線、熱交換フィン4枚と下の銅管、斜めから見た複合装甲の積層板が目印。比較図は左が0.37.3、右が0.37.4。番号は全306種の表の列番号と一致する。

[0.37.1で比較したMekanism系・AE2系の資料と観察点](https://github.com/siroio/Extended-Powah/blob/v0.37.1/docs/art/README.md)は旧版に記録している。今回の生成には外部の画像を使わない。

## 再生成

[原稿](../../scripts/component_pixels.txt)は各部品につき16行16文字で、ピリオドだけが透過する。[配色表](../../scripts/component_palette.json)の共通色に材質色を重ね、機能部の a、b、c、e に各ティアの4色を順に割り当てる。[生成処理](../../scripts/component_sprites.py)は原稿の各文字をその位置の画素に変換する。比較図のスターター、光子、プランクは17段階から選んだ配色例。

[図鑑の再生成手順](../catalog/README.md)に続けて、両版のビルド後に次を実行する。旧版比較には v0.37.3 タグが必要。

```sh
python3 scripts/check_component_art.py --baseline v0.37.3 build/*/libs/*-0.37.4.jar
```

各部品の幅と高さは13画素以上。18種類の輪郭、8種の左右対称、二重巻線の引出し線、フィン4枚と銅管、回転子の90度対称、焼結フェライトの中心孔、絶縁織膜の9つの穴を検査する。306枚の固有性と固定色、旧版から全306枚が変わること、図鑑のアイコンと858枚の配合図、JAR内のPNGも照合する。

## 反射と液面

上位5段階の90種は先頭の原画を32 tick表示し、続く8コマを各2 tick表示する。巻線は横、レンズは対角、蓄電積層体はセル順。a、b、c、e の範囲で明度を上げ、銅線、外枠、透過領域は固定した。Minecraft標準のアニメーションを使用し、図鑑は先頭の16×16を読む。

冷却液10種は下層に `minecraft:item/bucket`、上層に液面32画素だけを置く。コイル端面、集光面、放電部、組立炉の搬入面、熱源内壁は順に Powah! の `energized_steel_block`、`solar_panel_top`、`energy_discharger_comps`、`energy_hopper_back`、`magmator_inside` を参照する。[1.21.1の実機画像](../screenshots/1.21.1-machines.png)から図鑑用に54枠を切り出す。
