package com.abandonedcity.worldgen;

import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Road network: cracked asphalt, faded lane markings, crosswalks, sidewalks with curbs,
 * potholes, weeds, street lamps, traffic lights, hydrants and abandoned cars.
 */
final class Roads {
    private Roads() {}

    private static final int R = Layout.ROAD;

    static void render(Canvas c, int pw, int pd, int gi, int gj) {
        for (int x = 0; x < pw; x++) {
            for (int z = 0; z < pd; z++) {
                if (!c.inChunk(x, z)) continue;
                boolean vert = x < R;      // strip running along Z
                boolean horiz = z < R;     // strip running along X
                if (!vert && !horiz) continue;
                if (vert && horiz) intersection(c, x, z);
                else if (vert) strip(c, x, z, x, z, true);
                else strip(c, x, z, z, x, false);
            }
        }
        furniture(c, pw, pd, gi, gj);
    }

    // ------------------------------------------------------------------ surfaces

    private static BlockState asphalt(Canvas c, int x, int z) {
        float r = c.rndW(x, 0, z, 1);
        float n = c.noise(x, z, 7f, 2);
        if (n > 0.80f && r < 0.55f) {
            float q = c.rndW(x, 1, z, 3);
            if (q < 0.4f) return Blocks.GRAVEL.defaultBlockState();
            if (q < 0.7f) return Blocks.COARSE_DIRT.defaultBlockState();
            return Blocks.DIRT.defaultBlockState();
        }
        if (r < 0.035f) return Blocks.COBBLESTONE.defaultBlockState();
        if (r < 0.06f) return Blocks.GRASS_BLOCK.defaultBlockState();
        if (r < 0.26f) return Blocks.GRAY_CONCRETE.defaultBlockState();
        if (r < 0.34f) return Blocks.BLACKSTONE.defaultBlockState();
        return Blocks.BLACK_CONCRETE.defaultBlockState();
    }

    private static void weeds(Canvas c, int x, int z, BlockState below) {
        if (!(below.is(Blocks.GRASS_BLOCK) || below.is(Blocks.COARSE_DIRT) || below.is(Blocks.DIRT))) return;
        float r = c.rndW(x, 2, z, 4);
        if (r < 0.55f) c.set(x, 0, z, Blocks.GRASS.defaultBlockState());
        else if (r < 0.62f) c.set(x, 0, z, Blocks.FERN.defaultBlockState());
        else if (r < 0.66f) c.set(x, 0, z, Blocks.DEAD_BUSH.defaultBlockState());
    }

    private static void sidewalk(Canvas c, int x, int z) {
        float r = c.rndW(x, 3, z, 5);
        c.set(x, -1, z, Blocks.STONE.defaultBlockState());
        BlockState top;
        if (r < 0.50f) top = Mat.slab(Blocks.SMOOTH_STONE_SLAB, false);
        else if (r < 0.70f) top = Mat.slab(Blocks.ANDESITE_SLAB, false);
        else if (r < 0.82f) top = Mat.slab(Blocks.COBBLESTONE_SLAB, false);
        else if (r < 0.90f) top = Mat.slab(Blocks.MOSSY_COBBLESTONE_SLAB, false);
        else {
            c.set(x, -1, z, r < 0.95f ? Blocks.GRASS_BLOCK.defaultBlockState() : Blocks.COARSE_DIRT.defaultBlockState());
            weeds(c, x, z, c.get(x, -1, z));
            return;
        }
        c.set(x, 0, z, top);
    }

    /** u = coordinate across the road (0..7), v = coordinate along it. */
    private static void strip(Canvas c, int x, int z, int u, int v, boolean alongZ) {
        if (u == 0 || u == R - 1) {
            sidewalk(c, x, z);
            return;
        }
        BlockState a = asphalt(c, x, z);
        c.set(x, -1, z, a);
        // lane markings: double yellow, dashed, faded
        if ((u == 3 || u == 4) && (v % 8) < 5 && c.rndW(x, 4, z, 6) > 0.25f) {
            c.set(x, -1, z, Blocks.YELLOW_CONCRETE.defaultBlockState());
        }
        // crosswalks next to the intersections
        int vm = v % Layout.CELL;
        boolean cross = (vm >= R && vm <= R + 2) || (vm >= Layout.CELL - 3);
        if (cross && u >= 1 && u <= R - 2 && ((alongZ ? x : z) % 2 == 1) && c.rndW(x, 5, z, 7) > 0.3f) {
            c.set(x, -1, z, Blocks.WHITE_CONCRETE.defaultBlockState());
        }
        weeds(c, x, z, a);
    }

    private static void intersection(Canvas c, int x, int z) {
        boolean corner = (x <= 1 || x >= R - 2) && (z <= 1 || z >= R - 2);
        if (corner) {
            sidewalk(c, x, z);
            return;
        }
        BlockState a = asphalt(c, x, z);
        c.set(x, -1, z, a);
        weeds(c, x, z, a);
    }

    // ------------------------------------------------------------------ furniture & cars

    private static void furniture(Canvas c, int pw, int pd, int gi, int gj) {
        // street lamps (staggered on both sidewalks)
        for (int v = R; v < Layout.CELL; v++) {
            if (v % 10 == 4) {
                if (pd > v) Props.lamp(c, R - 1, v, false, 20 + v);
                if (pw > v) Props.lamp(c, v, R - 1, true, 30 + v);
            }
            if (v % 10 == 9) {
                if (pd > v) Props.lamp(c, 0, v, false, 40 + v);
                if (pw > v) Props.lamp(c, v, 0, true, 50 + v);
            }
        }
        // traffic lights on the intersection corners
        Props.trafficLight(c, 1, 1, 1);
        Props.trafficLight(c, R - 2, 1, 2);
        Props.trafficLight(c, 1, R - 2, 3);
        Props.trafficLight(c, R - 2, R - 2, 4);

        // hydrants & bins near the lot corner
        if (c.chance(1, 0, 1, 60, 0.6f) && pd > 20) Props.hydrant(c, R - 1, 20);
        if (c.chance(2, 0, 2, 61, 0.6f) && pw > 20) Props.hydrant(c, 20, R - 1);
        if (c.chance(3, 0, 3, 62, 0.5f) && pd > 15) Props.trashCan(c, R - 1, 15);
        if (c.chance(4, 0, 4, 63, 0.5f) && pw > 25) Props.trashCan(c, 25, R - 1);

        // abandoned cars in the lanes (vertical road: x lanes 1..3 / 4..6, horizontal: z lanes)
        for (int k = 0; k < 2; k++) {
            int v = 11 + k * 11;
            if (pd > v + 5 && c.chance(k, 0, 5, 70 + k, 0.22f)) {
                int lane = c.chance(k, 1, 5, 71, 0.5f) ? 1 : 4;
                int jitter = (int) (c.rnd(k, 2, 5, 72) * 3) - 1;
                Props.car(c, lane + (lane == 1 ? 0 : 0), v + jitter, false, (int) (c.rnd(k, 3, 5, 73) * 10), 80 + k);
            }
            if (pw > v + 5 && c.chance(5, 0, k, 74 + k, 0.22f)) {
                int lane = c.chance(5, 1, k, 75, 0.5f) ? 1 : 4;
                int jitter = (int) (c.rnd(5, 2, k, 76) * 3) - 1;
                Props.car(c, v + jitter, lane, true, (int) (c.rnd(5, 3, k, 77) * 10), 90 + k);
            }
        }
        // road rubble
        for (int k = 0; k < 3; k++) {
            if (c.chance(k, 9, 9, 100 + k, 0.35f)) {
                int rv = R + 2 + (int) (c.rnd(k, 8, 9, 101 + k) * 18);
                int ru = 1 + (int) (c.rnd(k, 7, 9, 102 + k) * 6);
                if (c.chance(k, 6, 9, 103 + k, 0.5f)) Props.rubblePile(c, ru, rv, 2, 110 + k);
                else Props.rubblePile(c, rv, ru, 2, 120 + k);
            }
        }
    }
}
