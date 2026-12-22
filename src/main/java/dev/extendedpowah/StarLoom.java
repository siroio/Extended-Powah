package dev.extendedpowah;

import net.minecraft.server.level.ServerLevel;
import java.util.List;
import static dev.extendedpowah.Beamline.Part;
import static dev.extendedpowah.LineOperations.Result;

final class StarLoom {
    static Flux price(MachineEntity loom, boolean sea, boolean crown) {
        var power = Beamline.flux(sea ? 256 : crown ? 1200 : 960);
        return (loom.research & 1024) == 0 ? power
                : new Flux(power.energy().shiftRight(1),power.particles().shiftRight(1));
    }

    static Result run(ServerLevel level, MachineEntity loom, boolean execute) {
        if (!level.getServer().isSameThread() || loom.isRemoved() || !level.isLoaded(loom.getBlockPos())
                || level.getBlockEntity(loom.getBlockPos()) != loom) return new Result("unloaded");
        var mode = VacuumAmplifier.mode(level,loom);
        if (mode != VacuumAmplifier.Mode.NORMAL) return VacuumAmplifier.run(level,loom,mode,execute);
        var center = loom.getBlockPos();
        var feed = new ItemBatch(loom.inventory.input);
        var output = new ItemBatch(loom.inventory.auxiliary);
        MachineEntity seed = null;
        boolean crown = false;
        Part product;
        Flux power;
        if (level.dimension().equals(QuantumTravel.HORIZON)) {
            if (!PhotonPulse.openSky(level,center)) return new Result("obstruction");
            if (!feed.take(List.of(new Part("casimir_plate",4), new Part("ve_lens")))) return new Result("ingredients");
            product = new Part("horizon_shard",Afterglow.rich(level,center) ? 16 : 8);
            power = price(loom,true,false);
        } else {
            if (!level.dimension().equals(QuantumTravel.COSMOS)) return new Result("star_dimension");
            if (!level.isLoaded(center.west()) || !level.isLoaded(center.east())) return new Result("unloaded");
            if (!(level.getBlockEntity(center.west()) instanceof MachineEntity star)
                    || star.station() != Beamline.Station.PULSAR || star.growth < 1) return new Result("star_fuel");
            if (!(level.getBlockEntity(center.east()) instanceof MachineEntity east)
                    || east.station() != Beamline.Station.UNIVERSE) return new Result("need_seed");
            seed = east;
            crown = loom.inventory.input.countItem(MachineEntity.item("extendedpowah:horizon_shard")) > 0;
            if (crown && (star.growth < 4 || seed.growth < 3)) return new Result("locked");
            if (!feed.take(new Part("confluence_core")) || !feed.take(new Part("stellar_nucleus"))) return new Result("ingredients");
            if (crown && !feed.take(new Part("horizon_shard",32))) return new Result("ingredients");
            product = new Part(crown ? "stellar_crown" : "horizon_key");
            power = price(loom,false,crown);
        }
        if (!output.give(List.of(product))) return new Result("full");
        if (!loom.grid.stored().covers(power)) return new Result("power");
        if (crown && !BulkCharge.CROWN.debit(HarvestMachine.vault(level,loom),execute))
            return new Result("crown_stock");
        if (!execute) return new Result("ready");
        loom.grid.spend(power);
        feed.commit();
        output.commit();
        if (seed != null && seed.growth < 3) {
            seed.growth++;
            seed.setChanged();
        }
        loom.setChanged();
        return new Result("success");
    }
}
