# Extended Powah! 0.12.0 アイテム図鑑

[四方向の位相同期](crafting/phase.png) ・ [手引きの作り方](crafting/field-manual.png) ・ [計算例と自動化](../../README.md#四方向の位相同期)

タキオン以上で実物納入が必要な64配合は、支払い前に四方向の信号を合わせます。炉に更新元を使うと、設定品、現在の値、目標が表示されます。

クリエイティブでは紫色のタキオン粒子が目印の[「Powah! 拡張」タブ](creative.png)から全258種を検索できます。英語表示は「Ext. Powah!」です。 [「ウェハー」で検索](creative-search.png)すると、光子ウェハーとレーザー加工機5段階が並びます。

[工業素材6種のアニメーション](materials.gif) では、183〜188の16×16ドット絵を8倍で見比べられます。

[5段階の発光アニメーションを見る](spectrum.gif)　左から光子、グルーオン、タキオン、ヒッグス、重力子の順です。上から結晶、キャパシタ、バッテリー、エンダーゲート、超流動冷却液バケツ、エネルギーセルを並べています。

[上位機器の設置例](../equipment.png) では Powah! の機器モデル、接続方向に伸びる配管、各段階の発光部を確認できます。

[全258種のレシピ・採掘画像](index.html#recipes) をローカルで開くと、名前、素材、ID、段階で絞り込めます。GitHub では表の名前や番号から大きな画像を開けます。材料から完成品まで左から右へ読みます。Q はクォーク、`10^20` は 10 の 20 乗です。

[手持ちの2×2配置](crafting/fluids.png) ・ [組立炉の制御ブロック](recipes/assembly_matrix.png) ・ [組立炉の層別配置図](crafting/assembly.png) ・ [加工機60台の作り方](#加工機のクラフト)

[無限生成と貯蔵](#無限生成と貯蔵) ・ [冷却液の性能表](coolant.png) ・ [冷却液の色見本](../coolants.png) ・ [プラズマ熱源の性能表](heat.png) ・ [熱源の設置例](../heat-sources.png) ・ [エンダーセルとエンダーゲートの一覧](ender.png) ・ [組立炉の建て方](../../README.md#量子組立炉) ・ [アイコンの原寸画像](items) ・ [レシピと採掘の画像](recipes)

鉄インゴット3個でバケツを作ったら、[無限水生成機](recipes/infinite_water_generator.png)と[無限溶岩生成機](recipes/infinite_lava_generator.png)を手持ちの2×2欄で作れます。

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

前段階のアイテムを主手に持ち、副材料を副手に持って、完成した量子組立炉の中央を右クリックします。上位機器用のキャパシタは、同じ段階の結晶から作れます。表の番号は一覧画像の番号と対応しています。

[実物搬入の101レシピ](index.html#bulk) ・ [炉の強化と組立時間を計算](index.html#matrix) ・ [工業ライン](#工業ライン)

上位機器と量子流体タンクの製造には、画像下段の6種類を全量搬入します。真下の樽へ入れるか、MEインターフェースまたは公開QIOダッシュボードを炉の側面に置いてレッドストーン信号を送ります。炉内での補充はありません。完成品は上の樽、または主手を空にして右クリックで回収します。

| 段階 | 光子 | グルーオン | タキオン | ヒッグス | 重力子 |
| --- | ---: | ---: | ---: | ---: | ---: |
| 1台の素材合計 | 32兆 | 3,200兆 | 32京 | 3,200京 | 32垓 |
| コイル8本の最低段階 | T0 通常 | T1 光子 | T2 グルーオン | T3 タキオン | T4 ヒッグス |
| 納入後の組立時間 | 1分 | 2分 | 4分 | 8分 | 16分 |

コイル8本の最低段階が上がるごとに速度が4倍になります。炉本体は量子合金で強化すると毎回2倍、最大13回です。結晶、キャパシタ、結晶ブロック、コイル、配管、熱源、冷却液、光子型の工業機械5台は起動材料だけで即時加工できます。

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

作業台の中央には元の道具を置き、次の段階からは同じ機種の前段階を置きます。四隅は鉄インゴット、左右は各段階のキャパシタ、上はレッドストーンダスト、下は誘電体ケーシングです。強化すると蓄電量と排出待ちの製品が引き継がれます。

| 加工機 | スターター | ベーシック | ハーデンド | ブレイジング | ニオティック | スピリテッド | ニトロ |
| --- | --- | --- | --- | --- | --- | --- | --- |
| 電気精錬炉 | [189](recipes/electric_smelter_starter.png) | [190](recipes/electric_smelter_basic.png) | [191](recipes/electric_smelter_hardened.png) | [192](recipes/electric_smelter_blazing.png) | [193](recipes/electric_smelter_niotic.png) | [194](recipes/electric_smelter_spirited.png) | [195](recipes/electric_smelter_nitro.png) |
| 衝撃粉砕機 | [196](recipes/impact_crusher_starter.png) | [197](recipes/impact_crusher_basic.png) | [198](recipes/impact_crusher_hardened.png) | [199](recipes/impact_crusher_blazing.png) | [200](recipes/impact_crusher_niotic.png) | [201](recipes/impact_crusher_spirited.png) | [202](recipes/impact_crusher_nitro.png) |
| 精密圧延機 | [203](recipes/rolling_mill_starter.png) | [204](recipes/rolling_mill_basic.png) | [205](recipes/rolling_mill_hardened.png) | [206](recipes/rolling_mill_blazing.png) | [207](recipes/rolling_mill_niotic.png) | [208](recipes/rolling_mill_spirited.png) | [209](recipes/rolling_mill_nitro.png) |
| 遠心分離機 | [210](recipes/centrifuge_starter.png) | [211](recipes/centrifuge_basic.png) | [212](recipes/centrifuge_hardened.png) | [213](recipes/centrifuge_blazing.png) | [214](recipes/centrifuge_niotic.png) | [215](recipes/centrifuge_spirited.png) | [216](recipes/centrifuge_nitro.png) |
| レーザー加工機 | [217](recipes/laser_etcher_starter.png) | [218](recipes/laser_etcher_basic.png) | [219](recipes/laser_etcher_hardened.png) | [220](recipes/laser_etcher_blazing.png) | [221](recipes/laser_etcher_niotic.png) | [222](recipes/laser_etcher_spirited.png) | [223](recipes/laser_etcher_nitro.png) |
| 原料の上限（個/t） | 1 | 4 | 16 | 64 | 256 | 1,024 | 4,096 |

[Powah! 本体の106配合](powah/README.md) ・ [通常ランク35台の画像](index.html#workshop)

光子への更新時は元の道具と同じ機種のニトロ型のどちらも主手に使えます。

[T1 光子](crafting/factory-1.png) ・ [T2 グルーオン](crafting/factory-2.png) ・ [T3 タキオン](crafting/factory-3.png) ・ [T4 ヒッグス](crafting/factory-4.png) ・ [T5 重力子](crafting/factory-5.png)

[光子・結晶](recipes/crystal_photon.png)を使って[光子・キャパシタ](recipes/capacitor_photon.png)を作ります。両手に図の材料を持ち、完成した[量子組立炉](crafting/assembly.png)の中央を右クリックします。T2以降は各行の下段にある6種類の現物も搬入します。

![光子の加工機5台で使う主手と副手の材料、完成品と用途](crafting/factory-1.png)

## 工業ライン

[同じ光子段階で5機種を比較](factories.png) ・ [設置した状態](factory-floor.png) ・ [上下の樽を使った稼働中の様子](factory-running.png)

機械の正面は設置した人を向きます。精錬炉は炉口、粉砕機は上下の歯、圧延機はローラーと銅箔、遠心分離機は試料管、レーザー加工機は照射ヘッドが目印です。

![工業設備と中間素材](index-5.png)

加工機は下の樽に原料、上の樽に完成品を入れます。倉庫内加工は下の樽の先頭枠に見本を置き、側面にMEインターフェースまたは公開QIOダッシュボードを1台設置して信号を送ります。QIOとMek印の加工レシピ4件は1.21.1版で使用できます。

| 52件の加工レシピ | 光子 | グルーオン | タキオン | ヒッグス | 重力子 |
| --- | --- | --- | --- | --- | --- |
| [電気精錬炉の加工表](process-electric_smelter.png) | [158](recipes/electric_smelter_photon.png) | [159](recipes/electric_smelter_gluon.png) | [160](recipes/electric_smelter_tachyon.png) | [161](recipes/electric_smelter_higgs.png) | [162](recipes/electric_smelter_graviton.png) |
| [衝撃粉砕機の加工表](process-impact_crusher.png) | [163](recipes/impact_crusher_photon.png) | [164](recipes/impact_crusher_gluon.png) | [165](recipes/impact_crusher_tachyon.png) | [166](recipes/impact_crusher_higgs.png) | [167](recipes/impact_crusher_graviton.png) |
| [精密圧延機の加工表](process-rolling_mill.png) | [168](recipes/rolling_mill_photon.png) | [169](recipes/rolling_mill_gluon.png) | [170](recipes/rolling_mill_tachyon.png) | [171](recipes/rolling_mill_higgs.png) | [172](recipes/rolling_mill_graviton.png) |
| [遠心分離機の加工表](process-centrifuge.png) | [173](recipes/centrifuge_photon.png) | [174](recipes/centrifuge_gluon.png) | [175](recipes/centrifuge_tachyon.png) | [176](recipes/centrifuge_higgs.png) | [177](recipes/centrifuge_graviton.png) |
| [レーザー加工機の加工表](process-laser_etcher.png) | [178](recipes/laser_etcher_photon.png) | [179](recipes/laser_etcher_gluon.png) | [180](recipes/laser_etcher_tachyon.png) | [181](recipes/laser_etcher_higgs.png) | [182](recipes/laser_etcher_graviton.png) |

[183 鉄粉](recipes/iron_dust.png) ・ [184 金粉](recipes/gold_dust.png) ・ [185 銅粉](recipes/copper_dust.png) ・ [186 精密銅箔](recipes/copper_foil.png) ・ [187 超伝導材](recipes/superconductor.png) ・ [188 光子ウェハー](recipes/photonic_wafer.png)

画像は Minecraft 1.21.1 版のゲーム内アイテム描画を使った説明図です。基礎レシピは標準設定の消費量で、上位オーブと上位加速器の割引適用前です。採掘はツルハシを素材として消費しません。
