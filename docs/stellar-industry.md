# Extended Powah! 0.35.0

## 0.35.0　量産の必要電力

加工機1台ごとに、1 tickで実際に使う原料数で料金を計算します。電気精錬炉は2,000、衝撃粉砕機は4,000、精密圧延機は8,000、遠心分離機は16,000、レーザー加工機は32,000 FEが1個の基礎単価です。

各帯に入った分だけ基礎単価に倍率を掛けて合計します。上限個数 → 倍率の順に読みます。

64 → 1倍　／　256 → 64倍　／　1,024 → 1,024倍　／　4,096 → 16,384倍

10^6 → 10^6倍　／　10^9 → 10^16倍　／　10^12 → 10^36倍　／　10^15 → 10^62倍

10^18 → 10^102倍　／　10^21 → 10^144倍　／　10^24 → 10^190倍　／　10^27 → 10^242倍

10^30 → 10^302倍　／　10^30を超えた分 → 10^390倍。プランクの10^33個と共振器付きの16×10^33個まで同じ最終倍率です。

衝撃粉砕機で65個なら、64×4,000＋1×256,000＝512,000 FE。21億FEなら756個を処理し2,592,000 FE残ります。ニトロの4,096個には204,521,728,000 FE、光子の100万個には3,983,820,521,728,000 FEが必要です。

上位機でも同じ機種・同じ投入数なら同額です。通常枠、資源庫、ME、公開QIOの全経路に適用し、共振器の最大16回の転送も合算します。電力が足りる分だけ加工し、滞留した製品の再搬出は無料です。以前のワールドでも次の加工から適用されます。

画面の最大FE/tは量子資源庫で上限まで加工するときの概算です。実投入数は直近のtickの値で、在庫、出力の空き、接続先の上限でも変わります。外部FEの1回の上限は2,147,483,647 FEです。量産時は専用ケーブルや量子複合管で送電してください。

真空ゆらぎ抽出機と量子鉱石増幅機は各Lv.のFEが従来の1万倍です。Lv.0は1回10^11 FE＋10^3 Q、Lv.10は10^128 FE＋10^120 Q。Qと出力量、強化素材は従来どおりです。


## 工場運転と追加12品のレシピ

工場制御盤｜主手に量子診断器、副手にコンパレーターを持ち、機械をShift＋右クリック。設定を変えると登録。開き直すと64ブロック以内の読込済み所有設備を巡回できます。

運転と停止｜全運転・全停止は一時指定です。規則復帰で各機の設定に戻ります。青は全登録機の貯蔵FE、緑と橙は選択機の発生と消費。画面を開いている間、20 tickごとに対数表示します。

資源庫｜選択した品目の確保数を設定。超過分だけを外部配管と自動搬出に公開します。手動回収と製造の直接決済は確保分も使います。

増強｜場の発生源と場蓄積セルに光子・重力子・プランクのコンデンサを順にShift＋右クリック。倍率は1、10^12、10^48、10^192。セル容量は各場4096×倍率。

場分離炉｜作業台で MLM / PCP / MLM。Mは超伝導コイル、Lは中性子縮退層、Pは位相検出器、Cは場蓄積セル。炉の直下にもセルを置き、内部枠に材料を入れます。

工程選択｜東西を同じブロックで挟み、赤石強度で選びます。1・2は鉄、3・4は黒曜石、5・6は遮光ガラス、7はヒッグスコア。各回DEを1単位消費。2・4・6は順にAM・GW・VEを16単位生成。場の1単位はセル倍率分です。

1 · 陽電子束 ×32 + 電子束 ×32 + 冷却カートリッジ ×4 → 反粒子束 ×8 + 熱飽和カートリッジ ×4 / 10^96 FE + 10^48 Q

2 · 反粒子束 ×8 + 鉄56試料 ×16 → 反物質レンズ + 光子格子 ×4 / 10^110 FE + 10^55 Q

3 · 中性子縮退層 ×32 + 左巻き層 ×4 + 右巻き層 ×4 → 連星質量体 ×8 + 鉄56試料 ×8 / 10^108 FE + 10^54 Q

4 · 連星質量体 ×8 + クォークプラズマ ×16 → 重力波レンズ + ミューニュートリノスペクトル ×4 / 10^124 FE + 10^62 Q

5 · 真空共振器 ×8 + フォノン結晶 ×32 + 光子格子 ×32 → 真空薄膜 ×8 + 冷却カートリッジ ×4 / 10^104 FE + 10^52 Q

6 · 真空薄膜 ×8 + キラル基板 ×16 → 真空レンズ + フォノン結晶 ×8 / 10^120 FE + 10^60 Q

7 · 反物質レンズ + 重力波レンズ + 真空レンズ + グラビティーノ崩壊残渣 ×4 → 三場合流核 + 真空共振器 ×2 / 10^160 FE + 10^80 Q

合流7｜光子以上のセルからAM・GW・VEを各8単位追加消費。北か南の量子資源庫に鉄インゴット10^12個とネザークォーツ10^16個を一緒に保管。物質バス経由も可。

星織機｜作業台で MLM / PCP / MLM。Mは超伝導コイル、Lはカシミール極板、Pは位相検出器、Cは三場合流核。人工宇宙で西に点火済みパルサー、東に宇宙の種を置きます。

地平線の鍵｜三場合流核＋人工恒星核、10^960 FE＋10^956 Q。製造ごとに種が1段階成長し、上限は3。地上から鍵で残光海へ。もう一度使うと帰還します。

残光海｜上空を開けた星織機にカシミール極板4＋真空レンズ、10^256 FE＋10^252 Qで残光片8個。原点から水平32ブロック以上の発光晶塔チャンクなら16個。現地の地層採掘量は通常の8倍。

恒星冠｜人工宇宙で点火4回、種3。三場合流核＋人工恒星核＋残光片32、10^1200 FE＋10^1196 Q。北か南の同じ資源庫からダイヤモンド10^16個と量子合金10^20個を消費。完成した冠で段階3の種を右クリックすると10^1400 FEまで成長。

研究｜主手に本、副手に量子合金で空中をShift＋右クリック。所持条件を満たし空き枠で報酬を受領。同じ持ち方で炉・星織機にShift＋右クリック。各レンズ・合流核の研究で該当工程、恒星冠の研究で星織機のFEとQが半減します。

## Factory operation and the 12 new recipes

## Production power in 0.35.0

Each processor bills the actual inputs in one tick. The base rates in FE per input are 2,000 for smelting, 4,000 for crushing, 8,000 for rolling, 16,000 for centrifuging and 32,000 for laser etching. Only the inputs in each band pay its multiplier. Each pair below gives the inclusive upper bound and multiplier.

64 → 1 / 256 → 64 / 1,024 → 1,024 / 4,096 → 16,384 / 10^6 → 10^6 / 10^9 → 10^16 / 10^12 → 10^36 / 10^15 → 10^62 / 10^18 → 10^102 / 10^21 → 10^144 / 10^24 → 10^190 / 10^27 → 10^242 / 10^30 → 10^302. All additional inputs pay 10^390, including the 16× Planck batch.

A crusher with 2,100,000,000 FE can process 756 inputs and retain 2,592,000 FE. Full Nitro and Photon batches require 204,521,728,000 and 3,983,820,521,728,000 FE respectively. The console shows recent throughput and approximate peak FE/t. Use dedicated power lines for high rates. The same prices apply across tiers, slots, vaults, ME and QIO. All resonator passes share one bill. Buffered outputs remain prepaid on upgrade.

Extraction and amplification cost 10,000 times as much FE at every level. Each starts at 10^11 FE plus 10^3 Q and reaches 10^128 FE plus 10^120 Q. Quarks, yields and upgrades are unchanged.


Factory control | Sneak-use a flux probe with an offhand comparator. Change a setting to enroll. Reopen to browse loaded machines you control within 64 blocks.

Run and stop | Use Restore to end a batch override. Blue tracks total stored FE. Green and orange track production and use on the selected machine. Samples use a log scale every 20 ticks while open.

Vault | Set the reserve for the selected material. Pipes and automatic export can access only the surplus. Manual withdrawals and direct production costs can use the reserve.

Expansion | Sneak-use photon, graviton and Planck capacitors in order on sources and cells. Multipliers are 1, 10^12, 10^48 and 10^192. Each channel holds 4096 times the cell multiplier.

Field refinery | Craft MLM / PCP / MLM with superconducting coils M, neutron lamellae L, phase probes P and a field cell C. Put a second cell below the machine and fill the internal input slots.

Select by signal | Match east and west blocks. Use iron blocks for 1–2, obsidian for 3–4, tinted glass for 5–6 and Higgs cores for 7. Each spends 1 scaled DE. Steps 2, 4 and 6 add 16 scaled AM, GW and VE respectively.

1 · Positron Bunch ×32 + Electron Bunch ×32 + Cold Cartridge ×4 → Antiparticle packet ×8 + Hot Cartridge ×4 / 10^96 FE + 10^48 Q

2 · Antiparticle packet ×8 + Iron-56 Sample ×16 → Antimatter lens + Photonic Lattice ×4 / 10^110 FE + 10^55 Q

3 · Neutron Degenerate Layer ×32 + Left-Handed Layer ×4 + Right-Handed Layer ×4 → Binary mass ×8 + Iron-56 Sample ×8 / 10^108 FE + 10^54 Q

4 · Binary mass ×8 + Quark Plasma ×16 → Gravitational lens + Muon Neutrino Spectrum ×4 / 10^124 FE + 10^62 Q

5 · Vacuum Resonator ×8 + Phonon Crystal ×32 + Photonic Lattice ×32 → Vacuum film ×8 + Cold Cartridge ×4 / 10^104 FE + 10^52 Q

6 · Vacuum film ×8 + Chiral Substrate ×16 → Vacuum lens + Phonon Crystal ×8 / 10^120 FE + 10^60 Q

7 · Antimatter lens + Gravitational lens + Vacuum lens + Gravitino Residue ×4 → Confluence core + Vacuum Resonator ×2 / 10^160 FE + 10^80 Q

Focus 7 | Also spend 8 scaled units each of AM, GW and VE from a photon or higher cell. Supply 10^12 iron ingots and 10^16 quartz in one north or south vault, directly or via a matter bus.

Star loom | Craft MLM / PCP / MLM with superconducting coils M, Casimir plates L, phase probes P and a confluence core C. In the artificial universe place an ignited pulsar west and a universe seed east.

Horizon key | Weave a confluence core and a stellar nucleus with 10^960 FE and 10^956 Q. Each key grows the seed by one stage up to 3. Use in the Overworld to visit the Afterglow. Use again to return.

Afterglow | Under open sky weave 4 Casimir plates and a vacuum lens for 8 shards using 10^256 FE and 10^252 Q. Get 16 in a spire chunk at least 32 blocks from origin horizontally. Local strata drills yield eight times as much.

Stellar crown | Four ignitions and seed stage 3. Add 32 shards to the key ingredients. Pay 10^1200 FE and 10^1196 Q plus 10^16 diamonds and 10^20 quantum alloy from one north or south vault. Use the crown on a stage 3 seed for 10^1400 FE.

Research | Sneak-use a book in air with quantum alloy offhand. Meet the goal and claim with a free slot. Repeat on a machine to apply research. Lenses and focus halve the relevant refinery power costs. Crown halves all loom FE and Q.
