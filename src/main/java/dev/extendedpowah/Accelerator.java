package dev.extendedpowah;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundBlockEventPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Block;

final class Accelerator {
    record Inspection(int missing, BlockPos first, Block expected) {}

    static Block block(AcceleratorLayout.Kind kind) {
        return switch (kind) {
            case COIL -> ExtendedPowah.COIL.get();
            case PIPE -> ExtendedPowah.PIPE.get();
            case CORE -> ExtendedPowah.QUARK_CORE.get();
            case TACHYON -> ExtendedPowah.TACHYON_CORE.get();
        };
    }

    static boolean matches(net.minecraft.world.level.block.state.BlockState state, AcceleratorLayout.Kind kind) {
        if (state.is(block(kind))) return true;
        var spec = ExtendedPowah.spec(state.getBlock());
        if (spec == null) return false;
        return switch (kind) {
            case COIL -> spec.family().equals("magnetic_coil");
            case PIPE -> spec.carries(Technology.Medium.POWER) && spec.carries(Technology.Medium.QUARKS);
            default -> false;
        };
    }

    static Inspection inspect(ServerLevel level, BlockPos center) {
        return inspect(level, center, false);
    }

    private static Inspection inspect(ServerLevel level, BlockPos center, boolean giant) {
        return inspect(level, center, giant ? AcceleratorLayout.GIANT : AcceleratorLayout.PARTS);
    }

    static Inspection inspect(ServerLevel level, BlockPos center, Iterable<AcceleratorLayout.Part> parts) {
        int missing = 0;
        BlockPos first = null;
        Block expected = null;
        for (var part : parts) {
            var pos = center.offset(part.x(), part.y(), part.z());
            if (level.isLoaded(pos) && matches(level.getBlockState(pos), part.kind())) continue;
            if (first == null) {
                first = pos;
                expected = block(part.kind());
            }
            missing++;
        }
        return new Inspection(missing, first, expected);
    }

    static void report(ServerLevel level, BlockPos center, ServerPlayer player, boolean giant) {
        var result = inspect(level, center, giant);
        report(level, player, result, giant ? "giant" : "assembled");
    }

    static void report(ServerLevel level, ServerPlayer player, Inspection result, String message) {
        var pos = result.first();
        if (result.missing() == 0) {
            player.sendSystemMessage(Component.translatable("message.extendedpowah." + message));
        } else if (!level.isLoaded(pos)) {
            player.sendSystemMessage(Component.translatable("message.extendedpowah.unloaded", pos.getX(), pos.getZ()));
        } else {
            player.sendSystemMessage(Component.translatable("message.extendedpowah.missing",
                    result.missing(), result.expected().getName(), pos.getX(), pos.getY(), pos.getZ()));
            level.sendParticles(ParticleTypes.END_ROD, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5,
                    36, 0.25, 0.25, 0.25, 0.01);
        }
    }

    static boolean formTachyon(ServerLevel level, MachineEntity machine) {
        var center = machine.getBlockPos();
        if (inspect(level, center).missing() != 0 || !machine.grid.spend(machine.processingCost(Flux.GAI))) return false;
        machine.signal(level, QuantumShow.COLLISION);
        return true;
    }

    static boolean formHiggs(ServerLevel level, MachineEntity machine) {
        var center = machine.getBlockPos();
        if (inspect(level, center, true).missing() != 0 || !machine.grid.spend(machine.processingCost(Flux.HIGGS))) return false;
        collision(level, machine);
        return true;
    }

    static boolean trapAntiprotons(ServerLevel level, MachineEntity machine) {
        if (machine.spec() == null || !machine.spec().family().equals("particle_accelerator")
                || machine.spec().tier() < Technology.GRAVITON
                || inspect(level, machine.getBlockPos(), true).missing() != 0
                || !machine.grid.spend(Flux.POLARIZATION)) return false;
        collision(level, machine);
        return true;
    }

    private static void collision(ServerLevel level, MachineEntity machine) {
        var center = machine.getBlockPos();
        var packet = new ClientboundBlockEventPacket(center, machine.getBlockState().getBlock(), QuantumShow.COLLISION.ordinal(), 1);
        for (var player : level.players()) {
            if (player.blockPosition().closerThan(center, 176)) player.connection.send(packet);
        }
    }
}
