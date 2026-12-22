# Extended Powah! 0.34.0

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
