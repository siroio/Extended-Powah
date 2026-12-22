package dev.extendedpowah;

import net.minecraft.server.level.ServerLevel;
import java.util.List;
import static dev.extendedpowah.Beamline.Part;
import static dev.extendedpowah.LineOperations.Result;

final class StarLoom {
    static Result run(ServerLevel level, MachineEntity loom, boolean execute) {
        var center = loom.getBlockPos();
        var feed = new ItemBatch(loom.inventory.input);
        var output = new ItemBatch(loom.inventory.auxiliary);
        MachineEntity seed = null;
        Part product;
        Flux power;
        if (level.dimension().equals(QuantumTravel.HORIZON)) {
            if (!PhotonPulse.openSky(level,center)) return new Result("obstruction");
            if (!feed.take(List.of(new Part("casimir_plate",4), new Part("ve_lens")))) return new Result("ingredients");
            product = new Part("horizon_shard",8);
            power = Beamline.flux(256);
        } else {
            if (!level.dimension().equals(QuantumTravel.COSMOS)) return new Result("star_dimension");
            if (!level.isLoaded(center.west()) || !level.isLoaded(center.east())) return new Result("unloaded");
            if (!(level.getBlockEntity(center.west()) instanceof MachineEntity star)
                    || star.station() != Beamline.Station.PULSAR || star.growth < 1) return new Result("star_fuel");
            if (!(level.getBlockEntity(center.east()) instanceof MachineEntity east)
                    || east.station() != Beamline.Station.UNIVERSE) return new Result("need_seed");
            seed = east;
            boolean crown = loom.inventory.input.countItem(MachineEntity.item("extendedpowah:horizon_shard")) > 0;
            if (crown && (star.growth < 4 || seed.growth < 3)) return new Result("locked");
            if (!feed.take(new Part("confluence_core")) || !feed.take(new Part("stellar_nucleus"))) return new Result("ingredients");
            if (crown && !feed.take(new Part("horizon_shard",32))) return new Result("ingredients");
            product = new Part(crown ? "stellar_crown" : "horizon_key");
            power = Beamline.flux(crown ? 1200 : 960);
        }
        if ((loom.research & 1024) != 0) power = new Flux(power.energy().shiftRight(1),power.particles().shiftRight(1));
        if (!output.give(List.of(product))) return new Result("full");
        if (!loom.grid.stored().covers(power)) return new Result("power");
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
