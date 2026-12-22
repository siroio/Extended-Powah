package dev.extendedpowah;

import net.minecraft.nbt.CompoundTag;

import java.math.BigInteger;
import java.util.Arrays;
import java.util.List;

import static java.math.BigInteger.*;

final class FieldBank {
    enum Channel {
        DEGENERACY("DE"), ANTIMATTER("AM"), GRAVITY("GW"), VACUUM("VE"), CURVATURE("SC"), NEGATIVE("NE");

        final String symbol;
        Channel(String symbol) { this.symbol = symbol; }
    }

    static final List<Channel> CHANNELS = List.of(Channel.values());
    static final int SOURCE_LIMIT = 64;
    static final int CELL_LIMIT = 4096;
    private static final List<BigInteger> FACTORS = List.of(ONE, TEN.pow(12), TEN.pow(48), TEN.pow(192));
    private final BigInteger base;
    private final BigInteger[] amounts = new BigInteger[CHANNELS.size()];
    private int tier;
    BigInteger capacity;

    FieldBank(int capacity) {
        base = BigInteger.valueOf(capacity);
        this.capacity = base;
        Arrays.fill(amounts, ZERO);
    }

    BigInteger scale(int amount) { return FACTORS.get(tier).multiply(valueOf(amount)); }
    int tier() { return tier; }

    boolean expand() {
        if (tier + 1 >= FACTORS.size()) return false;
        capacity = base.multiply(FACTORS.get(++tier));
        return true;
    }

    static FieldBank forStation(Beamline.Station station) {
        if (station == null) return null;
        return switch (station) {
            case FIELD_CELL -> new FieldBank(CELL_LIMIT);
            case CORE, PULSAR, COLLIDER, INFLATOR, OBSERVATORY -> new FieldBank(SOURCE_LIMIT);
            default -> null;
        };
    }

    BigInteger stored(Channel channel) { return amounts[channel.ordinal()]; }

    int residue(Channel channel) { return stored(channel).mod(valueOf(15)).intValue(); }

    boolean full() {
        for (var amount : amounts) if (amount.compareTo(capacity) < 0) return false;
        return true;
    }

    boolean fits(Channel channel, BigInteger amount) {
        return amount.signum() >= 0 && capacity.subtract(stored(channel)).compareTo(amount) >= 0;
    }

    BigInteger receive(Channel channel, int offered) { return receive(channel, valueOf(offered)); }

    BigInteger receive(Channel channel, BigInteger offered) {
        var accepted = offered.max(ZERO).min(capacity.subtract(stored(channel)));
        amounts[channel.ordinal()] = stored(channel).add(accepted);
        return accepted;
    }

    void debit(Channel channel, int amount) { debit(channel, valueOf(amount)); }

    void debit(Channel channel, BigInteger amount) {
        if (amount.signum() < 0 || amount.compareTo(stored(channel)) > 0) throw new IllegalArgumentException(channel.symbol);
        amounts[channel.ordinal()] = stored(channel).subtract(amount);
    }

    boolean exchange(BigInteger[] costs, Channel output, BigInteger yield, boolean execute) {
        if (costs.length != amounts.length || yield.signum() < 0) return false;
        var next = amounts.clone();
        for (int i = 0; i < next.length; i++) {
            if (costs[i].signum() < 0 || next[i].compareTo(costs[i]) < 0) return false;
            next[i] = next[i].subtract(costs[i]);
        }
        if (output != null) {
            int i = output.ordinal();
            next[i] = next[i].add(yield);
            if (next[i].compareTo(capacity) > 0) return false;
        } else if (yield.signum() != 0) return false;
        if (execute) System.arraycopy(next, 0, amounts, 0, next.length);
        return true;
    }

    BigInteger transferTo(FieldBank target) {
        if (this == target) return ZERO;
        var total = ZERO;
        for (var channel : CHANNELS) {
            if (stored(channel).signum() == 0) continue;
            var sent = target.receive(channel, stored(channel));
            debit(channel, sent);
            total = total.add(sent);
        }
        return total;
    }

    void save(CompoundTag tag) {
        tag.putInt("fieldTier", tier);
        for (var channel : CHANNELS)
            tag.putString("field/" + channel.symbol, stored(channel).toString());
    }

    void load(CompoundTag tag) {
        tier = Math.clamp(QuantumKey.readLong(tag, "fieldTier"), 0, FACTORS.size() - 1);
        capacity = base.multiply(FACTORS.get(tier));
        for (var channel : CHANNELS) {
            var key = "field/" + channel.symbol;
            var text = MachineEntity.text(tag, key);
            var amount = text.isEmpty() ? valueOf(QuantumKey.readLong(tag, key))
                    : text.length() <= 196 && text.chars().allMatch(c -> c >= '0' && c <= '9') ? new BigInteger(text) : ZERO;
            amounts[channel.ordinal()] = amount.max(ZERO).min(capacity);
        }
    }
}
