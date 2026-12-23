# Extended Powah! 0.37.4 アイテム図鑑

## 部品 666～971

[光子部品18種の新旧比較](../art/photon-comparison.png) ・ [スターター、光子、プランク](../art/generations.png) ・ [反射の見本](../art/motion.gif)

![17段階](crafting/components.png)

Linuxで比較用のv0.37.3タグ、PillowとNoto Sans CJKを用意し、リポジトリのルートで順に実行します。

```sh
python3 scripts/components.py
python3 scripts/component_sprites.py
python3 scripts/component_catalog.py
python3 scripts/component_review.py
python3 scripts/check_component_art.py --baseline
```

1.21.1　[クリエイティブ](../screenshots/1.21.1-creative.png) ・ [作業台](../screenshots/1.21.1-recipe.png) ・ [必要部品](../screenshots/1.21.1-matrix.png) ・ [冷却液と機器](../screenshots/1.21.1-coolants.png) ・ [JEI](../screenshots/1.21.1-jei.png)

26.1.2　[クリエイティブ](../screenshots/26.1.2-creative.png) ・ [作業台](../screenshots/26.1.2-recipe.png) ・ [必要部品](../screenshots/26.1.2-matrix.png) ・ [冷却液と機器](../screenshots/26.1.2-coolants.png) ・ [JEI](../screenshots/26.1.2-jei.png)

[双極縮退炉の配置図と点火表](crafting/degeneracy.png) ・ [建設から最初の発電まで](../degeneracy.md)

[重力子以降の5施設と16工程](#5基の巨大施設と宇宙の種子) ・ [四方向の位相同期](crafting/phase.png) ・ [手引きの作り方](crafting/field-manual.png) ・ [計算例と自動化](../../README.md#四方向の位相同期)

タキオン以上で実物納入が必要な169配合は、支払い前に四方向の信号を合わせます。炉に更新元を使うと、設定品、現在の値、目標が表示されます。

クリエイティブでは紫色のタキオン粒子が目印の[「Powah! 拡張」タブ](creative.png)から全971種を検索できます。英語表示は「Ext. Powah!」です。 [初期5段階での「ウェハー」の検索例](creative-search.png)では、光子ウェハーとレーザー加工機5段階が並びます。

[工業素材6種のアニメーション](materials.gif) では、183〜188の16×16ドット絵を8倍で見比べられます。

[5段階の発光アニメーションを見る](spectrum.gif)　左から光子、グルーオン、タキオン、ヒッグス、重力子の順です。上から結晶、キャパシタ、バッテリー、エンダーゲート、超流動冷却液バケツ、エネルギーセルを並べています。

[上位機器の設置例](../equipment.png) では Powah! の機器モデル、接続方向に伸びる配管、各段階の発光部を確認できます。

[全971種のレシピ・採掘画像](index.html#recipes) をローカルで開くと、名前、素材、ID、段階で絞り込めます。GitHub では表の名前や番号から大きな画像を開けます。材料から完成品まで左から右へ読みます。Q はクォーク、`10^20` は 10 の 20 乗です。

[手持ちの2×2配置](crafting/fluids.png) ・ [組立炉の制御ブロック](recipes/assembly_matrix.png) ・ [組立炉の層別配置図](crafting/assembly.png) ・ [加工機85台の作り方](#加工機のクラフト)

[無限生成と貯蔵](#無限生成と貯蔵) ・ [冷却液の性能表](coolant.png) ・ [冷却液の色見本](../coolants.png) ・ [プラズマ熱源の性能表](heat.png) ・ [熱源の設置例](../heat-sources.png) ・ [エンダーセルとエンダーゲートの一覧](ender.png) ・ [組立炉の建て方](../../README.md#量子組立炉) ・ [アイコンの原寸画像](items) ・ [レシピと採掘の画像](recipes)

鉄インゴット3個でバケツを作ったら、[無限水生成機](recipes/infinite_water_generator.png)と[無限溶岩生成機](recipes/infinite_lava_generator.png)を手持ちの2×2欄で作れます。

## 場分離炉・星織機と残光海

[工場の操作、研究と必要な在庫](../stellar-industry.md) ・ [旧版0.34.0の実機画面と負荷試験](../stellar-tests.md)

| 番号 | アイテム | レシピ | 完成数 |
| --- | --- | --- | --- |
| 654 | [場分離炉](items/field_refinery.png) | [作業台（3×3）](recipes/field_refinery.png) | 1 |
| 655 | [星織機](items/star_loom.png) | [作業台（3×3）](recipes/star_loom.png) | 1 |
| 656 | [反粒子束](items/antipacket.png) | [場分離炉　信号 1](recipes/antipacket.png) | 8 |
| 657 | [反物質レンズ](items/am_lens.png) | [場分離炉　信号 2](recipes/am_lens.png) | 1 |
| 658 | [連星質量体](items/binary_mass.png) | [場分離炉　信号 3](recipes/binary_mass.png) | 8 |
| 659 | [重力波レンズ](items/gw_lens.png) | [場分離炉　信号 4](recipes/gw_lens.png) | 1 |
| 660 | [真空薄膜](items/vacuum_film.png) | [場分離炉　信号 5](recipes/vacuum_film.png) | 8 |
| 661 | [真空レンズ](items/ve_lens.png) | [場分離炉　信号 6](recipes/ve_lens.png) | 1 |
| 662 | [三場合流核](items/confluence_core.png) | [場分離炉　信号 7](recipes/confluence_core.png) | 1 |
| 663 | [地平線の鍵](items/horizon_key.png) | [星織機　人工宇宙](recipes/horizon_key.png) | 1 |
| 664 | [残光片](items/horizon_shard.png) | [星織機　残光海](recipes/horizon_shard.png) | 8（晶塔で16） |
| 665 | [恒星冠](items/stellar_crown.png) | [星織機　人工宇宙](recipes/stellar_crown.png) | 1 |

654〜665のアイコンは生成済みのMinecraftモデルとテクスチャから描画しています。再生成にはLinux、Java 21、Python 3、NumPy、Pillow、Noto Sans CJK JP（Debianの fonts-noto-cjk）が必要です。リポジトリ直下で以下を実行します。

```sh
./gradlew -Pmc=1.21.1 generateTechnology
python3 scripts/stellar_catalog.py
./gradlew -Pmc=1.21.1 recipeHtml
python3 scripts/check_catalog.py build/ExtendedPowah-Recipes-0.37.4.html
```

## 真空からの資材調達

[導入と運転の手順](../extraction.md) ・ [配置](crafting/harvest-pair.png) ・ [10段階の強化](crafting/extraction.png) ・ [抽出画面](crafting/extractor.png) ・ [増幅画面](crafting/ore-amplifier.png) ・ [抽出候補](crafting/extraction-pool.png) ・ [鉱石変換表](crafting/amplification.png)

| 番号 | アイテム | レシピ | 完成数 |
| --- | --- | --- | --- |
| 652 | [真空ゆらぎ抽出機](items/vacuum_extractor.png) | [作業台（3×3）](recipes/vacuum_extractor.png) | 1 |
| 653 | [量子鉱石増幅機](items/ore_amplifier.png) | [作業台（3×3）](recipes/ore_amplifier.png) | 1 |

## 時空制御盤と人工宇宙

[建設と運転の手順](../spacetime.md) ・ [部品配置と配線](crafting/spacetime.png) ・ [制御盤の画面](crafting/field-console.png) ・ [稼働中の投影](crafting/spacetime-running.png) ・ [収束時の屈折](crafting/spacetime-ignition.png)

| 番号 | アイテム | レシピ | 完成数 |
| --- | --- | --- | --- |
| 645 | [場エネルギー導管](items/field_conduit.png) | [作業台（3×3）](recipes/field_conduit.png) | 32 |
| 646 | [場蓄積セル](items/field_cell.png) | [作業台（3×3）](recipes/field_cell.png) | 1 |
| 647 | [位相検出器](items/field_probe.png) | [作業台（3×3）](recipes/field_probe.png) | 2 |
| 648 | [時空制御盤](items/spacetime_controller.png) | [作業台（3×3）](recipes/spacetime_controller.png) | 1 |
| 649 | [カシミール極板](items/casimir_plate.png) | [時空制御盤　工程 01](recipes/casimir_plate.png) | 4 |
| 650 | [人工恒星核](items/stellar_nucleus.png) | [時空制御盤　工程 02](recipes/stellar_nucleus.png) | 1 |
| 651 | [宇宙アンカー](items/cosmic_anchor.png) | [時空制御盤　工程 03](recipes/cosmic_anchor.png) | 1 |

制御盤で極板4枚を作ると、真下のセルにも負エネルギーが4単位入ります。恒星核へ1枚と1単位、宇宙アンカーへ残り3枚と3単位を回します。

[量子資源庫の搬出指定](crafting/vault-ledger.png) ・ [共振ドリルの面採掘と鉱脈採掘](crafting/drill-mode.png)

[人工恒星の点火レシピ](crafting/artificial-star.png) ・ [人工宇宙での配置と運転手順](../spacetime.md)

## 現場装備と飛行

[共振ドリル・位相ブレード・骨格施工器・量子診断器の全68点](crafting/tools.png)

[通常7段階の性能表](crafting/gear-workshop.png) ・ [光子からプランクまでの性能表](crafting/gear.png) ・ [場制御防具の着用例](crafting/field-armor.png)

[強化画面と素材表](crafting/gear-tuning.png) ・ [装備のアニメーション](gear-animation.gif)

装備名からアイコン、番号から製作画像を開けます。全11系統を17段階ずつ強化できます。改名とエンチャントは更新後も残ります。使用中の充電や修理は不要です。

### 装備強化

場制御ヘルメットは右上のボタンで、制御Lv.2から工具情報、Lv.4から測距のHUDを選べます。装備すると画面左上に表示されます。

主手に装備を持ち、ブロックのない方向を向いて **Shift＋右クリック**。防具やCuriosもいったん外し、主手に持って操作します。画面で強化後の数値を確認し、伸ばしたい系統の「強化する」を押します。2つの系統は独立しており、どちらもLv.5まで強化できます。

![共振ドリルの装備強化と各段階の必要素材](crafting/gear-tuning.png)

強化1回につきキャパシタ1個と選んだ列の素材が必要です。主インベントリかホットバーに用意してください。複数の枠に分かれていてもまとめて使えます。装備の元のティアは変わりません。作業台や量子組立炉で上位装備に更新すると両方の強化値を引き継ぎ、新しい基本性能に合わせて効果を計算します。

| 到達Lv. | キャパシタ | 出力はレッドストーンダスト | 制御は銅インゴット |
| --- | --- | ---: | ---: |
| 1 | ベーシック | 4 | 4 |
| 2 | ニオティック | 8 | 8 |
| 3 | 光子 | 16 | 16 |
| 4 | 重力子 | 32 | 32 |
| 5 | プランク | 64 | 64 |

| 装備 | 出力1段階ごとの増加 | 制御1段階ごとの増加 |
| --- | --- | --- |
| 共振ドリル | 基本採掘速度の20% | 操作距離＋0.5ブロック |
| 位相ブレード | 基本攻撃力補正の20% | 攻撃距離＋0.5ブロック |
| 骨格施工器 | 設置上限の20%を切り上げた個数 | 操作距離＋0.5ブロック |
| 量子診断器 | 集計範囲が各軸にさらに2ブロック | 操作距離＋0.5ブロック |
| 重力制御リング | 基本回収半径の20% | 5 tickあたりの回収上限＋8スタック |
| 空間拡張ブレスレット | 基本操作距離補正の20% | 攻撃距離＋0.5ブロック |
| 生体再生ネックレス | 基本回復量の20% | 最大体力＋2 |
| 場制御ヘルメット | 基本酸素ボーナスの20% | 水中採掘速度＋0.15 |
| 場制御チェストプレート | 基本体力補正の20% | ノックバック耐性＋0.04 |
| 場制御レギンス | 基本移動速度補正の20% | スニーク速度＋0.10 |
| 場制御ブーツ | 基本安全落下距離補正の20% | ジャンプ力＋0.03 |

たとえば光子ドリルの基本採掘速度は12です。出力Lv.2では16.8、Lv.3では19.2、Lv.5では24です。以下の性能表は強化前の値です。

### ツールと武器

- **共振ドリル** は全17段階で全ブロックに採掘適正があります。スターターから黒曜石の採掘、葉やクモの巣の除去にも使えます。破壊不能なブロックや保護、シルクタッチなどの個別のドロップ条件は維持されます。
- **位相ブレード** は上位ほど威力、攻撃速度、間合いが伸びます。プランクで攻撃力＋316、攻撃距離＋3ブロックです。
- **骨格施工器** を主手に持つと建設中の[巨大施設5種](../frontier.md)に完成形を投影します。制御器をShift＋右クリックで空き・障害・未読込の数を確認し、通常の右クリックで手持ちの鉄ブロックを施工します。設置済みのブロックは残り、鉄骨以外の部品は別途必要です。プランクでは1回最大256個です。
- **量子診断器** で機械を右クリックすると残高を表示します。任意のブロックをShift＋右クリックすると、読み込まれている範囲で周囲の機械の台数とFE・Qを合算します。プランクでは各軸±20ブロックです。組立炉で副手に正しい触媒を持った通常クリックは装備の更新になります。

### Curiosと場制御防具

指輪・腕輪・首飾りをCuriosの対応する枠に装備します。量子転移鍵のチャーム枠と併用できます。同じ種類は一番強い効果が有効です。

| 装備 | 効果 | プランクの性能 |
| --- | --- | --- |
| 重力制御リング | 拾得可能なドロップを回収。Shiftで一時停止 | 半径21ブロック。5 tickに最大32スタックを対象にする |
| 空間拡張ブレスレット | ブロックを操作する距離が伸びる | ＋10ブロック |
| 生体再生ネックレス | 2秒ごとに回復 | 体力10（ハート5個） |
| 場制御ヘルメット | 水中呼吸と水中採掘を補助 | 酸素ボーナス＋10 |
| 場制御チェストプレート | 最大体力が増える | ＋20 |
| 場制御レギンス | 移動速度が上がる | ＋40% |
| 場制御ブーツ | 安全な落下距離が伸びる | ＋40ブロック |

**4部位がすべて重力子以上**なら、ジャンプを2回押して飛行できます。異なる段階を混ぜられます。飛行中に防具を外すと効果が切れるため、交換は着地してから行ってください。

### 作業台で作る77点

四隅に鉄インゴット、上に装備別の部品、下に誘電体ケーシング、左右に対応するキャパシタを置きます。中央は初回のみ元の道具や素材、2段階目からは前段の装備です。

| 装備 | スターター | ベーシック | ハーデンド | ブレイジング | ニオティック | スピリテッド | ニトロ |
| --- | ---: | ---: | ---: | ---: | ---: | ---: | ---: |
| [共振ドリル](items/resonance_drill_nitro.png) | [568](recipes/resonance_drill_starter.png) | [569](recipes/resonance_drill_basic.png) | [570](recipes/resonance_drill_hardened.png) | [571](recipes/resonance_drill_blazing.png) | [572](recipes/resonance_drill_niotic.png) | [573](recipes/resonance_drill_spirited.png) | [574](recipes/resonance_drill_nitro.png) |
| [位相ブレード](items/phase_blade_nitro.png) | [575](recipes/phase_blade_starter.png) | [576](recipes/phase_blade_basic.png) | [577](recipes/phase_blade_hardened.png) | [578](recipes/phase_blade_blazing.png) | [579](recipes/phase_blade_niotic.png) | [580](recipes/phase_blade_spirited.png) | [581](recipes/phase_blade_nitro.png) |
| [骨格施工器](items/frame_projector_nitro.png) | [582](recipes/frame_projector_starter.png) | [583](recipes/frame_projector_basic.png) | [584](recipes/frame_projector_hardened.png) | [585](recipes/frame_projector_blazing.png) | [586](recipes/frame_projector_niotic.png) | [587](recipes/frame_projector_spirited.png) | [588](recipes/frame_projector_nitro.png) |
| [量子診断器](items/flux_probe_nitro.png) | [589](recipes/flux_probe_starter.png) | [590](recipes/flux_probe_basic.png) | [591](recipes/flux_probe_hardened.png) | [592](recipes/flux_probe_blazing.png) | [593](recipes/flux_probe_niotic.png) | [594](recipes/flux_probe_spirited.png) | [595](recipes/flux_probe_nitro.png) |
| [重力制御リング](items/gravity_ring_nitro.png) | [596](recipes/gravity_ring_starter.png) | [597](recipes/gravity_ring_basic.png) | [598](recipes/gravity_ring_hardened.png) | [599](recipes/gravity_ring_blazing.png) | [600](recipes/gravity_ring_niotic.png) | [601](recipes/gravity_ring_spirited.png) | [602](recipes/gravity_ring_nitro.png) |
| [空間拡張ブレスレット](items/reach_bracelet_nitro.png) | [603](recipes/reach_bracelet_starter.png) | [604](recipes/reach_bracelet_basic.png) | [605](recipes/reach_bracelet_hardened.png) | [606](recipes/reach_bracelet_blazing.png) | [607](recipes/reach_bracelet_niotic.png) | [608](recipes/reach_bracelet_spirited.png) | [609](recipes/reach_bracelet_nitro.png) |
| [生体再生ネックレス](items/vitality_necklace_nitro.png) | [610](recipes/vitality_necklace_starter.png) | [611](recipes/vitality_necklace_basic.png) | [612](recipes/vitality_necklace_hardened.png) | [613](recipes/vitality_necklace_blazing.png) | [614](recipes/vitality_necklace_niotic.png) | [615](recipes/vitality_necklace_spirited.png) | [616](recipes/vitality_necklace_nitro.png) |
| [場制御ヘルメット](items/field_helmet_nitro.png) | [617](recipes/field_helmet_starter.png) | [618](recipes/field_helmet_basic.png) | [619](recipes/field_helmet_hardened.png) | [620](recipes/field_helmet_blazing.png) | [621](recipes/field_helmet_niotic.png) | [622](recipes/field_helmet_spirited.png) | [623](recipes/field_helmet_nitro.png) |
| [場制御チェストプレート](items/field_chestplate_nitro.png) | [624](recipes/field_chestplate_starter.png) | [625](recipes/field_chestplate_basic.png) | [626](recipes/field_chestplate_hardened.png) | [627](recipes/field_chestplate_blazing.png) | [628](recipes/field_chestplate_niotic.png) | [629](recipes/field_chestplate_spirited.png) | [630](recipes/field_chestplate_nitro.png) |
| [場制御レギンス](items/field_leggings_nitro.png) | [631](recipes/field_leggings_starter.png) | [632](recipes/field_leggings_basic.png) | [633](recipes/field_leggings_hardened.png) | [634](recipes/field_leggings_blazing.png) | [635](recipes/field_leggings_niotic.png) | [636](recipes/field_leggings_spirited.png) | [637](recipes/field_leggings_nitro.png) |
| [場制御ブーツ](items/field_boots_nitro.png) | [638](recipes/field_boots_starter.png) | [639](recipes/field_boots_basic.png) | [640](recipes/field_boots_hardened.png) | [641](recipes/field_boots_blazing.png) | [642](recipes/field_boots_niotic.png) | [643](recipes/field_boots_spirited.png) | [644](recipes/field_boots_nitro.png) |

### 量子組立炉で作る110点

光子はニトロ装備から開始し、主手に前段装備、副手に専用部品を持って量子組立炉を右クリックします。

T6～T10ではコイル8本を前段階以上にし、対応する施設の第3工程で得た[微量副産物](#微量副産物と粒子再結合器)を部品作りに使います。順に側帯光子、ドリフト電子束、二次ミューオン、残留真空泡、計量揺らぎです。必要なFEとQを組立炉に用意すると完成します。

| 装備 | 光子 | グルーオン | タキオン | ヒッグス | 重力子 |
| --- | ---: | ---: | ---: | ---: | ---: |
| [共振ドリル](items/resonance_drill_graviton.png) | [458](recipes/resonance_drill_photon.png) | [459](recipes/resonance_drill_gluon.png) | [460](recipes/resonance_drill_tachyon.png) | [461](recipes/resonance_drill_higgs.png) | [462](recipes/resonance_drill_graviton.png) |
| [位相ブレード](items/phase_blade_graviton.png) | [468](recipes/phase_blade_photon.png) | [469](recipes/phase_blade_gluon.png) | [470](recipes/phase_blade_tachyon.png) | [471](recipes/phase_blade_higgs.png) | [472](recipes/phase_blade_graviton.png) |
| [骨格施工器](items/frame_projector_graviton.png) | [478](recipes/frame_projector_photon.png) | [479](recipes/frame_projector_gluon.png) | [480](recipes/frame_projector_tachyon.png) | [481](recipes/frame_projector_higgs.png) | [482](recipes/frame_projector_graviton.png) |
| [量子診断器](items/flux_probe_graviton.png) | [488](recipes/flux_probe_photon.png) | [489](recipes/flux_probe_gluon.png) | [490](recipes/flux_probe_tachyon.png) | [491](recipes/flux_probe_higgs.png) | [492](recipes/flux_probe_graviton.png) |
| [重力制御リング](items/gravity_ring_graviton.png) | [498](recipes/gravity_ring_photon.png) | [499](recipes/gravity_ring_gluon.png) | [500](recipes/gravity_ring_tachyon.png) | [501](recipes/gravity_ring_higgs.png) | [502](recipes/gravity_ring_graviton.png) |
| [空間拡張ブレスレット](items/reach_bracelet_graviton.png) | [508](recipes/reach_bracelet_photon.png) | [509](recipes/reach_bracelet_gluon.png) | [510](recipes/reach_bracelet_tachyon.png) | [511](recipes/reach_bracelet_higgs.png) | [512](recipes/reach_bracelet_graviton.png) |
| [生体再生ネックレス](items/vitality_necklace_graviton.png) | [518](recipes/vitality_necklace_photon.png) | [519](recipes/vitality_necklace_gluon.png) | [520](recipes/vitality_necklace_tachyon.png) | [521](recipes/vitality_necklace_higgs.png) | [522](recipes/vitality_necklace_graviton.png) |
| [場制御ヘルメット](items/field_helmet_graviton.png) | [528](recipes/field_helmet_photon.png) | [529](recipes/field_helmet_gluon.png) | [530](recipes/field_helmet_tachyon.png) | [531](recipes/field_helmet_higgs.png) | [532](recipes/field_helmet_graviton.png) |
| [場制御チェストプレート](items/field_chestplate_graviton.png) | [538](recipes/field_chestplate_photon.png) | [539](recipes/field_chestplate_gluon.png) | [540](recipes/field_chestplate_tachyon.png) | [541](recipes/field_chestplate_higgs.png) | [542](recipes/field_chestplate_graviton.png) |
| [場制御レギンス](items/field_leggings_graviton.png) | [548](recipes/field_leggings_photon.png) | [549](recipes/field_leggings_gluon.png) | [550](recipes/field_leggings_tachyon.png) | [551](recipes/field_leggings_higgs.png) | [552](recipes/field_leggings_graviton.png) |
| [場制御ブーツ](items/field_boots_graviton.png) | [558](recipes/field_boots_photon.png) | [559](recipes/field_boots_gluon.png) | [560](recipes/field_boots_tachyon.png) | [561](recipes/field_boots_higgs.png) | [562](recipes/field_boots_graviton.png) |

| 装備 | アクシオン | ニュートラリーノ | グラビティーノ | インフラトン | プランク |
| --- | ---: | ---: | ---: | ---: | ---: |
| [共振ドリル](items/resonance_drill_planck.png) | [463](recipes/resonance_drill_axion.png) | [464](recipes/resonance_drill_neutralino.png) | [465](recipes/resonance_drill_gravitino.png) | [466](recipes/resonance_drill_inflaton.png) | [467](recipes/resonance_drill_planck.png) |
| [位相ブレード](items/phase_blade_planck.png) | [473](recipes/phase_blade_axion.png) | [474](recipes/phase_blade_neutralino.png) | [475](recipes/phase_blade_gravitino.png) | [476](recipes/phase_blade_inflaton.png) | [477](recipes/phase_blade_planck.png) |
| [骨格施工器](items/frame_projector_planck.png) | [483](recipes/frame_projector_axion.png) | [484](recipes/frame_projector_neutralino.png) | [485](recipes/frame_projector_gravitino.png) | [486](recipes/frame_projector_inflaton.png) | [487](recipes/frame_projector_planck.png) |
| [量子診断器](items/flux_probe_planck.png) | [493](recipes/flux_probe_axion.png) | [494](recipes/flux_probe_neutralino.png) | [495](recipes/flux_probe_gravitino.png) | [496](recipes/flux_probe_inflaton.png) | [497](recipes/flux_probe_planck.png) |
| [重力制御リング](items/gravity_ring_planck.png) | [503](recipes/gravity_ring_axion.png) | [504](recipes/gravity_ring_neutralino.png) | [505](recipes/gravity_ring_gravitino.png) | [506](recipes/gravity_ring_inflaton.png) | [507](recipes/gravity_ring_planck.png) |
| [空間拡張ブレスレット](items/reach_bracelet_planck.png) | [513](recipes/reach_bracelet_axion.png) | [514](recipes/reach_bracelet_neutralino.png) | [515](recipes/reach_bracelet_gravitino.png) | [516](recipes/reach_bracelet_inflaton.png) | [517](recipes/reach_bracelet_planck.png) |
| [生体再生ネックレス](items/vitality_necklace_planck.png) | [523](recipes/vitality_necklace_axion.png) | [524](recipes/vitality_necklace_neutralino.png) | [525](recipes/vitality_necklace_gravitino.png) | [526](recipes/vitality_necklace_inflaton.png) | [527](recipes/vitality_necklace_planck.png) |
| [場制御ヘルメット](items/field_helmet_planck.png) | [533](recipes/field_helmet_axion.png) | [534](recipes/field_helmet_neutralino.png) | [535](recipes/field_helmet_gravitino.png) | [536](recipes/field_helmet_inflaton.png) | [537](recipes/field_helmet_planck.png) |
| [場制御チェストプレート](items/field_chestplate_planck.png) | [543](recipes/field_chestplate_axion.png) | [544](recipes/field_chestplate_neutralino.png) | [545](recipes/field_chestplate_gravitino.png) | [546](recipes/field_chestplate_inflaton.png) | [547](recipes/field_chestplate_planck.png) |
| [場制御レギンス](items/field_leggings_planck.png) | [553](recipes/field_leggings_axion.png) | [554](recipes/field_leggings_neutralino.png) | [555](recipes/field_leggings_gravitino.png) | [556](recipes/field_leggings_inflaton.png) | [557](recipes/field_leggings_planck.png) |
| [場制御ブーツ](items/field_boots_planck.png) | [563](recipes/field_boots_axion.png) | [564](recipes/field_boots_neutralino.png) | [565](recipes/field_boots_gravitino.png) | [566](recipes/field_boots_inflaton.png) | [567](recipes/field_boots_planck.png) |

## 微量副産物と粒子再結合器

[全11配合の早見表](crafting/traces.png) ・ [操作画面](crafting/recombiner.png) ・ [5施設の建設と測定](../frontier.md#副産物の搬出と再利用)

T6からT10まで、各施設の第3工程を1回完了すると主産物16個と副産物1個が同時に出ます。抽選はありません。主産物を増幅しても、副産物は1個です。

| 番号 | アイテム | 入手先とレシピ | 使える信号 |
| --- | --- | --- | --- |
| 446 | [粒子再結合器](items/particle_recombiner.png) | [Energizing Orb と 1,800,000,000 FE](recipes/particle_recombiner.png) | 1～11で固定 |
| 447 | [側帯光子](items/sideband_photon.png) | [T6 アクシオン凝縮体と同時に回収](recipes/sideband_photon.png) | 1・6・10・11 |
| 448 | [ドリフト電子束](items/drift_electron.png) | [T7 ニュートラリーノ残存核と同時に回収](recipes/drift_electron.png) | 2・6・7・11 |
| 449 | [二次ミューオン](items/secondary_muon.png) | [T8 グラビティーノ崩壊残渣と同時に回収](recipes/secondary_muon.png) | 3・7・8・11 |
| 450 | [残留真空泡](items/relic_bubble.png) | [T9 インフラトン凍結モードと同時に回収](recipes/relic_bubble.png) | 4・8・9・11 |
| 451 | [計量揺らぎ](items/metric_fluctuation.png) | [T10 量子時空計量と同時に回収](recipes/metric_fluctuation.png) | 5・9・10・11 |

### 信号1～5で前工程の素材を再生

副産物1個と追加素材を再結合器に入れ、FEとQを供給します。信号番号からレシピ図が開けます。

| 信号 | 投入 | 製品 | 1回の費用 |
| --- | --- | --- | --- |
| [1](crafting/recovery-1.png) | 側帯光子 ×1、光子カプセル ×8 | 光子格子 ×4、フォノン結晶 ×2 | 10^156 FE ＋ 10^78 Q |
| [2](crafting/recovery-2.png) | ドリフト電子束 ×1、光子ウェハー ×4 | 電子ニュートリノスペクトル ×2、ミューニュートリノスペクトル ×2、タウニュートリノスペクトル ×2 | 10^212 FE ＋ 10^88 Q |
| [3](crafting/recovery-3.png) | 二次ミューオン ×1、キラル基板 ×2 | 左巻き層 ×2、右巻き層 ×2 | 10^282 FE ＋ 10^94 Q |
| [4](crafting/recovery-4.png) | 残留真空泡 ×1、鉄56試料 ×2 | 中性子縮退層 ×2、クォークプラズマ ×2 | 10^370 FE ＋ 10^102 Q |
| [5](crafting/recovery-5.png) | 計量揺らぎ ×1、反陽子トラップ ×1 | 真空共振器 ×2 | 10^464 FE ＋ 10^116 Q |

### 信号6～11で設備を強化

各ブロックは設置中に効果を発揮します。1台につき1個です。ダイヤモンド以上のツルハシで回収し、別の設備に移せます。配合、電力、必要な素材の総数は強化ブロックの製造前にレシピ図で確認できます。

| 番号 | ブロック | 信号とレシピ | 設置場所 | 効果 |
| --- | --- | --- | --- | --- |
| 452 | [光電子増倍管](items/photon_multiplier.png) | [信号6](recipes/photon_multiplier.png) | 干渉受信器の南隣 | 三光路干渉計の3製品と3スペクトルを4倍 |
| 453 | [スピン整列器](items/spin_aligner.png) | [信号7](recipes/spin_aligner.png) | 量子積層炉の真上 | 基板・左右の層・ディラックコアを2倍 |
| 454 | [中性子反射体](items/neutron_reflector.png) | [信号8](recipes/neutron_reflector.png) | 同位体分離塔・中性子圧縮機・恒星鍛造炉の真上 | 設置した1台の製品を2倍 |
| 455 | [真空共振空洞](items/vacuum_cavity.png) | [信号9](recipes/vacuum_cavity.png) | 粒子再結合器の真上 | 単種再生（信号1～5）の製品だけを2倍 |
| 456 | [対粒子トラップ](items/pair_trap.png) | [信号10](recipes/pair_trap.png) | 粒子対分離器・冷媒再生器の真上 | 電子束・陽電子束・フォノン結晶を8倍。カートリッジは等倍 |
| 457 | [コヒーレンス増幅器](items/coherence_array.png) | [信号11](recipes/coherence_array.png) | T6～T10制御器の真上 | 第1～3工程の主産物を2倍。副産物と宇宙の種子は等倍 |

信号がないときは手動です。信号12～15では材料から配合を自動判別して連続運転します。手動と自動判別で複数の配合が成立する場合は、信号1～11で指定するか、投入欄の材料を1配合分に絞ってください。

## 5基の巨大施設と宇宙の種子

[建設手順・16工程の必要量・信号の設定例](../frontier.md)をまとめました。第3工程の製品を二重巻線に加工して[量子組立炉](../../README.md#量子組立炉)で使って、前段階の結晶を更新します。

| 段階 | 施設の実機画像 | 建設図と測定目標 | 骨格の鉄ブロック |
| --- | --- | --- | ---: |
| T6 | [アクシオン暗黒物質望遠鏡](structures/axion_haloscope.png) | [161 × 33 × 49](crafting/frontier-6.png) | 2,648 |
| T7 | [ニュートラリーノ二相検出槽](structures/neutralino_chamber.png) | [129 × 65 × 129](crafting/frontier-7.png) | 4,566 |
| T8 | [グラビティーノ交差衝突器](structures/gravitino_collider.png) | [145 × 129 × 145](crafting/frontier-8.png) | 4,870 |
| T9 | [インフラトン真空膨張槽](structures/inflaton_chamber.png) | [161 × 97 × 161](crafting/frontier-9.png) | 5,306 |
| T10 | [プランク時空干渉天文台](structures/planck_observatory.png) | [193 × 161 × 193](crafting/frontier-10.png) | 8,304 |

制御器5台はPowah!のオーブで作ります。各工程のFEとQは中央と四隅の計5か所にそれぞれ必要です。素材はレシピ図に記載の個数を中央に納めてください。

| 番号 | アイテム | 製造設備 | 材料と消費量 |
| --- | --- | --- | --- |
| 425 | [アクシオン暗黒物質望遠鏡](items/axion_haloscope.png) | Energizing Orb | [2,000,000,000 FE](recipes/axion_haloscope.png) |
| 426 | [ニュートラリーノ二相検出槽](items/neutralino_chamber.png) | Energizing Orb | [2,000,000,000 FE](recipes/neutralino_chamber.png) |
| 427 | [グラビティーノ交差衝突器](items/gravitino_collider.png) | Energizing Orb | [2,000,000,000 FE](recipes/gravitino_collider.png) |
| 428 | [インフラトン真空膨張槽](items/inflaton_chamber.png) | Energizing Orb | [2,000,000,000 FE](recipes/inflaton_chamber.png) |
| 429 | [プランク時空干渉天文台](items/planck_observatory.png) | Energizing Orb | [2,000,000,000 FE](recipes/planck_observatory.png) |
| 430 | [軸性光子束](items/axial_photon.png) ×6 | アクシオン暗黒物質望遠鏡 | [各 10^160 FE ＋ 10^80 Q](recipes/axial_photon.png) |
| 431 | [再生光エコー](items/axion_echo.png) ×4 | アクシオン暗黒物質望遠鏡 | [各 10^164 FE ＋ 10^82 Q](recipes/axion_echo.png) |
| 432 | [アクシオン凝縮体](items/axion_condensate.png) ×16 | アクシオン暗黒物質望遠鏡 | [各 10^172 FE ＋ 10^88 Q](recipes/axion_condensate.png) |
| 433 | [原子核反跳記録](items/nuclear_recoil.png) ×3 | ニュートラリーノ二相検出槽 | [各 10^210 FE ＋ 10^88 Q](recipes/nuclear_recoil.png) |
| 434 | [背景事象記録](items/veto_trace.png) ×2 | ニュートラリーノ二相検出槽 | [各 10^214 FE ＋ 10^90 Q](recipes/veto_trace.png) |
| 435 | [ニュートラリーノ残存核](items/neutralino_relic.png) ×16 | ニュートラリーノ二相検出槽 | [各 10^232 FE ＋ 10^92 Q](recipes/neutralino_relic.png) |
| 436 | [スレプトン束](items/slepton_bunch.png) ×4 | グラビティーノ交差衝突器 | [各 10^280 FE ＋ 10^94 Q](recipes/slepton_bunch.png) |
| 437 | [反スレプトン束](items/antislepton_bunch.png) ×4 | グラビティーノ交差衝突器 | [各 10^290 FE ＋ 10^96 Q](recipes/antislepton_bunch.png) |
| 438 | [グラビティーノ崩壊残渣](items/gravitino_residue.png) ×16 | グラビティーノ交差衝突器 | [各 10^312 FE ＋ 10^98 Q](recipes/gravitino_residue.png) |
| 439 | [偽真空気泡](items/vacuum_bubble.png) ×3 | インフラトン真空膨張槽 | [各 10^362 FE ＋ 10^100 Q](recipes/vacuum_bubble.png) |
| 440 | [膨張真空ドメイン](items/expanded_domain.png) ×2 | インフラトン真空膨張槽 | [各 10^380 FE ＋ 10^106 Q](recipes/expanded_domain.png) |
| 441 | [インフラトン凍結モード](items/inflaton_mode.png) ×16 | インフラトン真空膨張槽 | [各 10^400 FE ＋ 10^110 Q](recipes/inflaton_mode.png) |
| 442 | [プランク時間標準器](items/planck_clock.png) ×2 | プランク時空干渉天文台 | [各 10^462 FE ＋ 10^116 Q](recipes/planck_clock.png) |
| 443 | [プランク長基準器](items/planck_ruler.png) ×2 | プランク時空干渉天文台 | [各 10^480 FE ＋ 10^118 Q](recipes/planck_ruler.png) |
| 444 | [量子時空計量](items/planck_metric.png) ×16 | プランク時空干渉天文台 | [各 10^500 FE ＋ 10^122 Q](recipes/planck_metric.png) |
| 445 | [宇宙の種子](items/universe_seed.png) | プランク時空干渉天文台 | [各 10^650 FE ＋ 10^154 Q](recipes/universe_seed.png) |

## 位相投射台と上位5段階

[259 位相投射台の外観](items/phase_pedestal.png) ・ [4基分のレシピ](recipes/phase_pedestal.png) ・ [投射中の様子](crafting/projectors.png) ・ [機械の操作画面](crafting/console.png) ・ [各台の設定画面](crafting/settings.png)

装置と同じ高さで北・東・南・西の各2ブロック先に投射台を置きます。量子組立炉では北に更新元、東に副材料を置き、中央の先頭枠は空けます。量子積層炉のディラックコア製造では、左右の層、光子格子、真空共振器を1点ずつ4基に分けて置けます。素材の出し入れと位相の設定は各台で行います。

![上位の機器と使用部品](crafting/upper-tiers.png)

表の番号から材料と製品の画像を開けます。T6以降は結晶を含む全配合で、前段階以上のコイル8本が必要です。[段階ごとの性能と納入量](../../README.md#上位機械の実物搬入)

| 機種 | T6 アクシオン | T7 ニュートラリーノ | T8 グラビティーノ | T9 インフラトン | T10 プランク |
| --- | ---: | ---: | ---: | ---: | ---: |
| 結晶 | [260](recipes/crystal_axion.png) | [293](recipes/crystal_neutralino.png) | [326](recipes/crystal_gravitino.png) | [359](recipes/crystal_inflaton.png) | [392](recipes/crystal_planck.png) |
| キャパシタ | [261](recipes/capacitor_axion.png) | [294](recipes/capacitor_neutralino.png) | [327](recipes/capacitor_gravitino.png) | [360](recipes/capacitor_inflaton.png) | [393](recipes/capacitor_planck.png) |
| 結晶ブロック | [262](recipes/crystal_block_axion.png) | [295](recipes/crystal_block_neutralino.png) | [328](recipes/crystal_block_gravitino.png) | [361](recipes/crystal_block_inflaton.png) | [394](recipes/crystal_block_planck.png) |
| ソーラーパネル | [263](recipes/solar_panel_axion.png) | [296](recipes/solar_panel_neutralino.png) | [329](recipes/solar_panel_gravitino.png) | [362](recipes/solar_panel_inflaton.png) | [395](recipes/solar_panel_planck.png) |
| ファーネター | [264](recipes/furnator_axion.png) | [297](recipes/furnator_neutralino.png) | [330](recipes/furnator_gravitino.png) | [363](recipes/furnator_inflaton.png) | [396](recipes/furnator_planck.png) |
| マグマター | [265](recipes/magmator_axion.png) | [298](recipes/magmator_neutralino.png) | [331](recipes/magmator_gravitino.png) | [364](recipes/magmator_inflaton.png) | [397](recipes/magmator_planck.png) |
| 熱発電機 | [266](recipes/thermo_generator_axion.png) | [299](recipes/thermo_generator_neutralino.png) | [332](recipes/thermo_generator_gravitino.png) | [365](recipes/thermo_generator_inflaton.png) | [398](recipes/thermo_generator_planck.png) |
| リアクター | [267](recipes/reactor_axion.png) | [300](recipes/reactor_neutralino.png) | [333](recipes/reactor_gravitino.png) | [366](recipes/reactor_inflaton.png) | [399](recipes/reactor_planck.png) |
| エネルギーセル | [268](recipes/energy_cell_axion.png) | [301](recipes/energy_cell_neutralino.png) | [334](recipes/energy_cell_gravitino.png) | [367](recipes/energy_cell_inflaton.png) | [400](recipes/energy_cell_planck.png) |
| エンダーセル | [269](recipes/ender_cell_axion.png) | [302](recipes/ender_cell_neutralino.png) | [335](recipes/ender_cell_gravitino.png) | [368](recipes/ender_cell_inflaton.png) | [401](recipes/ender_cell_planck.png) |
| エンダーゲート | [270](recipes/ender_gate_axion.png) | [303](recipes/ender_gate_neutralino.png) | [336](recipes/ender_gate_gravitino.png) | [369](recipes/ender_gate_inflaton.png) | [402](recipes/ender_gate_planck.png) |
| プレイヤートランスミッター | [271](recipes/player_transmitter_axion.png) | [304](recipes/player_transmitter_neutralino.png) | [337](recipes/player_transmitter_gravitino.png) | [370](recipes/player_transmitter_inflaton.png) | [403](recipes/player_transmitter_planck.png) |
| バッテリー | [272](recipes/battery_axion.png) | [305](recipes/battery_neutralino.png) | [338](recipes/battery_gravitino.png) | [371](recipes/battery_inflaton.png) | [404](recipes/battery_planck.png) |
| エネルギーホッパー | [273](recipes/energy_hopper_axion.png) | [306](recipes/energy_hopper_neutralino.png) | [339](recipes/energy_hopper_gravitino.png) | [372](recipes/energy_hopper_inflaton.png) | [405](recipes/energy_hopper_planck.png) |
| エネルギーディスチャージャー | [274](recipes/energy_discharger_axion.png) | [307](recipes/energy_discharger_neutralino.png) | [340](recipes/energy_discharger_gravitino.png) | [373](recipes/energy_discharger_inflaton.png) | [406](recipes/energy_discharger_planck.png) |
| エナジャイジングロッド | [275](recipes/energizing_rod_axion.png) | [308](recipes/energizing_rod_neutralino.png) | [341](recipes/energizing_rod_gravitino.png) | [374](recipes/energizing_rod_inflaton.png) | [407](recipes/energizing_rod_planck.png) |
| エナジャイジングオーブ | [276](recipes/energizing_orb_axion.png) | [309](recipes/energizing_orb_neutralino.png) | [342](recipes/energizing_orb_gravitino.png) | [375](recipes/energizing_orb_inflaton.png) | [408](recipes/energizing_orb_planck.png) |
| 光子集光器 | [277](recipes/photon_collector_axion.png) | [310](recipes/photon_collector_neutralino.png) | [343](recipes/photon_collector_gravitino.png) | [376](recipes/photon_collector_inflaton.png) | [409](recipes/photon_collector_planck.png) |
| 粒子加速器 | [278](recipes/particle_accelerator_axion.png) | [311](recipes/particle_accelerator_neutralino.png) | [344](recipes/particle_accelerator_gravitino.png) | [377](recipes/particle_accelerator_inflaton.png) | [410](recipes/particle_accelerator_planck.png) |
| 超伝導コイル | [279](recipes/magnetic_coil_axion.png) | [312](recipes/magnetic_coil_neutralino.png) | [345](recipes/magnetic_coil_gravitino.png) | [378](recipes/magnetic_coil_inflaton.png) | [411](recipes/magnetic_coil_planck.png) |
| エネルギーケーブル | [280](recipes/energy_cable_axion.png) | [313](recipes/energy_cable_neutralino.png) | [346](recipes/energy_cable_gravitino.png) | [379](recipes/energy_cable_inflaton.png) | [412](recipes/energy_cable_planck.png) |
| クォーク管 | [281](recipes/quark_pipe_axion.png) | [314](recipes/quark_pipe_neutralino.png) | [347](recipes/quark_pipe_gravitino.png) | [380](recipes/quark_pipe_inflaton.png) | [413](recipes/quark_pipe_planck.png) |
| 量子複合管 | [282](recipes/phase_pipe_axion.png) | [315](recipes/phase_pipe_neutralino.png) | [348](recipes/phase_pipe_gravitino.png) | [381](recipes/phase_pipe_inflaton.png) | [414](recipes/phase_pipe_planck.png) |
| アイテム管 | [283](recipes/item_pipe_axion.png) | [316](recipes/item_pipe_neutralino.png) | [349](recipes/item_pipe_gravitino.png) | [382](recipes/item_pipe_inflaton.png) | [415](recipes/item_pipe_planck.png) |
| 流体管 | [284](recipes/fluid_pipe_axion.png) | [317](recipes/fluid_pipe_neutralino.png) | [350](recipes/fluid_pipe_gravitino.png) | [383](recipes/fluid_pipe_inflaton.png) | [416](recipes/fluid_pipe_planck.png) |
| 万能管 | [285](recipes/universal_pipe_axion.png) | [318](recipes/universal_pipe_neutralino.png) | [351](recipes/universal_pipe_gravitino.png) | [384](recipes/universal_pipe_inflaton.png) | [417](recipes/universal_pipe_planck.png) |
| プラズマ熱源 | [286](recipes/plasma_source_axion.png) | [319](recipes/plasma_source_neutralino.png) | [352](recipes/plasma_source_gravitino.png) | [385](recipes/plasma_source_inflaton.png) | [418](recipes/plasma_source_planck.png) |
| 超流動冷却液バケツ | [287](recipes/coolant_bucket_axion.png) | [320](recipes/coolant_bucket_neutralino.png) | [353](recipes/coolant_bucket_gravitino.png) | [386](recipes/coolant_bucket_inflaton.png) | [419](recipes/coolant_bucket_planck.png) |
| 電気精錬炉 | [288](recipes/electric_smelter_axion.png) | [321](recipes/electric_smelter_neutralino.png) | [354](recipes/electric_smelter_gravitino.png) | [387](recipes/electric_smelter_inflaton.png) | [420](recipes/electric_smelter_planck.png) |
| 衝撃粉砕機 | [289](recipes/impact_crusher_axion.png) | [322](recipes/impact_crusher_neutralino.png) | [355](recipes/impact_crusher_gravitino.png) | [388](recipes/impact_crusher_inflaton.png) | [421](recipes/impact_crusher_planck.png) |
| 精密圧延機 | [290](recipes/rolling_mill_axion.png) | [323](recipes/rolling_mill_neutralino.png) | [356](recipes/rolling_mill_gravitino.png) | [389](recipes/rolling_mill_inflaton.png) | [422](recipes/rolling_mill_planck.png) |
| 遠心分離機 | [291](recipes/centrifuge_axion.png) | [324](recipes/centrifuge_neutralino.png) | [357](recipes/centrifuge_gravitino.png) | [390](recipes/centrifuge_inflaton.png) | [423](recipes/centrifuge_planck.png) |
| レーザー加工機 | [292](recipes/laser_etcher_axion.png) | [325](recipes/laser_etcher_neutralino.png) | [358](recipes/laser_etcher_gravitino.png) | [391](recipes/laser_etcher_inflaton.png) | [424](recipes/laser_etcher_planck.png) |

## 地層掘削と恒星鍛造

[掘削機と資源庫の接続図](crafting/strata.png) ・ [長基線干渉計の全景](../beamline.png) ・ [4工程の磁場設定と必要量](crafting/stellar.png) ・ [運転手順](../../README.md#地層掘削と恒星鍛造)

| 番号 | アイテム | 製造設備 | 材料と消費量 |
| ---: | --- | --- | --- |
| 245 | [量子地層掘削機](items/strata_drill.png) | Energizing Orb | [240,000,000 FE](recipes/strata_drill.png) |
| 246 | [量子資源庫](items/resource_vault.png) | Energizing Orb | [160,000,000 FE](recipes/resource_vault.png) |
| 247 | [物質バス](items/matter_bus.png) | Energizing Orb | [40,000,000 FE](recipes/matter_bus.png) |
| 248 | [フレーバー検出器](items/flavor_detector.png) | Energizing Orb | [2,000,000,000 FE](recipes/flavor_detector.png) |
| 249 | [同位体分離塔](items/isotope_column.png) | Energizing Orb | [2,000,000,000 FE](recipes/isotope_column.png) |
| 250 | [中性子圧縮機](items/neutron_compressor.png) | Energizing Orb | [2,000,000,000 FE](recipes/neutron_compressor.png) |
| 251 | [恒星鍛造炉](items/stellar_forge.png) | Energizing Orb | [2,000,000,000 FE](recipes/stellar_forge.png) |
| 252 | [電子ニュートリノスペクトル](items/electron_spectrum.png) | 長基線干渉計 ＋ フレーバー検出器 | [両端で各 10^99 FE ＋ 10^95 Q](recipes/electron_spectrum.png) |
| 253 | [ミューニュートリノスペクトル](items/muon_spectrum.png) | 長基線干渉計 ＋ フレーバー検出器 | [両端で各 10^99 FE ＋ 10^95 Q](recipes/muon_spectrum.png) |
| 254 | [タウニュートリノスペクトル](items/tau_spectrum.png) | 長基線干渉計 ＋ フレーバー検出器 | [両端で各 10^99 FE ＋ 10^95 Q](recipes/tau_spectrum.png) |
| 255 | [鉄56試料](items/iron_isotope.png) | 同位体分離塔 | [10^100 FE ＋ 10^96 Q](recipes/iron_isotope.png) |
| 256 | [中性子縮退層](items/neutron_lamella.png) | 中性子圧縮機 | [2 ×（10^100 FE ＋ 10^96 Q）](recipes/neutron_lamella.png) |
| 257 | [クォークプラズマ](items/quark_plasma.png) | 中性子圧縮機 | [2 ×（10^100 FE ＋ 10^96 Q）](recipes/quark_plasma.png) |
| 258 | [パルサーコア](items/pulsar_core.png) | 恒星鍛造炉 | [10^101 FE ＋ 10^97 Q](recipes/pulsar_core.png) |

## 三光路干渉計とディラックコア

[運転中の設備](../beamline.png) ・ [平面図と信号の設定](crafting/beamline.png) ・ [柱の建て方と合成素材16種](crafting/synthesis.png) ・ [ラインの組み方](../../README.md#三光路干渉計とディラックコア)

| 番号 | アイテム | 製造設備 | 材料と消費量 |
| ---: | --- | --- | --- |
| 227 | [粒子対分離器](items/pair_separator.png) | Energizing Orb | [2,000,000,000 FE](recipes/pair_separator.png) |
| 228 | [三光路分岐器](items/beam_splitter.png) | Energizing Orb | [2,000,000,000 FE](recipes/beam_splitter.png) |
| 229 | [偏向プリズム](items/beam_prism.png) | Energizing Orb | [2,000,000,000 FE](recipes/beam_prism.png) |
| 230 | [干渉受信器](items/beam_receiver.png) | Energizing Orb | [2,000,000,000 FE](recipes/beam_receiver.png) |
| 231 | [冷媒再生器](items/cryostat.png) | Energizing Orb | [2,000,000,000 FE](recipes/cryostat.png) |
| 232 | [量子積層炉](items/quantum_laminator.png) | Energizing Orb | [2,000,000,000 FE](recipes/quantum_laminator.png) |
| 233 | [冷却カートリッジ](items/cold_cartridge.png) | Energizing Orb | [2,000,000,000 FE](recipes/cold_cartridge.png) |
| 234 | [電子束](items/electron_bunch.png) | 粒子対分離器 | [10^76 FE ＋ 10^72 Q](recipes/electron_bunch.png) |
| 235 | [陽電子束](items/positron_bunch.png) | 粒子対分離器 | [10^76 FE ＋ 10^72 Q](recipes/positron_bunch.png) |
| 236 | [熱飽和カートリッジ](items/hot_cartridge.png) | 粒子対分離器 | [10^76 FE ＋ 10^72 Q](recipes/hot_cartridge.png) |
| 237 | [光子格子](items/photonic_lattice.png) | 三光路分岐器 ＋ 干渉受信器 | [両端で各 10^75 FE ＋ 10^71 Q](recipes/photonic_lattice.png) |
| 238 | [ミューオン触媒](items/muon_catalyst.png) | 三光路分岐器 ＋ 干渉受信器 | [両端で各 10^76 FE ＋ 10^72 Q](recipes/muon_catalyst.png) |
| 239 | [タウ粒子凝縮体](items/tau_condensate.png) | 三光路分岐器 ＋ 干渉受信器 | [両端で各 10^77 FE ＋ 10^73 Q](recipes/tau_condensate.png) |
| 240 | [フォノン結晶](items/phonon_crystal.png) | 冷媒再生器 | [10^74 FE ＋ 10^70 Q](recipes/phonon_crystal.png) |
| 241 | [キラル基板](items/chiral_substrate.png) | 量子積層炉 | [10^78 FE ＋ 10^74 Q](recipes/chiral_substrate.png) |
| 242 | [左巻き層](items/left_winding.png) | 量子積層炉 | [10^80 FE ＋ 10^76 Q](recipes/left_winding.png) |
| 243 | [右巻き層](items/right_winding.png) | 量子積層炉 | [10^80 FE ＋ 10^76 Q](recipes/right_winding.png) |
| 244 | [ディラックコア](items/dirac_core.png) | 量子積層炉 | [10^84 FE ＋ 10^80 Q](recipes/dirac_core.png) |

234～236は同じ分離工程から一緒に出ます。冷却カートリッジは初回にオーブで作り、2回目からは[フォノン結晶と一緒に再生](recipes/phonon_crystal.png)できます。

## 真空共振器の製造

| 番号 | アイコン | 製造方法 | 画像 |
| --- | --- | --- | --- |
| 224 | [陽電子トラップ](items/positron_trap.png) | 6種の素材をオーブで加工 | [配合](recipes/positron_trap.png) |
| 225 | [反陽子トラップ](items/antiproton_trap.png) | 超大型加速器で重力子・結晶ブロックを衝突させる | [捕獲](recipes/antiproton_trap.png) |
| 226 | [真空共振器](items/vacuum_resonator.png) | 2種のトラップと、位相を合わせた量子組立炉・重力子セル4台で合成 | [配置と手順](recipes/vacuum_resonator.png) |

[充填量による目標の変化と装着効果](../../README.md#真空共振器)

## 基礎設備と素材

![基礎の14種](index-1.png)

| 完成品 | 入手方法 | 基本消費量 |
| --- | --- | ---: |
| [量子転移鍵 ×1](recipes/quantum_key.png) | Energizing Orb | 120,000,000 FE |
| [量子鉱石 ×1](recipes/quantum_ore.png) | 採掘 | 消費電力なし |
| [量子合金 ×2](recipes/quantum_alloy.png) | Energizing Orb | 80,000,000 FE |
| [光子カプセル ×2](recipes/photon_capsule.png) | Energizing Orb | 32,000,000 FE |
| [極低温ゲル ×4](recipes/cryogel.png) | Energizing Orb | 4,000,000 FE |
| [量子パイプ ×8](recipes/quantum_pipe.png) | Energizing Orb | 20,000,000 FE |
| [光子集光器 ×1](recipes/photon_collector.png) | Energizing Orb | 500,000,000 FE |
| [粒子加速器 ×1](recipes/particle_accelerator.png) | Energizing Orb | 800,000,000 FE |
| [超伝導コイル ×4](recipes/magnetic_coil.png) | Energizing Orb | 200,000,000 FE |
| [クォーク凝縮核 ×1](recipes/quark_core.png) | 粒子加速器 | 10^20 FE   +   10^16 Q |
| [タキオン粒子 ×1](recipes/tachyon_particle.png) | 粒子加速器 | 10^24 FE   +   10^20 Q |
| [タキオンコア ×1](recipes/tachyon_core.png) | Energizing Orb | 2,000,000,000 FE |
| [ヒッグス場コア ×1](recipes/higgs_core.png) | 粒子加速器 | 10^36 FE   +   10^32 Q |
| [量子組立炉 ×1](recipes/assembly_matrix.png) | Energizing Orb | 1,600,000,000 FE |

## 上位機器と配管

量子組立炉の投入欄に更新元、副材料の順で入れて起動します。両手に材料を持って直接組み立てることもできます。キャパシタの副材料は同じ段階の結晶です。下の表はT1～T5、[上位5段階](#位相投射台と上位5段階)はT6～T10です。

[実物搬入の206レシピ](index.html#bulk) ・ [炉の強化と組立時間を計算](index.html#matrix) ・ [工業ライン](#工業ライン)

実物搬入の配合では、画像下段の6種類をすべて消費します。投入枠から追加するか、量子資源庫、物質バス、稼働中のMEインターフェース、1.21.1の公開QIOダッシュボードを炉の側面に置いて通電します。完成品は右の製品枠から回収します。

| 段階 | 光子 | グルーオン | タキオン | ヒッグス | 重力子 |
| --- | ---: | ---: | ---: | ---: | ---: |
| 1台の素材合計 | 32兆 | 3,200兆 | 32京 | 3,200京 | 32垓 |
| コイル8本の最低段階 | T0 通常 | T1 光子 | T2 グルーオン | T3 タキオン | T4 ヒッグス |
| 納入後の組立時間 | 1分 | 2分 | 4分 | 8分 | 16分 |

コイル8本の最低段階が上がるごとに速度が4倍になります。炉本体は量子合金で強化すると毎回2倍、最大18回です。結晶、キャパシタ、結晶ブロック、コイル、配管、熱源、冷却液、光子型の工業機械5台は起動材料だけで即時加工できます。

![上位素材・発電・蓄電・無線・電池](index-2.png)

| 系統 | 光子 | グルーオン | タキオン | ヒッグス | 重力子 |
| --- | --- | --- | --- | --- | --- |
| 結晶 | [015](recipes/crystal_photon.png) | [016](recipes/crystal_gluon.png) | [017](recipes/crystal_tachyon.png) | [018](recipes/crystal_higgs.png) | [019](recipes/crystal_graviton.png) |
| キャパシタ | [020](recipes/capacitor_photon.png) | [021](recipes/capacitor_gluon.png) | [022](recipes/capacitor_tachyon.png) | [023](recipes/capacitor_higgs.png) | [024](recipes/capacitor_graviton.png) |
| 結晶ブロック | [025](recipes/crystal_block_photon.png) | [026](recipes/crystal_block_gluon.png) | [027](recipes/crystal_block_tachyon.png) | [028](recipes/crystal_block_higgs.png) | [029](recipes/crystal_block_graviton.png) |
| ソーラーパネル | [030](recipes/solar_panel_photon.png) | [031](recipes/solar_panel_gluon.png) | [032](recipes/solar_panel_tachyon.png) | [033](recipes/solar_panel_higgs.png) | [034](recipes/solar_panel_graviton.png) |
| ファーネター | [035](recipes/furnator_photon.png) | [036](recipes/furnator_gluon.png) | [037](recipes/furnator_tachyon.png) | [038](recipes/furnator_higgs.png) | [039](recipes/furnator_graviton.png) |
| マグマター | [040](recipes/magmator_photon.png) | [041](recipes/magmator_gluon.png) | [042](recipes/magmator_tachyon.png) | [043](recipes/magmator_higgs.png) | [044](recipes/magmator_graviton.png) |
| 熱発電機 | [045](recipes/thermo_generator_photon.png) | [046](recipes/thermo_generator_gluon.png) | [047](recipes/thermo_generator_tachyon.png) | [048](recipes/thermo_generator_higgs.png) | [049](recipes/thermo_generator_graviton.png) |
| リアクター | [050](recipes/reactor_photon.png) | [051](recipes/reactor_gluon.png) | [052](recipes/reactor_tachyon.png) | [053](recipes/reactor_higgs.png) | [054](recipes/reactor_graviton.png) |
| エネルギーセル | [055](recipes/energy_cell_photon.png) | [056](recipes/energy_cell_gluon.png) | [057](recipes/energy_cell_tachyon.png) | [058](recipes/energy_cell_higgs.png) | [059](recipes/energy_cell_graviton.png) |
| エンダーセル | [060](recipes/ender_cell_photon.png) | [061](recipes/ender_cell_gluon.png) | [062](recipes/ender_cell_tachyon.png) | [063](recipes/ender_cell_higgs.png) | [064](recipes/ender_cell_graviton.png) |
| エンダーゲート | [065](recipes/ender_gate_photon.png) | [066](recipes/ender_gate_gluon.png) | [067](recipes/ender_gate_tachyon.png) | [068](recipes/ender_gate_higgs.png) | [069](recipes/ender_gate_graviton.png) |
| プレイヤートランスミッター | [070](recipes/player_transmitter_photon.png) | [071](recipes/player_transmitter_gluon.png) | [072](recipes/player_transmitter_tachyon.png) | [073](recipes/player_transmitter_higgs.png) | [074](recipes/player_transmitter_graviton.png) |
| バッテリー | [075](recipes/battery_photon.png) | [076](recipes/battery_gluon.png) | [077](recipes/battery_tachyon.png) | [078](recipes/battery_higgs.png) | [079](recipes/battery_graviton.png) |

![上位充放電・加工・配管](index-3.png)

| 系統 | 光子 | グルーオン | タキオン | ヒッグス | 重力子 |
| --- | --- | --- | --- | --- | --- |
| エネルギーホッパー | [080](recipes/energy_hopper_photon.png) | [081](recipes/energy_hopper_gluon.png) | [082](recipes/energy_hopper_tachyon.png) | [083](recipes/energy_hopper_higgs.png) | [084](recipes/energy_hopper_graviton.png) |
| エネルギーディスチャージャー | [085](recipes/energy_discharger_photon.png) | [086](recipes/energy_discharger_gluon.png) | [087](recipes/energy_discharger_tachyon.png) | [088](recipes/energy_discharger_higgs.png) | [089](recipes/energy_discharger_graviton.png) |
| エナジャイジングロッド | [090](recipes/energizing_rod_photon.png) | [091](recipes/energizing_rod_gluon.png) | [092](recipes/energizing_rod_tachyon.png) | [093](recipes/energizing_rod_higgs.png) | [094](recipes/energizing_rod_graviton.png) |
| エナジャイジングオーブ | [095](recipes/energizing_orb_photon.png) | [096](recipes/energizing_orb_gluon.png) | [097](recipes/energizing_orb_tachyon.png) | [098](recipes/energizing_orb_higgs.png) | [099](recipes/energizing_orb_graviton.png) |
| 光子集光器 | [100](recipes/photon_collector_photon.png) | [101](recipes/photon_collector_gluon.png) | [102](recipes/photon_collector_tachyon.png) | [103](recipes/photon_collector_higgs.png) | [104](recipes/photon_collector_graviton.png) |
| 粒子加速器 | [105](recipes/particle_accelerator_photon.png) | [106](recipes/particle_accelerator_gluon.png) | [107](recipes/particle_accelerator_tachyon.png) | [108](recipes/particle_accelerator_higgs.png) | [109](recipes/particle_accelerator_graviton.png) |
| 超伝導コイル | [110](recipes/magnetic_coil_photon.png) | [111](recipes/magnetic_coil_gluon.png) | [112](recipes/magnetic_coil_tachyon.png) | [113](recipes/magnetic_coil_higgs.png) | [114](recipes/magnetic_coil_graviton.png) |
| エネルギーケーブル | [115](recipes/energy_cable_photon.png) | [116](recipes/energy_cable_gluon.png) | [117](recipes/energy_cable_tachyon.png) | [118](recipes/energy_cable_higgs.png) | [119](recipes/energy_cable_graviton.png) |
| クォーク管 | [120](recipes/quark_pipe_photon.png) | [121](recipes/quark_pipe_gluon.png) | [122](recipes/quark_pipe_tachyon.png) | [123](recipes/quark_pipe_higgs.png) | [124](recipes/quark_pipe_graviton.png) |
| 量子複合管 | [125](recipes/phase_pipe_photon.png) | [126](recipes/phase_pipe_gluon.png) | [127](recipes/phase_pipe_tachyon.png) | [128](recipes/phase_pipe_higgs.png) | [129](recipes/phase_pipe_graviton.png) |
| アイテム管 | [130](recipes/item_pipe_photon.png) | [131](recipes/item_pipe_gluon.png) | [132](recipes/item_pipe_tachyon.png) | [133](recipes/item_pipe_higgs.png) | [134](recipes/item_pipe_graviton.png) |
| 流体管 | [135](recipes/fluid_pipe_photon.png) | [136](recipes/fluid_pipe_gluon.png) | [137](recipes/fluid_pipe_tachyon.png) | [138](recipes/fluid_pipe_higgs.png) | [139](recipes/fluid_pipe_graviton.png) |
| 万能管 | [140](recipes/universal_pipe_photon.png) | [141](recipes/universal_pipe_gluon.png) | [142](recipes/universal_pipe_tachyon.png) | [143](recipes/universal_pipe_higgs.png) | [144](recipes/universal_pipe_graviton.png) |
| プラズマ熱源 | [145](recipes/plasma_source_photon.png) | [146](recipes/plasma_source_gluon.png) | [147](recipes/plasma_source_tachyon.png) | [148](recipes/plasma_source_higgs.png) | [149](recipes/plasma_source_graviton.png) |
| 超流動冷却液バケツ | [150](recipes/coolant_bucket_photon.png) | [151](recipes/coolant_bucket_gluon.png) | [152](recipes/coolant_bucket_tachyon.png) | [153](recipes/coolant_bucket_higgs.png) | [154](recipes/coolant_bucket_graviton.png) |

## 無限生成と貯蔵

![無限水生成機・無限溶岩生成機・量子流体タンク](index-4.png)

| 完成品 | 作り方 | 材料 |
| --- | --- | --- |
| [155　無限水生成機](recipes/infinite_water_generator.png) | 手持ちクラフト | 水入りバケツ ×1、丸石 ×3 |
| [156　無限溶岩生成機](recipes/infinite_lava_generator.png) | 手持ちクラフト | 溶岩入りバケツ ×1、丸石 ×3 |
| [157　量子流体タンク](recipes/quantum_fluid_tank.png) | 量子組立炉 | 大釜 ×1、重力子・流体管 ×8、素材6種で32垓個、起動時に10⁶⁴ FE と10⁶⁰ Q |

生成機は配置自由で、空バケツが1個戻ります。設置後はそのバケツで右クリックしてくめます。木のツルハシで回収できます。[配置例](../infinite-fluids.png) のように隣の大釜へ自動供給でき、終盤には量子流体タンクと接続できます。

## 加工機のクラフト

各図の原料1個のFEは毎tick最初の64個の基礎単価です。65個目以降は[累進料金表](../stellar-industry.md)を適用します。[抽出・増幅表](crafting/extraction.png)は `python3 scripts/harvest_chart.py` で再生成できます。

作業台の中央には元の道具を置き、次の段階からは同じ機種の前段階を置きます。四隅は鉄インゴット、左右は各段階のキャパシタ、上は磁束母材（次段から機種別部品）、下は誘電体ケーシングです。強化すると蓄電量と排出待ちの製品が引き継がれます。

| 加工機 | スターター | ベーシック | ハーデンド | ブレイジング | ニオティック | スピリテッド | ニトロ |
| --- | --- | --- | --- | --- | --- | --- | --- |
| 電気精錬炉 | [189](recipes/electric_smelter_starter.png) | [190](recipes/electric_smelter_basic.png) | [191](recipes/electric_smelter_hardened.png) | [192](recipes/electric_smelter_blazing.png) | [193](recipes/electric_smelter_niotic.png) | [194](recipes/electric_smelter_spirited.png) | [195](recipes/electric_smelter_nitro.png) |
| 衝撃粉砕機 | [196](recipes/impact_crusher_starter.png) | [197](recipes/impact_crusher_basic.png) | [198](recipes/impact_crusher_hardened.png) | [199](recipes/impact_crusher_blazing.png) | [200](recipes/impact_crusher_niotic.png) | [201](recipes/impact_crusher_spirited.png) | [202](recipes/impact_crusher_nitro.png) |
| 精密圧延機 | [203](recipes/rolling_mill_starter.png) | [204](recipes/rolling_mill_basic.png) | [205](recipes/rolling_mill_hardened.png) | [206](recipes/rolling_mill_blazing.png) | [207](recipes/rolling_mill_niotic.png) | [208](recipes/rolling_mill_spirited.png) | [209](recipes/rolling_mill_nitro.png) |
| 遠心分離機 | [210](recipes/centrifuge_starter.png) | [211](recipes/centrifuge_basic.png) | [212](recipes/centrifuge_hardened.png) | [213](recipes/centrifuge_blazing.png) | [214](recipes/centrifuge_niotic.png) | [215](recipes/centrifuge_spirited.png) | [216](recipes/centrifuge_nitro.png) |
| レーザー加工機 | [217](recipes/laser_etcher_starter.png) | [218](recipes/laser_etcher_basic.png) | [219](recipes/laser_etcher_hardened.png) | [220](recipes/laser_etcher_blazing.png) | [221](recipes/laser_etcher_niotic.png) | [222](recipes/laser_etcher_spirited.png) | [223](recipes/laser_etcher_nitro.png) |
| 原料の上限（個/t） | 1 | 4 | 16 | 64 | 256 | 1,024 | 4,096 |

[Powah! 本体の106配合](powah/README.md) ・ [通常ランク35台の画像](index.html#workshop)

光子型にはニトロ型と機種別の専用部品を使います。

[T1 光子](crafting/factory-1.png) ・ [T2 グルーオン](crafting/factory-2.png) ・ [T3 タキオン](crafting/factory-3.png) ・ [T4 ヒッグス](crafting/factory-4.png) ・ [T5 重力子](crafting/factory-5.png)

[T6 アクシオン](crafting/factory-6.png) ・ [T7 ニュートラリーノ](crafting/factory-7.png) ・ [T8 グラビティーノ](crafting/factory-8.png) ・ [T9 インフラトン](crafting/factory-9.png) ・ [T10 プランク](crafting/factory-10.png)

[光子・結晶](recipes/crystal_photon.png)を使って[光子・キャパシタ](recipes/capacitor_photon.png)を作ります。図の材料を[量子組立炉](crafting/assembly.png)の本体・触媒の枠に入れて起動します。T2以降は各行の右側にある6種類の現物も搬入します。

![光子の加工機5台で使う主手と副手の材料、完成品と用途](crafting/factory-1.png)

## 工業ライン

[同じ光子段階で5機種を比較](factories.png) ・ [設置した状態](factory-floor.png) ・ [専用の投入枠と製品枠](crafting/console.png)

機械の正面は設置した人を向きます。精錬炉は炉口、粉砕機は上下の歯、圧延機はローラーと銅箔、遠心分離機は試料管、レーザー加工機は照射ヘッドが目印です。

![工業設備と中間素材](index-5.png)

加工機の左の枠に原料を入れ、右から製品を取り出します。倉庫内加工は先頭の投入枠に見本を置き、側面に量子資源庫・物質バス・MEインターフェース・公開QIOダッシュボードのいずれかを接続して通電します。QIOとMek印の加工レシピ4件は1.21.1版で使用できます。

| 52件の加工レシピ | 光子 | グルーオン | タキオン | ヒッグス | 重力子 |
| --- | --- | --- | --- | --- | --- |
| [電気精錬炉の加工表](process-electric_smelter.png) | [158](recipes/electric_smelter_photon.png) | [159](recipes/electric_smelter_gluon.png) | [160](recipes/electric_smelter_tachyon.png) | [161](recipes/electric_smelter_higgs.png) | [162](recipes/electric_smelter_graviton.png) |
| [衝撃粉砕機の加工表](process-impact_crusher.png) | [163](recipes/impact_crusher_photon.png) | [164](recipes/impact_crusher_gluon.png) | [165](recipes/impact_crusher_tachyon.png) | [166](recipes/impact_crusher_higgs.png) | [167](recipes/impact_crusher_graviton.png) |
| [精密圧延機の加工表](process-rolling_mill.png) | [168](recipes/rolling_mill_photon.png) | [169](recipes/rolling_mill_gluon.png) | [170](recipes/rolling_mill_tachyon.png) | [171](recipes/rolling_mill_higgs.png) | [172](recipes/rolling_mill_graviton.png) |
| [遠心分離機の加工表](process-centrifuge.png) | [173](recipes/centrifuge_photon.png) | [174](recipes/centrifuge_gluon.png) | [175](recipes/centrifuge_tachyon.png) | [176](recipes/centrifuge_higgs.png) | [177](recipes/centrifuge_graviton.png) |
| [レーザー加工機の加工表](process-laser_etcher.png) | [178](recipes/laser_etcher_photon.png) | [179](recipes/laser_etcher_gluon.png) | [180](recipes/laser_etcher_tachyon.png) | [181](recipes/laser_etcher_higgs.png) | [182](recipes/laser_etcher_graviton.png) |

[183 鉄粉](recipes/iron_dust.png) ・ [184 金粉](recipes/gold_dust.png) ・ [185 銅粉](recipes/copper_dust.png) ・ [186 精密銅箔](recipes/copper_foil.png) ・ [187 超伝導材](recipes/superconductor.png) ・ [188 光子ウェハー](recipes/photonic_wafer.png)

1〜653の画像は Minecraft 1.21.1 版のゲーム内アイテム描画を使った説明図です。基礎レシピは標準設定の消費量で、上位オーブと上位加速器の割引適用前です。採掘はツルハシを素材として消費しません。
