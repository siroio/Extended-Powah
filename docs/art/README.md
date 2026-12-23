# 16×16部品の設計と検査

[光子18種の新旧比較](photon-comparison.png) ・ [3世代の拡大図](generations.png) ・ [全306種](components.png)

## 工業部品の見え方

明灰色の作業台と暗い組立炉の両方で、外形と発光部を見分けられるようにした。光源は左上。青鉄の縁、軸や接点の銅、導体のティア色を別々に置いた。プランクは青紫の影でレモン色の芯を囲み、青白い反射を小さく残した。

以下は実際のアイコンを原寸と拡大で比較した際の参照先。参照画像は比較にのみ使用した。画像の流用、トレース、配色配置の転写、外部MODの追加は行っていない。

| 参照先と観察した特徴 | このMODでの描き方 |
|---|---|
| [Mekanism: Generators](https://github.com/mekanism/Mekanism/tree/bc6b1f0458500a696efffc1cee165329140b7038/src/generators/resources/assets/mekanismgenerators/textures/item) の turbine_blade、hohlraum。金属の角で反射の幅が変わり、軸と端面が読める。 | 誘導回転子は銅軸の周囲に3枚の羽根。二重巻線は芯棒の端に陰を置き、放熱フィンは銀色の上端をずらし、手前に銅管を回した。 |
| [Mekanism Extras](https://github.com/lostmyself8/Mekanism-Extras/tree/c0ff76c9a6d1f93ed20275ebac2e5eb807278b6c/src/main/resources/assets/mekanism_extras/textures/item) の absolute_control_circuit、qio_drive_black_hole。端子の隙間と厚い筐体の面が小さくても残る。 | 差圧弁は左右フランジの厚みを明暗で区別し、上部のハンドルを透かした。蓄電積層体は端子と内部電極を濃紺の溝で分けた。 |
| [MEGA Cells](https://github.com/62832/MEGACells/tree/1d0288b8a8d9a589f402ed815ea43c3ea1f3322c/src/main/resources/assets/megacells/textures/item) の cell_component_1m、cell_component_256m。暗い外装の中に少量の強い色が見える。 | 制御演算核は暗いセラミックの中央に面取りしたダイを置き、外周の金接点と切り離した。蓄電積層体は縦に独立したセルで段階色を見せた。 |
| [ExtendedAE](https://github.com/GlodBlock/ExtendedAE/tree/99daa11343d2d778654f8f1d82ba6beb6be459c6/src/main/resources/assets/extendedae/textures/item) の concurrent_processor、concurrent_processor_print。配線面と端子の明暗差で基板の奥行きが出る。 | 積層基板は上面に直角配線と金パッド、手前に複数の横長の断面を配置。布の折り返しがある絶縁織膜と外形でも区別した。 |

## 再生成

[ドット配列](../../scripts/component_pixels.txt)の各行は左から通常7段階、光子以降5段階、アクシオン以降5段階。共通行では右側の重複列を省略している。記号は[描画スクリプト](../../scripts/component_sprites.py)で材質ごとの色に変換する。導電薄帯は指定の16行×3列をそのまま使用した。右側の巻き芯の穴は2×2ピクセル。

[図鑑の再生成手順](../catalog/README.md)に続けて、リポジトリ直下で次の検査を実行する。旧版比較には v0.37.0 タグが必要。

```sh
python3 scripts/check_component_art.py --baseline build/*/libs/*-0.37.1.jar
```
