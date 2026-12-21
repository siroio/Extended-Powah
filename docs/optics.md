# マルチブロックと光学演出

[12秒の実機動画](quantum-optics.mp4) ・ [巨大施設の組み立て方](frontier.md) ・ [導入手順](../README.md#導入)

**強い発光と歪みがあります。** 動画は量子組立炉、ディラックコア、真空膨張槽、時空干渉天文台の順に各3秒間です。Minecraft 1.21.1 の検証ワールドで撮影したフレームを毎秒20枚でつないでいます。音声はありません。

![プランク時空干渉天文台の中央で回転する5次元超立方体](optics/planck.png)

## 光を追う

上位5施設では、四隅のバンクから進む発光点が中央へ到達すると屈折が最大になり、その後ゆっくり待機回転に戻ります。T9・T10は外周から全体を眺めたあと、内側のコイルの間から中央を見ると、奥行き方向で辺が入れ替わる様子を追えます。

| 施設の全景 | 見どころ |
| --- | --- |
| [T6 アクシオン暗黒物質望遠鏡](catalog/structures/axion_haloscope.png) | 並列の共振管と銅色の導体。左右の波束が読み出し部で合流します。 |
| [T7 ニュートラリーノ二相検出槽](catalog/structures/neutralino_chamber.png) | 上下の電極と縦の読み出し線に沿って電荷が移動します。 |
| [T8 グラビティーノ交差衝突器](catalog/structures/gravitino_collider.png) | 直交する二つの軌道で粒子が逆走し、衝突点から逆向きに曲がる飛跡が出ます。 |
| [T9 インフラトン真空膨張槽](catalog/structures/inflaton_chamber.png) | 8方向からの収束と、16頂点・32辺の4次元超立方体。[内部の様子](optics/inflation.png) |
| [T10 プランク時空干渉天文台](catalog/structures/planck_observatory.png) | 上下の主鏡、斜めの集光部と側面の受光器。32頂点・80辺の5次元超立方体が回転します。 |

![真空膨張槽の磁極の間で光が曲がる様子](optics/inflation.png)

## 製造ライン

設備の寸法や材料は従来どおりです。四隅の柱を使う5機種では、ヒッグス場コアと超伝導コイルがそろうと外装が現れます。製造レシピに必要な信号は[設置図](catalog/crafting/stellar.png)で確認してください。

| 量子組立炉 | ディラックコア |
| --- | --- |
| ![組立炉の可動部と回転する投影](optics/assembly.png) | ![上下から円錐が接するディラックコア](optics/dirac.png) |
| シャッターと同期して投影が縮みます。 | 上下の円錐の先端で光が交差し、背後の柱が屈折します。 |
| **量子積層炉** | **同位体分離塔** |
| ![積層炉の送り板](optics/laminator.png) | ![分離塔の多段電極](optics/column.png) |
| **中性子圧縮機** | **恒星鍛造炉** |
| ![四方向の対向ピストン](optics/compressor.png) | ![集光翼と粒子の軌跡](optics/forge.png) |
| **大型粒子加速器** | **超大型加速器** |
| ![大型加速器の入射部](optics/accelerator.png) | ![超大型加速器での衝突](optics/collider.png) |

[三光路干渉計](../README.md#三光路干渉計とディラックコア)は、南北32ブロック以上かつ各腕12ブロック以上で中央の測定管が現れます。下の例は南北68、各腕24です。

![長基線三光路干渉計](beamline.png)

## 描画設定

通常は設定不要です。Minecraft ランチャーの起動構成で、必要に応じてクライアントの JVM 引数に次のいずれかを追記してください。変更は再起動後に反映されます。

| JVM 引数 | 動作 |
| --- | --- |
| `-Dextendedpowah.refraction=auto` | 初期値。Iris、Oculus、Distant Horizons、VulkanModのどれかを検出したら画面の屈折を停止します。Sodium単独では有効です。 |
| `-Dextendedpowah.refraction=off` | 屈折と画面全体のコピーを停止します。立体モデル、投影、ビームなどの発光は残ります。 |
| `-Dextendedpowah.refraction=on` | 自動停止の対象でも屈折を試みます。外部描画MODと組み合わせる場合は競合する可能性があります。 |

- 屈折は稼働時だけ、画面上の大きさと発光強度から選んだ1か所に適用します。深度を元の位置と屈折先の両方で調べ、手前にある地形への影響を抑えます。
- 画面の屈折には1.21.1でPostChain、26.1.2でRenderPipelineを使用します。両方とも[共通のGLSL](../src/main/shaders/refraction.glsl)で色分散や収束光を計算します。
- 設備が初めて完成したときは全体が読み込まれる位置で確認してください。離れて遠端のチャンクが見えなくなっても確認済みの外装を維持します。読み込み範囲内の破損を検出すると外装が消えます。サーバーの製造判定には全体の読み込みが必要です。

## 描画量と動作確認

施設別に外装を組み立てて再利用します。下表は**1基あたりの外装の頂点数**です。0.16.0の外装、0.17.0の近景・遠景を同じ構造で数えました。透明な発光部、設置ブロック、シェーダーの処理は別です。

| 施設 | 0.16.0 | 0.17.0 近景 | 0.17.0 遠景 |
| --- | ---: | ---: | ---: |
| T6 | 34,608 | 38,016 | 15,104 |
| T7 | 45,936 | 51,520 | 11,840 |
| T8 | 46,368 | 59,872 | 23,968 |
| T9 | 52,512 | 65,888 | 20,128 |
| T10 | 69,216 | 68,192 | 21,920 |

近景ではT6〜T9の頂点数が増えています。描画距離、解像度、同時に映る設備の数で負荷は変わります。実際のFPSは測定していません。

| Minecraft | 屈折ありで確認 | 自動停止を確認 |
| --- | --- | --- |
| 1.21.1 | [Sodium 0.8.15](https://modrinth.com/version/npJ9iftz) | [Iris 1.8.14-beta.1](https://modrinth.com/version/KduFYu4t)、Sodium 0.8.13、FerriteCore 7.0.3 |
| 26.1.2 | [Sodium 0.9.4](https://modrinth.com/version/STlXiM1W) | [Iris 1.11.4](https://modrinth.com/version/qE5Y7GrZ)、Sodium 0.9.2、FerriteCore 9.0.0 |

各構成で14パターンのブロック配置を検査し、テスト用に運転演出を再生しました。製造判定はサーバーのGameTestで別途検証しています。Irisはシェーダーパックを読み込まずにテストしました。外部シェーダーパック、Oculus、Distant Horizons、VulkanModとの実動作は未確認です。表の描画・軽量化MODは配布ZIPに含めていません。

## 形状の参考

[CERNの粒子検出器](https://home.cern/science/experiments/how-detector-works/)の層構造や飛跡、[LIGOの光共振器](https://www.ligo.caltech.edu/page/ligos-ifo?highlight=interferometer)と[ディラック円錐](https://archive.int.washington.edu/talks/WorkShops/int_12_3/People/Lahde_T/Lahde.pdf#page=9)から形を着想しました。[4次元立方体の投影例](https://github.com/ecuber/tesseract)と[Orbital Laserの描画解説](https://github.com/Stink-O/orbital-laser/blob/main/docs/HOW-IT-WORKS.md)も参考にしています。装置の挙動や光学効果はゲーム用の創作です。

今回の追加外装はJavaで断面を回転・接続し、面の向きから頂点の色を計算しています。AI生成画像や他作品の画像素材は使っていません。スクリーンショットと動画はゲーム画面からの収録です。
