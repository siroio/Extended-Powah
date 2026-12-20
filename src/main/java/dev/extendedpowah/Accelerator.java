package dev.extendedpowah;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.Block;

final class Accelerator {
    record Inspection(int missing, BlockPos first, Block expected) {}

    static Block block(AcceleratorLayout.Kind kind) {
        return switch (kind) {
            case COIL -> ExtendedPowah.COIL.get();
            case PIPE -> ExtendedPowah.PIPE.get();
            case CORE -> ExtendedPowah.QUARK_CORE.get();
        };
    }

    static Inspection inspect(ServerLevel level, BlockPos center) {
        int missing = 0;
        BlockPos first = null;
        Block expected = null;
        for (var part : AcceleratorLayout.PARTS) {
            var pos = center.offset(part.x(), part.y(), part.z());
            if (level.isLoaded(pos) && level.getBlockState(pos).is(block(part.kind()))) continue;
            if (first == null) {
                first = pos;
                expected = block(part.kind());
            }
            missing++;
        }
        return new Inspection(missing, first, expected);
    }

    static void report(ServerLevel level, BlockPos center, ServerPlayer player) {
        var result = inspect(level, center);
        var pos = result.first();
        if (result.missing() == 0) {
            player.sendSystemMessage(Component.translatable("message.extendedpowah.assembled"));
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
        if (inspect(level, center).missing() != 0 || !machine.grid.spend(Flux.GAI)) return false;
        level.playSound(null, center, SoundEvents.BEACON_ACTIVATE, SoundSource.BLOCKS, 1, 0.5F);
        for (var part : AcceleratorLayout.PARTS) {
            if (part.kind() != AcceleratorLayout.Kind.CORE) continue;
            level.sendParticles(ParticleTypes.REVERSE_PORTAL, center.getX() + part.x() + 0.5,
                    center.getY() + 0.5, center.getZ() + part.z() + 0.5, 80, 0.7, 3.5, 0.7, 0.2);
        }
        return true;
    }
}
