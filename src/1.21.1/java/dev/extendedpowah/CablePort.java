package dev.extendedpowah;

import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.energy.IEnergyStorage;

record CablePort(PowerLink link) implements IEnergyStorage {
    @Override public int getEnergyStored() { return extractEnergy(Integer.MAX_VALUE, true); }
    @Override public int getMaxEnergyStored() { return Integer.MAX_VALUE; }
    @Override public boolean canReceive() { return true; }
    @Override public boolean canExtract() { return true; }

    @Override
    public int receiveEnergy(int amount, boolean simulate) {
        return link.relay(false, amount, (level, port, limit) -> {
            var target = level.getCapability(Capabilities.EnergyStorage.BLOCK, port.pos(), port.face());
            return target == null || !target.canReceive() ? 0 : target.receiveEnergy(limit, simulate);
        });
    }

    @Override
    public int extractEnergy(int amount, boolean simulate) {
        return link.relay(true, amount, (level, port, limit) -> {
            var target = level.getCapability(Capabilities.EnergyStorage.BLOCK, port.pos(), port.face());
            return target == null || !target.canExtract() ? 0 : target.extractEnergy(limit, simulate);
        });
    }
}
