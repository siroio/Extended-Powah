import json
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
RES = ROOT / "src/main/resources"
EP = "extendedpowah:"
DATA = json.loads((RES / "extendedpowah-progression.json").read_text())
RANKS = DATA["workshop"] + DATA["stages"]
PARTS = [
    ("flux_blank", "磁束母材", "Flux Blank"),
    ("alloy_grit", "磁性微粉", "Magnetic Grit"),
    ("ferrite_tile", "焼結フェライト", "Sintered Ferrite"),
    ("ribbon_foil", "導電薄帯", "Conductive Ribbon"),
    ("dielectric_mesh", "絶縁織膜", "Dielectric Mesh"),
    ("etched_filament", "微細導波路", "Etched Waveguide"),
    ("bifilar_winding", "二重巻線", "Bifilar Winding"),
    ("thermal_fin", "熱交換フィン", "Heat Exchanger Fin"),
    ("laminated_board", "積層基板", "Laminated Board"),
    ("phase_lens", "位相レンズ", "Phase Lens"),
    ("ceramic_shell", "複合装甲", "Composite Shell"),
    ("induction_rotor", "誘導回転子", "Induction Rotor"),
    ("charge_stack", "蓄電積層体", "Charge Stack"),
    ("relay_array", "干渉アンテナ", "Interference Array"),
    ("pressure_valve", "差圧弁", "Differential Valve"),
    ("routing_fork", "分岐整流器", "Routing Fork"),
    ("servo_core", "制御演算核", "Servo Core"),
    ("field_harness", "場結合ハーネス", "Field Harness"),
]
LINES = {
    6: "crystal",
    7: "plasma_source",
    8: "capacitor",
    9: "coolant_bucket",
    10: "crystal_block",
    11: "furnator reactor magnetic_coil electric_smelter phase_blade",
    12: "energy_cell battery energy_cable vitality_necklace energy_hopper",
    13: "ender_cell ender_gate player_transmitter gravity_ring phase_pipe",
    14: "fluid_pipe magmator thermo_generator centrifuge field_chestplate",
    15: "item_pipe universal_pipe energy_discharger rolling_mill reach_bracelet",
    16: "solar_panel photon_collector particle_accelerator energizing_orb energizing_rod quark_pipe impact_crusher laser_etcher flux_probe",
    17: "resonance_drill frame_projector field_helmet field_leggings field_boots",
}
MACHINES = ["impact_crusher", "electric_smelter", "rolling_mill", "centrifuge", "laser_etcher"]
TRACES = ["sideband_photon", "drift_electron", "secondary_muon", "relic_bubble", "metric_fluctuation"]
BASE = ["copper_ingot","iron_ingot","lapis_lazuli","blaze_powder","diamond","emerald","nether_star"]
AUX = ["redstone","quartz","amethyst_shard","blaze_powder","prismarine_crystals","ender_pearl","ghast_tear",
       "glowstone_dust","obsidian","ender_eye","netherite_scrap","prismarine_shard"]
FEES = dict(zip(MACHINES,[4000,2000,8000,16000,32000]))


def build():
    products, upgrades = [], {}
    for i, rank in enumerate(RANKS):
        tier = rank["id"]
        def key(n):
            return EP + PARTS[n][0] + "_" + tier
        def add(n, station, count, inputs, energy=0):
            name, ja, en = PARTS[n]
            products.append(dict(id=name+"_"+tier, ja=rank["ja"]+"・"+ja, en=rank["en"]+" "+en,
                                 station=station, count=count, energy=energy, rank=i,
                                 inputs=[key(v) if isinstance(v,int) else v for v in inputs]))
        def table(n, count, *items):
            add(n,"table",count,items)
        low = i < 7
        seed = rank.get("seed",rank.get("material"))
        metal = "minecraft:"+BASE[i] if low else rank["material"]
        aux = "minecraft:"+AUX[i] if i < 12 else EP+TRACES[i-12]
        cap = rank["capacitor"] if low else EP+"capacitor_"+tier
        gem = aux if low else EP+"crystal_"+tier
        block = "minecraft:iron_ingot" if low else EP+"crystal_block_"+tier
        table(0,8,metal,"minecraft:copper_ingot","minecraft:redstone",cap if low else aux if i < 12 else seed)
        for n,(machine,source,count) in enumerate(zip(MACHINES,[0,1,2,0,3],[3,1,3,2,2]),1):
            add(n,machine,count,[source],FEES[machine])
        table(6,2 if low else 1,3,4,3,aux if low else seed)
        table(7,1,2,3,4,block)
        table(8,2 if low else 1,4,5,3,gem)
        add(9,"orb",1,[5,4,gem,"minecraft:glass"],10000*(i+1)**2)
        table(10,2,2,4,2,cap)
        for n,paths in enumerate([(6,7,3),(8,4,6),(9,5,6),(7,10,4),(8,6,5),(9,8,5),(10,8,6)],11):
            extra = [] if i < 2 else [aux]
            if i >= 7:
                extra.append(EP+["superconductor","copper_foil","photonic_wafer"][n%3])
            if i >= 12:
                extra.append(EP+["neutron_lamella","quark_plasma","casimir_plate" if i == 16 else "phonon_crystal"][n%3])
            table(n,2 if low else 1,*paths,cap,*extra)
        for family in DATA["families"]:
            if family["kind"] == "bulk_fluid" or low and family["kind"] not in ("gear","factory"):
                continue
            role, = [n for n, names in LINES.items() if family["id"] in names.split()]
            if i == 0 and family["kind"] == "factory":
                role = 0
            upgrades[family["id"]+"_"+tier] = key(role)
    return dict(parts=products, upgrades=upgrades)


if __name__ == "__main__":
    (RES/"extendedpowah-components.json").write_text(json.dumps(build(),ensure_ascii=False,indent=2)+"\n")
