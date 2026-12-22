package dev.extendedpowah;

import java.math.BigInteger;
import java.util.List;
import static java.math.BigInteger.*;

record DenseFlux(Amount work, Amount output, Amount input) {
    static final BigInteger E = valueOf(7).shiftLeft(122);
    static final Flux START = new Flux(TEN.pow(896), ZERO);
    private static final BigInteger UNIT = E.subtract(ONE);
    private static final Amount NONE = new Amount(0, UNIT);
    private static final Amount PRICE = new Amount(10, UNIT);
    private static final List<Amount> WORK = List.of(NONE, phase(30), phase(53), phase(76), phase(99));
    static final DenseFlux EMPTY = new DenseFlux(NONE, NONE, NONE);

    record Amount(int coefficient, BigInteger exponent) {
        Amount {
            if (coefficient < 0 || coefficient > 20 || exponent.signum() < 0 || exponent.compareTo(E) > 0)
                throw new IllegalArgumentException();
        }

        Amount plus(Amount other) {
            if (!exponent.equals(other.exponent)) throw new IllegalArgumentException();
            return new Amount(coefficient + other.coefficient, exponent);
        }

        Amount minus(Amount other) {
            if (!exponent.equals(other.exponent) || coefficient < other.coefficient) throw new IllegalStateException();
            return new Amount(coefficient - other.coefficient, exponent);
        }
    }

    private static Amount phase(int n) {
        return new Amount(1, valueOf(7).shiftLeft(n));
    }

    DenseFlux {
        if (!WORK.contains(work) || !UNIT.equals(output.exponent) || !UNIT.equals(input.exponent)
                || output.coefficient % 4 != 0 || output.coefficient > 12 || input.coefficient % 2 != 0
                || output.coefficient == 12 && !work.equals(NONE)) throw new IllegalArgumentException();
    }

    int stage() { return WORK.indexOf(work); }
    boolean full() { return output.coefficient == 12; }
    boolean funded() { return input.coefficient >= PRICE.coefficient; }

    DenseFlux advance() {
        if (full()) throw new IllegalStateException();
        var source = work.equals(NONE) ? phase(7) : work;
        var next = source.exponent.shiftLeft(23);
        if (next.equals(E)) return new DenseFlux(NONE, output.plus(new Amount(4, next.subtract(ONE))), input);
        return new DenseFlux(new Amount(1, next), output, input);
    }

    boolean fits(Amount incoming) {
        return UNIT.equals(incoming.exponent) && incoming.coefficient > 0 && incoming.coefficient % 4 == 0
                && input.coefficient + incoming.coefficient <= 20;
    }

    DenseFlux receive(Amount incoming) {
        if (!fits(incoming)) throw new IllegalStateException();
        return new DenseFlux(work, output, input.plus(incoming));
    }

    DenseFlux sent() { return new DenseFlux(work, NONE, input); }
    DenseFlux pay() { return new DenseFlux(work, output, input.minus(PRICE)); }

    String encode() { return work.coefficient + "@" + work.exponent + ":" + output.coefficient + ":" + input.coefficient + "@" + UNIT; }

    static DenseFlux decode(String text) {
        if (text.length() > 84 || text.isEmpty()) return EMPTY;
        var fields = text.split(":", -1);
        if (fields.length != 3) return EMPTY;
        var work = WORK.stream().filter(w -> fields[0].equals(w.coefficient + "@" + w.exponent)).findFirst();
        if (work.isEmpty() || !fields[2].endsWith("@" + UNIT)) return EMPTY;
        try {
            var value = new DenseFlux(work.get(), new Amount(Integer.parseInt(fields[1]), UNIT),
                    new Amount(Integer.parseInt(fields[2].substring(0, fields[2].indexOf('@'))), UNIT));
            return text.equals(value.encode()) ? value : EMPTY;
        } catch (IllegalArgumentException invalid) {
            return EMPTY;
        }
    }
}
