package dev.extendedpowah;

import java.math.BigInteger;
import java.util.Map;

record BulkCharge(Map<String, BigInteger> materials) {
    static final BulkCharge FOCUS = new BulkCharge(Map.of(
            "minecraft:iron_ingot", BigInteger.TEN.pow(12), "minecraft:quartz", BigInteger.TEN.pow(16)));
    static final BulkCharge CROWN = new BulkCharge(Map.of(
            "minecraft:diamond", BigInteger.TEN.pow(16), "extendedpowah:quantum_alloy", BigInteger.TEN.pow(20)));

    boolean debit(ResourceVault vault, boolean execute) {
        if (vault == null) return false;
        for (var entry : materials.entrySet())
            if (vault.count(entry.getKey()).compareTo(entry.getValue()) < 0) return false;
        if (execute) materials.forEach(vault::take);
        return true;
    }
}
