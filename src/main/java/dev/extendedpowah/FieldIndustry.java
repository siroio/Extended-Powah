package dev.extendedpowah;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import java.math.BigInteger;
import java.util.List;
import static dev.extendedpowah.FieldBank.Channel.*;
import static dev.extendedpowah.Beamline.Part;
import static dev.extendedpowah.LineOperations.Result;

enum FieldIndustry {
    TRAP(96, List.of(new Part("positron_bunch",32),new Part("electron_bunch",32),new Part("cold_cartridge",4)),
            new Part("antipacket",8),new Part("hot_cartridge",4)),
    ANNIHILATE(110, ANTIMATTER, List.of(new Part("antipacket",8),new Part("iron_isotope",16)),new Part("am_lens"),new Part("photonic_lattice",4)),
    CHIRP(108,List.of(new Part("neutron_lamella",32),new Part("left_winding",4),new Part("right_winding",4)),
            new Part("binary_mass",8),new Part("iron_isotope",8)),
    MERGE(124,GRAVITY,List.of(new Part("binary_mass",8),new Part("quark_plasma",16)),new Part("gw_lens"),new Part("muon_spectrum",4)),
    CAVITY(104,List.of(new Part("vacuum_resonator",8),new Part("phonon_crystal",32),new Part("photonic_lattice",32)),
            new Part("vacuum_film",8),new Part("cold_cartridge",4)),
    QUENCH(120,VACUUM,List.of(new Part("vacuum_film",8),new Part("chiral_substrate",16)),new Part("ve_lens"),new Part("phonon_crystal",8)),
    FOCUS(160,List.of(new Part("am_lens"),new Part("gw_lens"),new Part("ve_lens"),new Part("gravitino_residue",4)),
            new Part("confluence_core"),new Part("vacuum_resonator",2));

    static final List<FieldIndustry> ROUTES = List.of(values());
    final Flux power;
    final FieldBank.Channel field;
    final List<Part> inputs, outputs;

    FieldIndustry(int exponent, List<Part> inputs, Part... outputs) {
        this(exponent,null,inputs,outputs);
    }

    FieldIndustry(int exponent, FieldBank.Channel field, List<Part> inputs, Part... outputs) {
        power = new Flux(BigInteger.TEN.pow(exponent),BigInteger.TEN.pow(exponent/2));
        this.field = field;
        this.inputs = inputs;
        this.outputs = List.of(outputs);
    }

    Flux price(MachineEntity device) {
        int topic = this == FOCUS ? 6 : 3 + ordinal()/2;
        return (device.research & (1 << topic)) == 0 ? power
                : new Flux(power.energy().shiftRight(1),power.particles().shiftRight(1));
    }

    static Result run(ServerLevel level, MachineEntity device, boolean execute) {
        var pos = device.getBlockPos();
        int signal = level.getBestNeighborSignal(pos);
        if (signal < 1 || signal > ROUTES.size()) return new Result("detuned");
        var route = ROUTES.get(signal-1);
        var cell = CosmicRig.cell(level,pos);
        if (cell == null) return new Result("need_field_cell");
        if (!level.isLoaded(pos.east()) || !level.isLoaded(pos.west())) return new Result("unloaded");
        var casing = switch (route) {
            case TRAP, ANNIHILATE -> Blocks.IRON_BLOCK;
            case CHIRP, MERGE -> Blocks.OBSIDIAN;
            case CAVITY, QUENCH -> Blocks.TINTED_GLASS;
            case FOCUS -> ExtendedPowah.HIGGS_CORE.get();
        };
        if (!level.getBlockState(pos.east()).is(casing) || !level.getBlockState(pos.west()).is(casing)) return new Result("frame");
        var bank = cell.fields;
        var unit = bank.scale(1);
        var zero = BigInteger.ZERO;
        var cost = new BigInteger[]{unit,zero,zero,zero,zero,zero};
        if (route == FOCUS) {
            if (bank.tier() == 0) return new Result("need_fields");
            for (var channel : List.of(ANTIMATTER,GRAVITY,VACUUM)) cost[channel.ordinal()] = bank.scale(8);
        }
        var gain = route.field == null ? zero : bank.scale(16);
        if (!bank.exchange(cost,route.field,gain,false)) return new Result(route.field != null && !bank.fits(route.field,gain) ? "full" : "need_fields");
        var feed = new ItemBatch(device.inventory.input);
        var products = new ItemBatch(device.inventory.auxiliary);
        if (!feed.take(route.inputs)) return new Result("ingredients");
        if (!products.give(route.outputs)) return new Result("full");
        var costPower = route.price(device);
        if (!device.grid.stored().covers(costPower)) return new Result("power");
        if (route == FOCUS && !BulkCharge.FOCUS.debit(HarvestMachine.vault(level,device),execute))
            return new Result("focus_stock");
        if (!execute) return new Result("ready");
        if (!bank.exchange(cost,route.field,gain,true)) return new Result("need_fields");
        device.grid.spend(costPower);
        feed.commit();
        products.commit();
        device.setChanged();
        cell.setChanged();
        return new Result("success");
    }
}
