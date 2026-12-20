package dev.extendedpowah;

record BulkLiquid(Kind kind, long amount) {
    enum Kind { NONE, WATER, LAVA }
    static final BulkLiquid EMPTY = new BulkLiquid(Kind.NONE, 0);

    static final class Supply {
        private final BulkLiquid full;
        private long tick = Long.MIN_VALUE;
        BulkLiquid remaining = EMPTY;

        Supply(Kind kind) {
            full = new BulkLiquid(kind, Long.MAX_VALUE);
        }

        BulkLiquid available(long now) {
            if (tick != now) {
                remaining = full;
                tick = now;
            }
            return remaining;
        }
    }

    static BulkLiquid restore(String kind, long amount) {
        return switch (kind) {
            case "WATER" -> EMPTY.add(Kind.WATER, amount);
            case "LAVA" -> EMPTY.add(Kind.LAVA, amount);
            default -> EMPTY;
        };
    }

    long roomFor(Kind incoming) {
        return incoming != Kind.NONE && (kind == Kind.NONE || kind == incoming) ? Long.MAX_VALUE - amount : 0;
    }

    BulkLiquid add(Kind incoming, long quantity) {
        long added = Math.min(roomFor(incoming), quantity);
        return added <= 0 ? this : new BulkLiquid(incoming, amount + added);
    }

    BulkLiquid remove(long quantity) {
        if (quantity <= 0) return this;
        return quantity >= amount ? EMPTY : new BulkLiquid(kind, amount - quantity);
    }

    long offer(int tier) {
        return tier == Technology.STAGES.size() ? amount : Math.min(amount, Technology.fluidBatch(tier));
    }

    int offeredInt() { return (int) Math.min(amount, Integer.MAX_VALUE); }
}
