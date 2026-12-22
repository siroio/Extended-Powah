package dev.extendedpowah;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;

import java.util.List;

import static dev.extendedpowah.FieldBank.Channel.*;
import static dev.extendedpowah.LineOperations.Result;

final class ArtificialStar {
    static final List<FieldBank.Channel> FIELDS = List.of(DEGENERACY, ANTIMATTER, GRAVITY, VACUUM);
    private static final List<Beamline.Part> FUEL = List.of(new Beamline.Part("stellar_nucleus"),
            new Beamline.Part("neutron_lamella", 8), new Beamline.Part("quark_plasma", 8));
    private static final Flux OUTPUT = Beamline.flux(1200);
    private static final int YIELD = 8;

    static boolean selected(Container input) {
        return !input.isEmpty() && input.countItem(MachineEntity.item("extendedpowah:stellar_nucleus")) > 0;
    }

    private static Result frame(ServerLevel level, BlockPos center) {
        for (int y : CosmicProgram.SIDES) {
            var part = y < 0 ? LineUpgrade.REFLECTOR : LineUpgrade.ARRAY;
            for (int x : CosmicProgram.SIDES) for (int z : CosmicProgram.SIDES) {
                var pos = center.offset(24 * x, 12 * y, 24 * z);
                if (!level.isLoaded(pos)) return new Result("unloaded", pos, null, null);
                if (!level.getBlockState(pos).is(ExtendedPowah.UPGRADES.get(part).get()))
                    return new Result("need_" + part.id, pos, null, null);
            }
        }
        return null;
    }

    static Result ignite(ServerLevel level, MachineEntity device, ItemBatch fuel, boolean execute) {
        if (!level.dimension().equals(QuantumTravel.COSMOS)) return new Result("star_dimension");
        var center = device.getBlockPos();
        var cell = CosmicRig.cell(level, center);
        if (cell == null) return new Result("need_field_cell", center.below(), null, null);
        var bank = cell.fields;
        for (var channel : FIELDS) if (bank.stored(channel).compareTo(device.fields.scale(4)) < 0) return new Result("star_fields");
        if (!bank.fits(NEGATIVE, device.fields.scale(YIELD))) return new Result("star_full");
        if (!fuel.take(FUEL)) return new Result("star_fuel");
        var fault = frame(level, center);
        if (fault != null) return fault;
        if (!execute) return new Result("ready");
        fuel.commit();
        for (var channel : FIELDS) bank.debit(channel, device.fields.scale(4));
        bank.receive(NEGATIVE, device.fields.scale(YIELD));
        cell.setChanged();
        device.grid.credit(OUTPUT.times(device.fields.scale(1)).times(java.math.BigInteger.TEN.pow(32*device.growth)));
        device.growth = Math.min(4,device.growth+1);
        device.setChanged();
        if (level.getGameTime() >= device.nextLineFlash) {
            device.nextLineFlash = level.getGameTime() + Degeneracy.PERIOD;
            LineOperations.flash(level, device);
        }
        var quest = level.getServer().getAdvancements().get(ModIds.key("frontier/artificial_star"));
        if (quest != null) for (var player : level.players())
            if (player.blockPosition().closerThan(center, 48)) player.getAdvancements().award(quest, "ignite");
        return new Result("success");
    }
}
