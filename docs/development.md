# Extended Powah! 0.37.4 開発状況

全17ティアの部品18種を描き直しました。アクシオンからプランクまでの90種では、導体やレンズに短い反射が走ります。冷却液10種は標準のバケツに液面だけを重ねます。Powah! のモデルや表面を参照する製品は277種です。ID・配合・性能は0.37.3と同じです。

0.37.0で[306部品](catalog/crafting/components.png)と552製品を接続。施設建設・前段コイル・セルを含む到達性試験に、極板を早く要求すると進行が止まる回帰例を追加しました。

0.36.0では人工宇宙で恒星冠付きの種を覚醒できます。星織機2台をプランク級の量子複合管か万能管でつなぎ、通常の10^896 FEから5段階の真空増幅を3周。12 Uのうち1不可説不可説転FEにあたる10 Uを支払い、2 Uを残します。

Use a lodestone above the first Star Loom and a beacon above the second. Three cycles yield 12 U. Pay 10 U once to awaken a crowned seed for 10^2048 FE and 10^2044 Q.

[配置と操作 / Setup and controls](stellar-industry.md) ・ [覚醒後の実機画面 / In-game view](catalog/crafting/awakening.png)

0.35では加工機85台を実投入数に応じた累進制に変更。14帯の開始個数、倍率、累積費用を起動時に計算し、予算から帯内の個数を整数除算で求めます。抽出・増幅の全11段階はFEのみ1万倍です。[料金表と例](stellar-industry.md)

Version 0.35 uses marginal FE rates across 85 processors. The first 64 inputs per machine per tick keep their base rate. Extraction and amplification keep their original Q costs and yields.

[工場の設定・研究・合流と恒星冠の費用 / Recipes and controls](stellar-industry.md) ・ [旧版0.34.0の実機画面と128台の負荷試験](stellar-tests.md)

0.34では外部配管の確保在庫、全設備の蓄電推移と規則復帰、資源庫の一括決済を追加。残光海の地形処理は新規チャンクに限り、既存チャンクには適用しません。

Version 0.34 adds reserve-aware ports, aggregate stored FE history, rule restoration and multi-material settlement. Only new Afterglow chunks receive terrain features.

[導入手順](../README.md#導入) ・ [全971種の図鑑](catalog/README.md) ・ [ビルド手順](../README.md#開発とビルド)

## 今回の到達点

| 領域 | 実装した内容 | 確認方法 |
| --- | --- | --- |
| 人工恒星とHUD | 人工宇宙でパルサーコアを点火。新しい進捗6件とヘルメットの2モジュール | 点火の失敗と再点火、6件の読み込み、全17段階の切り替えと設定継承を検査 |
| 負荷対策 | 場蓄積セルの満杯時は自動回収の経路探索を省略し、再試行待ちの装置は信号検査を省略 | 満杯時の手動診断と、1単位の空きができた後の回収再開を確認 |
| ツールの立体化 | 正面の16×16を保ちながら、握り、刃、表示部の厚みを変更 | 共通モデルと全68点のテクスチャの一致、側面、左右の持ち方を検査 |
| ツール4種 | 16×16の輪郭を全17段階で統一。ティア色の光が刃先や投影部へ移動 | 68点の外形、金属部分の固定、各16フレームの透過と発光を検査 |
| 粒子工学実験ノート | Patchouli導入時に1人1冊を配布し、専用タブの先頭に掲載 | 両版でログイン、再配布の抑止、満杯と既所持時の処理、専用タブの表示と検索を検査 |
| [他MODの配管](transport.png) | 標準APIでアイテム管・流体管・万能管と量子資源庫に接続。選択中の資材だけ搬出 | 両版でPipezの3系統、Powah!のニトロケーブル、AE2のストレージバス用アダプターと受電を検査。1.21.1ではMekanismの輸送管とメカニカルパイプでも確認 |
| [真空からの資材調達](extraction.md) | 初期10億個の抽出、鉱石の増幅、10段階の強化、系統と見本の指定 | 両版で抽選の一巡、実在する素材、消費量、満杯停止、二重購入防止、人工宇宙での16種同時出力を検査。Sodium併用で両画面を確認 |
| 配管の耐水・耐溶岩 | 全6系統、各10段階の配管を液体が置き換えないように修正 | 両版で横と上から水と溶岩を流し、接続状態とブロックエンティティの保持を検査。1.21.1の[Sodium併用時の実機配線](cable-flow.png)では9本の重力子ケーブルで10^36 FEを全量送電 |
| [外部FE配線](../README.md#外部modとのfe配線) | エネルギーケーブル・量子パイプ・量子複合管・万能管からのFE送受信 | 両版でAE2への実給電、残量の保存、混合分岐と1本の管での搬出を検査。1.21.1ではMekanismのキューブとユニバーサルケーブルを使った[実機配線](fe-network.png)でも確認 |
| [時空制御盤](spacetime.md) | 6種の場、検出器、3工程、最大129×129の設備 | 両版で出力詰まり、目標不一致、工程切替、種子からの給電量、再読込を検査。Sodium併用でコンパレーターの帰還信号と画面を確認 |
| [人工宇宙](spacetime.md) | 宇宙アンカー、光柱の群島、16倍掘削 | アンカーの往復、緊急帰還、資源庫への実入庫量を検査 |
| [採掘と保管](spacetime.md) | 3×3と鉱脈採掘、資源庫の搬出画面 | 両版で岩盤とチェストの保護、異種鉱石、Shiftと昇級、40桁の表示、離れた位置からの操作拒否を確認 |
| [装備強化](catalog/README.md#装備強化) | 全187点の外装、2系統各5段階の強化、ドリルの全ブロック採掘適正 | 両版で全登録ブロックの適正と速度、素材の分割消費、強化上限、装備交換、保存・復元と昇級を検査。Sodium併用で強化画面から光子ドリルの速度が16.8から19.2に上がることを確認 |
| [双極縮退炉](degeneracy.md) | パルサーコアの東西に圧縮器を設置。副産物5種に応じた信号の同期、両端の点火、中央からの搬出 | 両版で全5段階の燃料、信号、点火不足時の残高、出力の保存と再点火を検査。Sodium併用で実際の点火と描画を確認 |
| [施設の外装と光学演出](optics.md) | 個別の機器形状、遠景の簡略化、4・5次元投影、荷電粒子の軌跡、深度判定付きの屈折 | 頂点数、辺の接続、回転、発光の上限、外装の破損を検査。両版でSodium単独とIris・FerriteCore併用の描画を確認 |
| [現場装備と飛行](catalog/README.md#現場装備と飛行) | 11系統に通常7段階と上位10段階を用意。Curiosの3枠と場制御防具、施工・診断の専用操作 | 作業台77配合、組立炉の右クリック110配合とニトロ経由11配合、採掘と攻撃、部位補正、飛行条件、拾得制限、着脱時の効果、施工時の残数と既設ブロックを両版で検査 |
| [微量副産物と粒子再結合器](catalog/README.md#微量副産物と粒子再結合器) | 第3工程で副産物を1個回収。単種再生5配合と強化6配合、信号固定と自動選択 | 両版で全11配合、混載時の停止、信号2の選択、満杯時の収支、倍増対象外の製品を検査。クライアントの起動ボタンでスペクトル3種を各2個回収 |
| [巨大施設5基](frontier.md) | 5種の骨格と機構、ランプ4個の入力を2値に変換する16工程。5か所のFE・Qと最大15 × 10^34個の倉庫納入 | 両版のGameTestで実ブロックを設置。鉄1個の欠損位置、信号違い、セル1台の残高不足、出力満杯、途中保存、工程切り替え、完成時の一括決済と種子の補充上限を検査 |
| 攻略と描画 | 量子転移鍵から人工恒星の点火まで19進捗。施設ごとの外装と運転パルス、鍵での骨格投影 | 進捗の親子関係と入手品を照合。サーバーで人工宇宙への移動と点火成功時の進捗達成を確認 |
| 機械の操作 | 専用の投入・製品枠と四方の位相投射台。中央に投射中の素材を表示 | 1.21.1で投射台4基からディラックコアを製造。26.1.2で分離器のボタンを操作し、電子束6個を確認 |
| 上位5段階 | アクシオンからプランクまで33系統を追加。組立炉はLv.18まで | 必要コイルと触媒、既存の位相目標、プランク機器の組立と回収、資源庫の一括取引を検査 |
| 通常加工機 | 5機種にスターターからニトロまで7段階を追加。上位を含めて85台 | 作業台での更新、蓄電、仕掛品の継承を確認 |
| 工業ライン | 6種類の工業素材、加工、ME倉庫、1.21.1での公開QIO連携 | 製造による実在庫の減算、満杯時の保留を検査 |
| 大量納入 | 206配合で6種の実物を最大合計32 × 10^30個消費。FEとクォークは任意精度整数 | 支払い、搬入、保存、再読み込みと回収を検査 |
| 位相同期 | 組立炉の169配合は段階ごとに1・3・5段。真空共振器はさらに4台のセルの残量で目標が変動 | 1段の全65,536入力、段間の連結、充填に伴う目標の変化、誤設定時の停止と復帰を検査 |
| 真空共振器 | オーブ、超大型加速器、重力子以上のコイル8基の量子組立炉で製造 | 6素材のレシピ、破損した外周、全5台の支払い、出力満杯時の停止、再充填後の自動組立を検査 |
| 装着効果 | 発電・集光・送電・加工を強化 | 取り外しと保存、発電量、次元間の残高、模擬倉庫で16回の転送を合算した実消費と出力を検査 |
| 資源供給 | 26種の見本、7段階の台座、品目ごとに10^40個を保管する資源庫、物質バス | 206配合の全素材を対象に供給経路を検査。1兆個から10^34個までの採取、満杯時の停止、移設後の数量を確認 |
| 恒星製造 | 3種のスペクトル、分離、逆極性の圧縮2系統、恒星鍛造、パルサー発電 | 工学・論理プロセッサをディラックコアで各1垓個合成し、物質バスを通して倉庫から各工程へ搬入。誤通電、材料不足、回収先満杯、移設後の残数と電力、10^128 FEの発電を確認 |
| 三光路干渉計 | 西・上・東の空間配置と信号で3製品を切り替え、南北128・各腕64まで拡張。光路に追従する支持構造と発光パルスを描画 | 3通りの位相、障害物、片端の残高不足、満杯時の両端の収支、異なる長さのパルスの同時到着を検査。1.21.1で南北68・各腕24の長基線を[実機撮影](beamline.png) |
| 冷媒再生と積層 | 1回の分離から冷媒回収、2枚の基板、左右の層、コア製造までを接続 | 3製品の同時排出、冷却液の段階と消費量、四隅の柱、合成後の残り1組を検査 |
| ディラックコア | 対消滅発電と16種の物質合成 | 1本の量子複合管から干渉計両端への大容量分配と再点火を検査。模擬倉庫に37個だけ納めた後、保存・移設・見本の交換を挟んで元の品種が計1垓個になることを確認 |
| 必須ライブラリ | Architectury API、GeckoLib、Curios API | クライアントでShift判定を有効にしたときの5段表示と描画処理、サーバーで防護効果の着脱を確認 |
| 任意のガイド | Patchouliは日英各13章。1.21.1は728件、26.1.2は705件の共通レシピを供給 | ガイドなしとPatchouli＋JEIで両版の登録データを検査。REI・EMIは今回の配布構成を照合 |
| 配布物 | アドオン単体、導入用ZIP、オフラインの単一HTML | ZIP内の各JARのハッシュ、HTML内の817枚の画像と元画像を照合 |

## 難易度の基準

[バリン3gさんのS4構成](https://valine3g.hatenablog.jp/entry/2026/11/03/233338)を参考に、非常に高速な倉庫とクラフトを使える環境を想定しました。MEGA Cells と InsaneAE の検出や専用素材の要求はありません。[Astral Mekanism](https://www.curseforge.com/minecraft/mc-mods/astral-mekanism)を含む他MODとの速度比較や、S4全体での同時動作は未検証です。

0.14.0から[各施設の第3工程](frontier.md)の製品を上位結晶に使います。既存の結晶や完成品を持つワールドでは新工程の一部を省略できます。進捗は入手、転移、点火の記録です。設備は進捗達成前でも使用できます。全行程をサバイバルで通した所要時間と、全施設を同時に稼働させた際のサーバー負荷は未測定です。

- 時空制御盤の目標は6種類の場の残量と選択した工程に応じて変化します。従来の巨大施設5基の信号は固定式で、各工程に再利用可能な設定があります。組立炉の位相同期とは別に、操業条件を切り替える回路を設計できます。制御器はチャンクを強制読み込みしません。
- 毎秒1垓個のクラフト能力を想定しても、四方向の信号が一致するまで組立炉は代金を引き落としません。専用の投入枠、投射台、倉庫経由の自動運転に同じ条件が適用されます。
- 通常の同期設定は配合ごとに決まります。真空共振器の組立では、製造のたびにセルの残量を一定に戻す仕組みを組むと、投射台の設定を再利用できます。
- 三光路の自動化では、光子格子を冷媒・基板・最終積層の3系統に配分し、2枚の基板を左右に分ける必要があります。光路長を設計して信号で切り替える方法と、3通りの固定設定を並列に運転する方法の両方が使えます。
- ディラックコアの1垓個は1回の合成量です。倉庫に入り切らない残数は任意精度整数で保存します。1回あたり最大11回の搬入で処理を区切ります。大規模な実倉庫での連続運転速度は未測定です。
- 恒星製造設備の側面に接続した量子資源庫は、1品目の不足量を任意精度で直接受け渡します。ME・QIOからの引き出しは1品目・1回の運転ごとに最大11回に分け、納入済みの数量を装置に保存します。
- 一致を維持するための追加の待ち時間はありません。組立炉を最大まで強化すると全量搬入後に最短1 tickで完成します。必要量を運び込む時間は倉庫と搬入経路に依存します。
- 外部APIには1回あたりの転送上限があります。毎秒1垓個は設計の前提で、実測した処理速度ではありません。別MODが直接完成品を作る独自レシピや管理コマンドも制限しません。
- 量子資源庫でのプランク加工機の入力上限は毎tick 10^33個、真空共振器付きで16倍です。外部倉庫では、共振器付きの1対1加工で毎tick `16 × Long.MAX_VALUE` 個が理論上限です。試験では銅インゴット1個から銅箔2個を作る条件で、16回の合計が64ビットの上限を超えても収支が一致することを確認しています。

## 検証した構成

| Minecraft | Java | NeoForge | 単体テスト | GameTest |
| --- | --- | --- | ---: | ---: |
| 1.21.1 | 21 | 21.1.268 | 109件 | 3件 |
| 26.1.2 | 25 | 26.1.2.130 | 109件 | 2件 |

両版で必須セットとPatchouli追加時にGameTestを実行しました。26.1.2はAE2の工学プロセッサで原子合金の段を設定できます。テスト用コードは配布JARから除外しています。

0.26.0では両版のJARからツールの先頭フレームを読み出し、図鑑のアイコンと個別レシピの完成品68点に一致することを確認しました。既存のゲーム画面は過去のバージョンで撮影したものです。今回の手持ちモデルとHUDのゲーム内表示、JEI・REI・EMIのクライアント画面は未確認です。

### 他MODの配管を検証する

[Pipez 1.21.1用](https://modrinth.com/mod/pipez/version/BPGKb8pi)または[26.1.2用](https://modrinth.com/mod/pipez/version/1hVEeHBs)をテスト用の `run/<Minecraftのバージョン>/mods/` に置き、対象版で `runGameTestServer` を実行します。`-PrunRoot` を指定した場合は、そのパスを `run` の代わりに使います。Pipez 1.2.31では、2つの別々の配管網の間で鉄の原石、水、FEを移し、ログに `Pipez item, fluid and energy transfers passed` が出ることを確認しました。

自分から隣の設備を操作する管には、外部から呼び出せる搬送APIを公開しないものがあります。受け渡しはできても継ぎ目が表示されない場合、データパックのブロックタグ `extendedpowah:connects/item`、`extendedpowah:connects/fluid`、`extendedpowah:connects/power` に対応するブロックを追加できます。タグは接続形状にだけ影響します。

### 既知のログ出力

0.19.0で使用したEMI 1.1.24の開発環境では、他MODの未翻訳タグやPowah!・Mekanismの仮想レシピIDに関するエラーが記録されました。ワールドの起動、専用カテゴリ631件、通常加工機35台の検索登録は確認できました。ログの少ない検証環境にはJEI構成を使用できます。

26.1.2 の REI 26.1.819 では、初期設定のままだと検索用ツールチップを作る処理から GuideME が描画を呼び、描画スレッドの例外が出ました。[同梱設定](../src/26.1.2/distribution/config/roughlyenoughitems/config.json5)で非同期検索と別スレッドでのレシピ登録を無効化し、例外が出ないことを確認しています。開発環境のNeoForgeがREIの `@OnlyIn` を警告するため、続行後にワールドの読み込みと627件の登録を確認しました。

## 継続して評価する項目

| 優先順 | 確認したいこと | 判断に使う情報 |
| --- | --- | --- |
| 1 | 一連の進行で設計の難しさと待ち時間が釣り合うか | サバイバルで光子からプランクへ進み、同期の調整時間、実物搬入時間、組立時間を分けて記録 |
| 2 | 多数の組立炉が同じ倉庫を共有した際の負荷 | 複数人環境で倉庫の実在庫、停止と再開、1 tickの処理時間、長時間運転後のメモリを測定 |
| 3 | 他の表示環境でも文字と演出が見やすいか | GUI倍率、言語、シェーダーの有無を変えて表示と描画負荷を比較 |
| 4 | 大規模なMOD構成で加工速度がどう変わるか | AE2とQIOの在庫、受け入れ可能量、実際に完了した取引回数、1 tickの処理時間を分けて測定 |

## 0.27 装備

共振ドリルを主手に持ち、空中で Shift＋右クリック。制御4から左上で標準・広域・同一状態限定を切替。広域では面が5×5、鉱脈は制御4で32、5で64個まで。同一状態限定は向きなどが異なるブロックも残します。Shift採掘は常に単体です。

Hold a resonance drill and sneak-use in air. At Control 4 use the top-left button to switch between standard, wide (5×5 or 32/64 connected ores) and exact block state. Sneak to mine one block.

## 0.28 場の増強 / Field expansion

場の発生源と場蓄積セルへ、光子→重力子→プランクのコンデンサを順に持って Shift＋右クリック。各段階の容量・生産倍率は 10^12、10^48、10^192。人工恒星はパルサー側の倍率で4場を消費し、発電量とNEも増加。縮退炉でDEを供給し、出力が詰まると燃料を残して停止します。

Sneak-use photon, graviton and Planck capacitors in order on field sources and cells. Capacity and yield scale by 10^12, 10^48 and 10^192 respectively. Stellar ignition scales four field costs, power and NE with the pulsar. Feed DE from compression reactors and drain excess fields to avoid backpressure.

## 0.29 工場制御盤 / Factory control

主手に量子診断器、副手にレッドストーンコンパレーターを持ち、機械に Shift＋右クリック。左から運転方式、計測先、計測量、比較条件。係数×10の指数乗で閾値を指定。通常運転・停止・連続・条件成立時・条件と通常運転の両立を切替。隣のセンサーが未ロードなら条件は不成立。稼働は直近20 tickのライン成功または発電を検知。資源庫は選択中の品目を測ります。

Sneak-use a flux probe on a machine with a comparator in your off hand. Choose mode, sensor direction, quantity and comparison. Set threshold as factor × 10^power. Gate requires the original run condition as well. Missing inputs fail closed. Active tracks recent line cycles or generator output. Vault counts the selected item.

## 0.30 統合監視 / Factory monitoring

各設備の制御盤で設定を変更すると、その操作者の管理対象になります。制御盤を開き直して64ブロック以内のロード済み登録設備を巡回。全運転と全停止は登録済みのみ。緑と橙は画面を開いてから20 tickごとに記録したFE生産・消費のビット長。送電は除外。資源庫の自動搬出は指定品のみ、優先方角から時計回り、確保量を超えた分を移動します。

Changing a local setting enrolls that machine. Reopen to browse your loaded devices within 64 blocks. Batch control only affects enrolled devices. Green and amber bars show bit lengths of FE produced and spent per 20 ticks while viewing, excluding grid transfers. Vault auto-export uses a single item filter, clockwise face priority and a minimum reserve.

## 0.31 場分離炉 / Field refinery

直下に場蓄積セル。内部6枠に投入、出力6枠から搬出。各工程で増強倍率分のDEを消費。信号1/2は東西に鉄ブロック、3/4は黒曜石、5/6は遮光ガラス、7はヒッグスコア。偶数信号でAM、GW、VEを各16倍量生成。7は光子以上のセルで3種各8倍量を消費。冷却容器や格子、スペクトルは前段に戻せます。

Use internal slots above a field cell. Each step spends one scaled DE. Place matching east/west iron blocks (signals 1/2), obsidian (3/4), tinted glass (5/6) or Higgs cores (7). Even signals return 16 scaled AM, GW or VE. Signal 7 spends eight of each at Photon scale or above. Recycle cartridges, lattices and spectra.

## 0.32 残光海 / Afterglow

人工宇宙に西からパルサー・星織機・宇宙の種の順に設置。恒星点火後、三場合流核と人工恒星核を織り、地平線の鍵を製造。鍵は地上で使用。残光海の空の下で別の星織機にカシミール板4と真空レンズを入れると残光片8。鍵または /quantumreturn で帰還。点火4回・鍵製造3回の後、同じ材料に残光片32を足して恒星冠を織り、宇宙の種に使用。

In the artificial universe place a pulsar, star loom and universe seed from west to east. Ignite the star and weave a confluence core with a stellar nucleus. Use the resulting key in the Overworld. A second loom under open Afterglow sky turns four Casimir plates and one vacuum lens into eight shards. Return with a key or /quantumreturn. After four ignitions and three keys add 32 shards to the key inputs and apply the crown to the seed.

## 0.33 研究 / Research

主手に本、副手に量子合金を持って空中でShift＋右クリック。所持品を確認し、空き枠に報酬を受け取ると研究が進みます。既存の品も有効。研究結果は同じ持ち方で場分離炉または星織機にShift＋右クリックして適用。対応する系統の消費電力とQが半減します。取得済みの研究はプレイヤー別に保存。

Sneak-use a book in air with quantum alloy in the off hand. Show the item and claim a reward with a free slot. Existing inventory counts. Sneak-use the same pair on a field refinery or star loom to apply learned efficiencies. Each unlocked branch halves FE and Q costs on its own routes. Progress is saved per player.
