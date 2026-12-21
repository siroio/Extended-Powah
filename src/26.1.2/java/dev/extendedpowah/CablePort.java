package dev.extendedpowah;

import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.transfer.energy.EnergyHandler;
import net.neoforged.neoforge.transfer.transaction.TransactionContext;

record CablePort(PowerLink link) implements EnergyHandler {
    @Override public long getCapacityAsLong() { return Long.MAX_VALUE; }

    @Override
    public long getAmountAsLong() {
        return link.relay(true, Integer.MAX_VALUE, (level, port, limit) -> {
            var target = level.getCapability(Capabilities.Energy.BLOCK, port.pos(), port.face());
            return target == null ? 0 : (int) Math.min(target.getAmountAsLong(), limit);
        });
    }

    @Override
    public int insert(int amount, TransactionContext tx) {
        return link.relay(false, amount, (level, port, limit) -> {
            var target = level.getCapability(Capabilities.Energy.BLOCK, port.pos(), port.face());
            return target == null ? 0 : target.insert(limit, tx);
        });
    }

    @Override
    public int extract(int amount, TransactionContext tx) {
        return link.relay(true, amount, (level, port, limit) -> {
            var target = level.getCapability(Capabilities.Energy.BLOCK, port.pos(), port.face());
            return target == null ? 0 : target.extract(limit, tx);
        });
    }
}
