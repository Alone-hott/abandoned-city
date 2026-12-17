package com.abandonedcity.worldgen;

/** Global city layout: grid size, lot types and heights. */
public final class Layout {
    private Layout() {}

    public static final int N = 7;                 // cells per side
    public static final int CELL = 30;             // road + lot
    public static final int ROAD = 8;              // road width (sidewalk 1 + lane 3 + lane 3 + sidewalk 1)
    public static final int LOT = CELL - ROAD;     // 22
    public static final int CITY = N * CELL + ROAD;
    public static final int SKIRT = 12;            // terrain blend ring around the city

    public static final int SKIRT_TYPE = -1;
    public static final int ROAD_ONLY = 0;
    public static final int PLAZA = 1;
    public static final int TOWER = 2;
    public static final int APARTMENT = 3;
    public static final int HOUSE = 4;
    public static final int SHOP = 5;
    public static final int PARK = 6;
    public static final int PARKING = 7;
    public static final int RUBBLE = 8;
    public static final int GAS = 9;

    public static int lotType(int gi, int gj, long citySeed) {
        if (gi >= N || gj >= N) return ROAD_ONLY;
        int c = N / 2;
        int d = Math.max(Math.abs(gi - c), Math.abs(gj - c));
        float r = (Canvas.mix(citySeed ^ (gi * 7919L) ^ (gj * 104729L) ^ 0x5bd1e995L) >>> 40) / (float) (1 << 24);
        if (d == 0) return PLAZA;
        if (d == 1) {
            if (r < 0.55f) return TOWER;
            if (r < 0.70f) return PLAZA;
            if (r < 0.88f) return APARTMENT;
            return PARKING;
        }
        if (d == 2) {
            if (r < 0.25f) return TOWER;
            if (r < 0.50f) return APARTMENT;
            if (r < 0.62f) return SHOP;
            if (r < 0.74f) return PARKING;
            if (r < 0.84f) return PARK;
            if (r < 0.92f) return GAS;
            return RUBBLE;
        }
        if (r < 0.34f) return HOUSE;
        if (r < 0.46f) return APARTMENT;
        if (r < 0.58f) return SHOP;
        if (r < 0.70f) return PARK;
        if (r < 0.80f) return RUBBLE;
        if (r < 0.88f) return GAS;
        if (r < 0.94f) return PARKING;
        return TOWER;
    }

    /** Height above the base level that the lot's piece box must reserve. */
    public static int heightOf(int type) {
        switch (type) {
            case TOWER: return 4 * 20 + 14;
            case APARTMENT: return 4 * 9 + 10;
            case SHOP: return 4 * 3 + 10;
            case HOUSE: return 22;
            case PLAZA: return 36;
            case GAS: return 14;
            case PARK: return 22;
            case RUBBLE: return 22;
            case PARKING: return 12;
            default: return 12;
        }
    }
}
