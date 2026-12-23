# Extended Powah! 0.37.4

全17ティアの部品18種を描き直しました。アクシオンからプランクまでの90種では、導体やレンズに短い反射が走ります。冷却液10種は標準のバケツに液面だけを重ねます。Powah! のモデルや表面を参照する製品は277種です。ID・配合・性能は0.37.3と同じです。

## 0.37.0　磁束母材から光子の衝撃粉砕機まで

スターターからプランクまで各18種、合計306種の部品を追加しました。作業台112製品と量子組立炉440製品に部品が必要です。無限水・無限溶岩の配合は従来通りです。

1. 2×2の上段に銅インゴット2個、下段にレッドストーンと基本型キャパシタ (小型)を置くとスターター・磁束母材が8個できます。スターター加工機は作業台の四隅に鉄、上に母材、左右に同じキャパシタ、下に誘電体ケーシング、中央に元の道具を置きます。衝撃粉砕機なら砥石です。
2. 粉砕、精錬、圧延で薄帯を、遠心分離で絶縁織膜を、レーザーで微細導波路を作ります。前段階以上の機械を使えます。ニトロの加工機をそろえてから光子の部品に進みます。
3. 光子の微細導波路、絶縁織膜、結晶とガラスをオーブで通電し、光子・位相レンズを作ります。基礎費用は640,000 FEです。作業台の上段にこのレンズ、光子の積層基板、微細導波路を並べ、中段に光子キャパシタ、グロウストーンダスト、精密銅箔を置くと光子・制御演算核ができます。
4. 量子組立炉にニトロの衝撃粉砕機と光子・制御演算核を1個ずつ入れ、10^20 FEと10^16 Qで光子型に更新します。光子の装備にもニトロ装備が必要です。

巨大施設の第3工程で得る主産物を二重巻線に、副産物を機能部品に使います。アクシオンからインフラトンまでの誘導回転子にはフォノン結晶を使い、カシミール極板を使うのはプランク段階です。ニュートラリーノ施設に必要なアクシオン超伝導コイルを先に用意できます。

## 0.36.0　1不可説不可説転FEで宇宙の種を覚醒

人工宇宙で人工恒星を4回点火し、通常の星織機で段階3まで育てた宇宙の種に恒星冠を右クリックで装着します。星織機は2台使います。上から見て北を上にし、すべて隙間なく並べてください。

北の列　空き　｜　プランク級量子複合管または万能管　｜　受電用の星織機

中央列　人工恒星　｜　増幅用の星織機　｜　恒星冠付きの宇宙の種

南の列　空き　｜　赤石ブロック（最後に設置）　｜　空き

増幅機の真上にロードストーン、真下に場蓄積セル。受電機の真上にはビーコンを置きます。台座は不要です。所有者を登録する場合は各設備で揃えます。目印を外せば通常の星織りに戻り、途中の高密度FEは残ります。

素手で増幅機を右クリックし、投入枠に残光片15個を入れます。セルに反物質AM・重力波GW・真空VEを各15単位用意します。強化セルは1単位が各倍率分なので、初回は未強化がおすすめです。通常電力の準備には、増幅機と種の真南にプランク級量子複合管を1本ずつ並べ、種を東側から赤石で動かします。充電後、増幅機の南の管を赤石ブロックに置き換えます。3周で3×10^896 FEが必要です。増幅の費用は研究で半減しません。

南から信号15を与えると自動運転します。各周の最初に通常の10^896 FEを支払い、以降は直前の段階の電力を使い切ります。各段階で残光片1個と3種の場を各1単位消費。途中で止めても続きから再開できます。

段階ごとの電力は10^(7×2^n) FE。n は 7 → 30 → 53 → 76 → 99 → 122 の順です。E = 7×2^122 = 37218383881977644441306597687849648128 として、1 U = 10^(E−1) FE。最終段の回収率は40%なので1周で4 U、2周で8 U、3周で12 Uです。

12 Uに達したら信号15のまま全量を一括送電します。4 Uや8 Uで送る場合は信号14に切り替えます。プランク級の上記2種を最大512本まで探索し、読込済みで条件を満たす受電機を1台選びます。受電容量は20 U。すでに10 U以上ある受電機や覚醒済みの種は飛ばします。接続先がないときは送電側で保持します。

受電機を素手で右クリックして12 Uを確認し、直下に赤石ブロックを置きます。南の種に対してちょうど10 U（1不可説不可説転FE）を一度だけ決済し、2 Uは次の種に使えます。10 U未満では消費しません。48ブロック以内で進捗を受け取れます。覚醒した種は再設置しても赤石で通常の10^2048 FEと10^2044 Qまで補充できます。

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

研究｜主手に本、副手に量子合金で空中をShift＋右クリック。所持条件を満たし空き枠で報酬を受領。同じ持ち方で炉・星織機にShift＋右クリック。各レンズ・合流核の研究で該当工程、恒星冠の研究で通常の星織機のFEとQが半減します。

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

## Vacuum amplification and seed awakening

In the artificial universe, ignite a star four times. Grow a seed to stage 3 with ordinary weaving, then right-click the seed with a Stellar Crown. Face north. Put a Star Loom between the star on its west and the crowned seed on its east. Place a lodestone above the loom and a Field Cell below it. Place a Planck phase pipe or Planck universal pipe north of this loom. Immediately east of the pipe, put a second loom with a beacon on top, directly north of the seed. Match ownership across the rig.

Put one Planck phase pipe south of the seed and one south of the first loom. Power the seed from the east to charge the loom. Replace the pipe south of the loom with redstone once charged and stocked. Right-click the first loom empty-handed and load 15 Horizon Shards. Stock the cell with 15 units each of AM, GW and VE. Upgraded cells multiply the raw cost per unit. Apply signal 15 from the south. Each cycle starts with 10^896 ordinary FE, without a research discount. Each of five exchanges spends one shard and one unit of each field. Each replaces the previous charge at 10^(7×2^n) FE, advancing n from 7 to 30, 53, 76, 99 and 122. Removing the cap restores ordinary weaving without losing charge.

E = 7×2^122 = 37218383881977644441306597687849648128. At 40% recovery each cycle stores 4 U, where 1 U = 10^(E−1) FE. Signal 14 ships a partial batch. Signal 15 automatically sends all 12 U after three cycles. Up to 512 loaded Planck pipes are searched for one eligible receiver. Receivers hold 20 U and stop accepting at 10 U or above. A blocked route keeps the batch at its source.

Check the second loom with an empty hand. At 8 U nothing is spent. At 12 U place a redstone block below it to pay exactly 10 U (10^E FE) once and retain 2 U for another seed. Stay within 48 blocks to earn the advancement. The awakened seed refills up to 10^2048 ordinary FE and 10^2044 Q under power, even after reinstallation.

Version 0.37.4 redraws all 306 components. The top five tiers feature brief reflections on functional surfaces. All ten coolants use the Minecraft bucket with an animated liquid layer. A total of 277 products reference installed Powah! models or textures. IDs, recipes and stats are unchanged.

## Component production in 0.37.0

Each of the 17 ranks adds 18 parts. The 112 workshop and 440 matrix upgrades consume specific parts. Start with two copper ingots over redstone and a tiny basic capacitor for eight Starter Flux Blanks. Place one above a grindstone, with iron in the corners, tiny basic capacitors on both sides and a dielectric casing below. This builds the first crusher. The five processing steps accept the preceding machine rank or better.

Energize a Photon Etched Waveguide, Photon Dielectric Mesh, Photon Crystal and glass for a Photon Phase Lens (640,000 base FE). Place the lens, Photon Laminated Board and Photon Etched Waveguide above a Photon Capacitor, glowstone dust and copper foil. Combine the resulting Photon Servo Core with a Nitro Impact Crusher in the matrix for 10^20 FE and 10^16 Q. Nitro gear is also required for Photon gear.

Use each facility's third output in windings and its trace in functional parts. Axion through Inflaton induction rotors use phonon crystals. Casimir plates enter this chain at Planck, after the Neutralino facility can be built.
