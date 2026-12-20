package dev.extendedpowah;

import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.material.Fluids;
import static net.minecraft.world.level.block.state.properties.BlockStateProperties.LIT;
import owmii.powah.api.PowahAPI;
import owmii.powah.block.Blcks;
import owmii.powah.item.Itms;

import java.math.BigInteger;

final class Generator {
    static void fuel(GridMachine machine, ItemStack item, ServerPlayer player) {
        int ticks = switch (machine.spec().family()) {
            case "furnator" -> item.is(Items.COAL_BLOCK) ? 16000 : item.is(Items.COAL) || item.is(Items.CHARCOAL) ? 1600 : 0;
            case "magmator" -> item.is(Items.LAVA_BUCKET) ? 20000 : 0;
            case "reactor" -> item.is(Itms.URANINITE.get()) ? 12000 : 0;
            default -> 0;
        };
        if (machine.fuel > Integer.MAX_VALUE - ticks) return;
        if (ticks == 0) {
            if (!machine.spec().family().equals("reactor")) return;
            int units = item.is(ExtendedPowah.CRYOGEL.get()) ? 8 : item.is(Blcks.DRY_ICE.get().asItem()) ? 1 : 0;
            if (!machine.grid.refill(units)) return;
        }
        boolean bucket = item.is(Items.LAVA_BUCKET);
        machine.fuel += ticks;
        item.consume(1, player);
        if (bucket && !player.hasInfiniteMaterials()) player.getInventory().placeItemBackInInventory(new ItemStack(Items.BUCKET));
        machine.setChanged();
    }

    static void produce(ServerLevel level, GridMachine machine) {
        var pos = machine.getBlockPos();
        int factor = switch (machine.spec().family()) {
            case "solar_panel" -> MachineEntity.day(level) && PhotonPulse.openSky(level, pos) && !level.isRainingAt(pos.above()) ? 1 : 0;
            case "thermo_generator" -> heat(level, machine);
            case "reactor" -> reactor(level, machine);
            case "furnator" -> machine.fuel > 0 ? 4 : 0;
            case "magmator" -> machine.fuel > 0 ? 8 : 0;
            default -> 0;
        };
        var state = machine.getBlockState();
        if (state.hasProperty(LIT) && state.getValue(LIT) != (factor > 0))
            level.setBlockAndUpdate(pos, state.setValue(LIT, factor > 0));
        if (factor == 0) return;
        if (machine.fuel > 0) machine.fuel--;
        var rate = machine.spec().stage().rate().multiply(machine.grid.multiplier()).multiply(BigInteger.valueOf(factor));
        machine.grid.credit(new Flux(rate, BigInteger.ZERO));
        machine.setChanged();
    }

    private static int heat(ServerLevel level, GridMachine machine) {
        var pos = machine.getBlockPos();
        var state = level.getBlockState(pos.below());
        var spec = ExtendedPowah.spec(state.getBlock());
        int heat = spec != null && spec.family().equals("crystal_block") ? 20 * spec.tier()
                : Math.max(PowahAPI.getHeatSource(state), PowahAPI.getHeatSource(state.getFluidState().getType()));
        if (heat <= 0) return 0;
        for (var side : Direction.Plane.HORIZONTAL) {
            var target = pos.relative(side);
            if (level.isLoaded(target) && level.getFluidState(target).isSourceOfType(Fluids.WATER)) return heat;
        }
        return 0;
    }

    private static int reactor(ServerLevel level, GridMachine machine) {
        if (machine.fuel <= 0) return 0;
        int tier = 5;
        for (var side : Direction.Plane.HORIZONTAL) {
            var target = machine.getBlockPos().relative(side);
            if (!level.isLoaded(target)) return 0;
            var state = level.getBlockState(target);
            if (!Accelerator.matches(state, AcceleratorLayout.Kind.COIL)) return 0;
            var spec = ExtendedPowah.spec(state.getBlock());
            tier = Math.min(tier, spec == null ? 0 : spec.tier());
        }
        if (machine.fuel % 200 == 0 && !machine.grid.cool()) return 0;
        return 1000 << tier;
    }
}
