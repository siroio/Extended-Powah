package dev.extendedpowah;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.energy.IEnergyStorage;

final class EnergyProbe {
    private static IEnergyStorage port(ServerLevel level, BlockPos pos, Direction face) {
        return level.getCapability(Capabilities.EnergyStorage.BLOCK, pos, face);
    }

    static void configureOutput(ServerLevel level, BlockPos pos) {
        var cube = (mekanism.common.tile.TileEntityEnergyCube) level.getBlockEntity(pos);
        var energy = cube.getConfig().getConfig(mekanism.common.lib.transmitter.TransmissionType.ENERGY);
        energy.setDataType(mekanism.common.tile.component.config.DataType.INPUT, mekanism.api.RelativeSide.BACK);
        energy.setDataType(mekanism.common.tile.component.config.DataType.OUTPUT, mekanism.api.RelativeSide.FRONT);
        cube.invalidateCapabilities();
    }

    static boolean has(ServerLevel level, BlockPos pos, Direction face) {
        return port(level, pos, face) != null;
    }

    static int insert(ServerLevel level, BlockPos pos, Direction face, int amount, boolean simulate) {
        var port = port(level, pos, face);
        if (port == null) return 0;
        return port.receiveEnergy(amount, simulate);
    }

    static int extract(ServerLevel level, BlockPos pos, Direction face, int amount, boolean simulate) {
        var port = port(level, pos, face);
        if (port == null) return 0;
        return port.extractEnergy(amount, simulate);
    }
}
