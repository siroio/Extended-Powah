package dev.extendedpowah;

import net.minecraft.nbt.CompoundTag;

import java.util.List;

final class FieldBank {
    enum Channel {
        DEGENERACY("DE"), ANTIMATTER("AM"), GRAVITY("GW"), VACUUM("VE"), CURVATURE("SC"), NEGATIVE("NE");

        final String symbol;
        Channel(String symbol) { this.symbol = symbol; }
    }

    static final List<Channel> CHANNELS = List.of(Channel.values());
    static final int SOURCE_LIMIT = 64;
    static final int CELL_LIMIT = 4096;
    final int capacity;
    private final int[] amounts = new int[CHANNELS.size()];

    FieldBank(int capacity) {
        this.capacity = capacity;
    }

    static FieldBank forStation(Beamline.Station station) {
        if (station == null) return null;
        return switch (station) {
            case FIELD_CELL -> new FieldBank(CELL_LIMIT);
            case CORE, PULSAR, COLLIDER, INFLATOR, OBSERVATORY -> new FieldBank(SOURCE_LIMIT);
            default -> null;
        };
    }

    int stored(Channel channel) {
        return amounts[channel.ordinal()];
    }

    boolean full() {
        for (int amount : amounts) if (amount < capacity) return false;
        return true;
    }

    int receive(Channel channel, int offered) {
        int accepted = Math.clamp(offered, 0, capacity - stored(channel));
        amounts[channel.ordinal()] += accepted;
        return accepted;
    }

    void debit(Channel channel, int amount) {
        if (amount < 0 || amount > stored(channel)) throw new IllegalArgumentException(channel.symbol);
        amounts[channel.ordinal()] -= amount;
    }

    int transferTo(FieldBank target) {
        if (this == target) return 0;
        int total = 0;
        for (var channel : CHANNELS) {
            int sent = target.receive(channel, stored(channel));
            debit(channel, sent);
            total += sent;
        }
        return total;
    }

    void save(CompoundTag tag) {
        for (var channel : CHANNELS)
            if (stored(channel) > 0) tag.putLong("field/" + channel.symbol, stored(channel));
    }

    void load(CompoundTag tag) {
        for (var channel : CHANNELS)
            amounts[channel.ordinal()] = Math.clamp(QuantumKey.readLong(tag, "field/" + channel.symbol), 0, capacity);
    }
}
