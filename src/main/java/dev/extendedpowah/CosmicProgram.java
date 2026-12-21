package dev.extendedpowah;

import java.math.BigInteger;
import java.util.List;

import static dev.extendedpowah.Beamline.Part;
import static dev.extendedpowah.FieldBank.Channel.*;

enum CosmicProgram {
    CASIMIR(8, 418, 111, 2, 1, 0, 1, 0, 0,
            new Part("casimir_plate", 4), new Part("axion_condensate"), new Part("neutralino_relic"), new Part("phonon_crystal", 4)),
    STAR(24, 602, 142, 4, 2, 2, 1, 0, 1,
            new Part("stellar_nucleus"), new Part("casimir_plate"), new Part("neutron_lamella", 8), new Part("quark_plasma", 8)),
    COSMOS(64, 960, 956, 8, 2, 2, 2, 4, 3,
            new Part("cosmic_anchor"), new Part("stellar_nucleus"), new Part("casimir_plate", 3),
            new Part("inflaton_mode", 8), new Part("planck_metric", 8), new Part("crystal_planck"));

    static final int[] SIDES = {-1, 1};
    static final List<CosmicProgram> ALL = List.of(values());
    final int radius;
    final Flux cost;
    final List<Part> inputs;
    final Part product;
    private final int[] fields;

    CosmicProgram(int radius, int fe, int q, int de, int am, int gw, int ve, int sc, int ne, Part product, Part... inputs) {
        this.radius = radius;
        this.cost = new Flux(BigInteger.TEN.pow(fe), BigInteger.TEN.pow(q));
        this.inputs = List.of(inputs);
        this.product = product;
        this.fields = new int[]{de, am, gw, ve, sc, ne};
    }

    int required(FieldBank.Channel channel) { return fields[channel.ordinal()]; }

    int target(FieldBank bank, int side) {
        int pressure = 3 * bank.stored(DEGENERACY) + 5 * bank.stored(ANTIMATTER) + bank.stored(GRAVITY);
        int phase = 2 * bank.stored(VACUUM) + 7 * bank.stored(CURVATURE) + 4 * bank.stored(NEGATIVE);
        return 1 + (side < 0 ? pressure + 2 * phase + radius : phase + 3 * pressure + radius / 2) % 15;
    }

    boolean supplied(FieldBank bank) {
        for (var channel : FieldBank.CHANNELS)
            if (bank.stored(channel) < required(channel)) return false;
        return true;
    }

    boolean hasRoom(FieldBank bank) {
        return this != CASIMIR || bank.stored(NEGATIVE) <= bank.capacity - product.count();
    }

    void consume(FieldBank bank) {
        for (var channel : FieldBank.CHANNELS) bank.debit(channel, required(channel));
        if (this == CASIMIR) bank.receive(NEGATIVE, product.count());
    }
}
