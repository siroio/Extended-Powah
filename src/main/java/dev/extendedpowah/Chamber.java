package dev.extendedpowah;

enum Chamber {
    DIRAC(2, 0x70fcff), LAMINATOR(2, 0xad94ff), COLUMN(3, 0x53c7ff),
    COMPRESSOR(5, 0xc58cff), FORGE(7, 0xffb66a);

    static final int PERIOD = 30;
    final int radius;
    final int tint;

    Chamber(int radius, int tint) {
        this.radius = radius;
        this.tint = tint;
    }

    static Chamber of(Beamline.Station station) {
        if (station == null) return null;
        return switch (station) {
            case CORE -> DIRAC;
            case LAMINATOR -> LAMINATOR;
            case COLUMN -> COLUMN;
            case COMPRESSOR -> COMPRESSOR;
            case FORGE -> FORGE;
            default -> null;
        };
    }

    double focus() { return radius / 2 + 1.03; }
}
