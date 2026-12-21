package dev.extendedpowah;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.transfer.energy.EnergyHandler;
import net.neoforged.neoforge.transfer.transaction.Transaction;

final class EnergyProbe {
    private static EnergyHandler port(ServerLevel level, BlockPos pos, Direction face) {
        return level.getCapability(Capabilities.Energy.BLOCK, pos, face);
    }

    static void configureOutput(ServerLevel level, BlockPos pos) {}

    static boolean has(ServerLevel level, BlockPos pos, Direction face) {
        return port(level, pos, face) != null;
    }

    static int insert(ServerLevel level, BlockPos pos, Direction face, int amount, boolean simulate) {
        var port = port(level, pos, face);
        if (port == null) return 0;
        try (var tx = Transaction.openRoot()) {
            int moved = port.insert(amount, tx);
            if (!simulate) tx.commit();
            return moved;
        }
    }

    static int extract(ServerLevel level, BlockPos pos, Direction face, int amount, boolean simulate) {
        var port = port(level, pos, face);
        if (port == null) return 0;
        try (var tx = Transaction.openRoot()) {
            int moved = port.extract(amount, tx);
            if (!simulate) tx.commit();
            return moved;
        }
    }
}
