package dev.extendedpowah;

import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

import java.math.BigInteger;
import java.util.ArrayList;
import java.util.List;

import static dev.extendedpowah.ExtendedPowah.*;

final class Resonator {
    static final BigInteger GAIN = BigInteger.TEN.pow(24);
    static final int PASSES = 16;
    static final String TAG = "vacuumResonator";

    static boolean installed(CompoundTag tag) {
        return QuantumKey.readLong(tag, TAG) == 1;
    }

    static boolean supports(Technology.Spec spec) {
        return spec != null && spec.tier() >= Technology.GRAVITON && switch (spec.kind()) {
            case "generator", "collector", "factory" -> true;
            default -> spec.family().equals("ender_gate");
        };
    }

    private static boolean accessible(GridMachine machine, ServerPlayer player) {
        if (machine.owner.isEmpty() || machine.owner.equals(player.getUUID().toString())) return true;
        player.sendSystemMessage(Component.translatable("message.extendedpowah.rejected"));
        return false;
    }

    static boolean install(GridMachine machine, ServerPlayer player, ItemStack held) {
        if (!supports(machine.spec()) || !held.is(RESONATOR.get()) || !accessible(machine, player)) return false;
        if (machine.resonant) {
            player.sendSystemMessage(Component.translatable("message.extendedpowah.already_resonant"));
            return false;
        }
        held.consume(1, player);
        machine.resonant = true;
        machine.setChanged();
        machine.signal((ServerLevel) machine.getLevel(), QuantumShow.UPGRADE);
        player.sendSystemMessage(Component.translatable("message.extendedpowah.resonant"));
        return true;
    }

    static void remove(GridMachine machine, ServerPlayer player) {
        if (!machine.resonant || !accessible(machine, player)) return;
        machine.resonant = false;
        machine.setChanged();
        player.getInventory().placeItemBackInInventory(RESONATOR.toStack());
        player.sendSystemMessage(Component.translatable("message.extendedpowah.detached"));
    }

    static boolean assemble(ServerLevel level, MachineEntity matrix, int grade, ServerPlayer player,
                            ItemStack antiproton, ItemStack positron) {
        if (!antiproton.is(ANTIPROTON.get()) || player == null && !positron.is(POSITRON.get())) return false;
        var center = matrix.getBlockPos();
        if (grade < 5 || matrix.crafter.tuning < 13) {
            if (player != null) player.sendSystemMessage(Component.translatable("message.extendedpowah.resonance_frame"));
            return false;
        }
        var cells = new ArrayList<MachineEntity>();
        for (var side : List.of(Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST)) {
            var pos = center.relative(side, 4);
            if (!level.isLoaded(pos) || !(level.getBlockEntity(pos) instanceof MachineEntity cell)
                    || cell.spec() == null || !cell.spec().family().equals("energy_cell")
                    || cell.spec().tier() < Technology.GRAVITON) {
                if (player != null) player.sendSystemMessage(Component.translatable("message.extendedpowah.resonance_cell",
                        pos.getX(), pos.getY(), pos.getZ()));
                return false;
            }
            cells.add(cell);
        }
        var dials = cells.stream().map(cell -> PhaseControl.dial(cell.grid.stored())).toList();
        var charge = new PhaseControl.Signal(dials.get(0), dials.get(1), dials.get(2), dials.get(3));
        if (player != null) player.sendSystemMessage(Component.translatable("message.extendedpowah.resonance_dials", charge.toString()));
        boolean locked = PhaseStation.resonance(level, center, charge, player);
        cells.add(matrix);
        boolean ready = true;
        for (var site : cells) {
            if (site.grid.stored().covers(Flux.POLARIZATION)) continue;
            var pos = site.getBlockPos();
            if (player == null) return false;
            player.sendSystemMessage(Component.translatable("message.extendedpowah.pulse_missing",
                    pos.getX(), pos.getY(), pos.getZ()));
            ready = false;
        }
        if (!positron.is(POSITRON.get())) {
            if (player != null) player.sendSystemMessage(Component.translatable("message.extendedpowah.need_positron"));
            return false;
        }
        if (!locked || !ready) return false;
        for (var site : cells) {
            site.grid.spend(Flux.POLARIZATION);
            site.setChanged();
        }
        if (player == null) {
            antiproton.shrink(1);
            positron.shrink(1);
        } else {
            antiproton.consume(1, player);
            positron.consume(1, player);
        }
        matrix.signal(level, QuantumShow.CONDENSE);
        return true;
    }
}
