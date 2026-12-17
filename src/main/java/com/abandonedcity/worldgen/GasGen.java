package com.abandonedcity.worldgen;

import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;

import java.util.Random;

/** Gas station: convenience store, pump canopy, pumps, price sign and a couple of left-behind cars. */
final class GasGen {
    private GasGen() {}

    static void generate(Canvas c, int x0, int z0) {
        Random rng = new Random(c.seed);
        int L = Layout.LOT;

        // asphalt apron
        for (int x = x0; x < x0 + L; x++)
            for (int z = z0; z < z0 + L; z++) {
                if (!c.inChunk(x, z)) continue;
                float r = c.rndW(x, 0, z, 1500);
                if (r < 0.05f) { c.set(x, -1, z, Blocks.GRASS_BLOCK.defaultBlockState()); Ground.plant(c, x, z, 8); }
                else c.set(x, -1, z, (r < 0.30f ? Blocks.GRAY_CONCRETE : Blocks.BLACK_CONCRETE).defaultBlockState());
            }

        store(c, x0 + 1, z0 + 1, 11, 7, rng);
        canopy(c, x0 + 3, z0 + 11, 15, 8, rng);

        // price sign pole at the road corner
        int px = x0 + 20, pz = z0 + 2;
        int ph = 9;
        for (int y = 0; y < ph; y++) c.set(px, y, pz, Blocks.IRON_BARS.defaultBlockState());
        for (int dy = 0; dy < 3; dy++)
            for (int dx = -1; dx <= 1; dx++) {
                if (c.chance(px + dx, ph + dy, pz, 1501, 0.18f)) continue;
                c.set(px + dx, ph + dy - 1 + 1, pz,
                        (dy == 1 ? Blocks.YELLOW_CONCRETE : Blocks.RED_CONCRETE).defaultBlockState());
            }

        if (rng.nextInt(10) < 6) Props.car(c, x0 + 13, z0 + 2, true, rng.nextInt(10), 1502);
        Props.rubblePile(c, x0 + 3 + rng.nextInt(15), z0 + 9, 1, 1503);
        Props.trashCan(c, x0 + 12, z0 + 8);
    }

    private static void store(Canvas c, int x, int z, int w, int d, Random rng) {
        int h = 4;
        for (int dx = 0; dx < w; dx++)
            for (int dz = 0; dz < d; dz++) {
                int wx = x + dx, wz = z + dz;
                if (!c.inChunk(wx, wz)) continue;
                c.set(wx, -1, wz, Blocks.STONE_BRICKS.defaultBlockState());
                boolean perim = dx == 0 || dz == 0 || dx == w - 1 || dz == d - 1;
                if (c.chance(wx, 0, wz, 1510, 0.1f)) c.set(wx, -1, wz, Blocks.CRACKED_STONE_BRICKS.defaultBlockState());
                for (int y = 0; y <= h; y++) {
                    float r = c.rnd(wx, y, wz, 1511);
                    if (y == 0 && !perim) { c.set(wx, y, wz, Blocks.SMOOTH_STONE.defaultBlockState()); continue; }
                    if (y == h) { // flat roof with parapet
                        if (r > 0.08f) c.set(wx, y, wz, Blocks.SMOOTH_STONE.defaultBlockState());
                        continue;
                    }
                    if (!perim) continue;
                    boolean corner = (dx == 0 || dx == w - 1) && (dz == 0 || dz == d - 1);
                    boolean door = dz == d - 1 && dx >= w / 2 - 1 && dx <= w / 2 && y <= 2 && y >= 1;
                    if (door) continue;
                    if (corner) c.set(wx, y, wz, Blocks.WHITE_CONCRETE.defaultBlockState());
                    else if (y >= 1 && y <= 2 && dz == d - 1) { // storefront glass
                        if (r < 0.30f) c.set(wx, y, wz, Mat.thin(Blocks.GLASS_PANE, true));
                    } else if (y == 2 && r < 0.4f) c.set(wx, y, wz, Mat.thin(Blocks.GLASS_PANE, dz == 0 || dz == d - 1));
                    else if (r < 0.65f) c.set(wx, y, wz, Blocks.WHITE_CONCRETE.defaultBlockState());
                    else if (r < 0.88f) c.set(wx, y, wz, Blocks.LIGHT_GRAY_CONCRETE.defaultBlockState());
                    else if (y == 3 || r < 0.93f) c.set(wx, y, wz, Blocks.RED_CONCRETE.defaultBlockState());
                }
            }
        // red stripe along the roof edge
        for (int dx = 0; dx < w; dx++)
            if (!c.chance(x + dx, 3, z + d - 1, 1512, 0.3f)) c.set(x + dx, 3, z + d - 1, Blocks.RED_CONCRETE.defaultBlockState());
        // shelves & counter
        for (int dx = 2; dx < w - 3; dx++) {
            if (c.chance(x + dx, 1, z + 2, 1513, 0.3f)) continue;
            c.set(x + dx, 1, z + 2, Blocks.OAK_PLANKS.defaultBlockState());
            c.set(x + dx, 2, z + 2, Blocks.BARREL.defaultBlockState());
        }
        for (int dx = w - 4; dx < w - 1; dx++) c.set(x + dx, 1, z + d - 3, Mat.slab(Blocks.SMOOTH_STONE_SLAB, false));
        c.set(x + 2, 1, z + d - 2, Blocks.COBWEB.defaultBlockState());
    }

    private static void canopy(Canvas c, int x, int z, int w, int d, Random rng) {
        int h = 5;
        boolean collapsed = rng.nextInt(10) < 4;
        int hx = x + rng.nextInt(w), hz = z + rng.nextInt(d);
        for (int dx = 0; dx < w; dx++)
            for (int dz = 0; dz < d; dz++) {
                int wx = x + dx, wz = z + dz;
                if (!c.inChunk(wx, wz)) continue;
                boolean gone = c.chance(wx, h, wz, 1520, 0.07f)
                        || (collapsed && Math.hypot(wx - hx, wz - hz) < 3.5);
                boolean rim = dx == 0 || dz == 0 || dx == w - 1 || dz == d - 1;
                if (!gone) c.set(wx, h, wz, (rim ? Blocks.RED_CONCRETE : Blocks.WHITE_CONCRETE).defaultBlockState());
                else if (collapsed && c.chance(wx, 0, wz, 1521, 0.5f)) c.set(wx, 0, wz, Mat.rubble(c.rnd(wx, 1, wz, 1522)));
            }
        // pillars
        int[][] pillars = {{0, 0}, {w - 1, 0}, {0, d - 1}, {w - 1, d - 1}, {w / 2, 0}, {w / 2, d - 1}};
        for (int[] p : pillars)
            for (int y = 0; y < h; y++) {
                if (y > 2 && c.chance(x + p[0], y, z + p[1], 1523, 0.15f)) break;
                c.set(x + p[0], y, z + p[1], (y % 2 == 0 ? Blocks.WHITE_CONCRETE : Blocks.LIGHT_GRAY_CONCRETE).defaultBlockState());
            }
        // pump islands and pumps
        for (int k = 0; k < 3; k++) {
            int px = x + 2 + k * 5, pz = z + 3;
            for (int dx = 0; dx < 3; dx++)
                for (int dz = 0; dz < 2; dz++)
                    c.set(px + dx - 1, 0, pz + dz, Mat.slab(Blocks.SMOOTH_STONE_SLAB, false));
            if (c.chance(px, 2, pz, 1524, 0.75f)) {
                c.set(px, 0, pz, Blocks.RED_CONCRETE.defaultBlockState());
                c.set(px, 1, pz, Blocks.RED_CONCRETE.defaultBlockState());
                c.set(px, 2, pz, Blocks.GRAY_STAINED_GLASS_PANE.defaultBlockState());
                c.set(px, 3, pz, Mat.slab(Blocks.POLISHED_ANDESITE_SLAB, false));
                if (c.chance(px, 3, pz, 1525, 0.6f)) c.set(px, 1, pz + 1, Blocks.CHAIN.defaultBlockState());
            }
        }
        for (int k = 0; k < 3; k++) {
            // faded lane arrows
            c.set(x + 3 + k * 5, -1, z + 1, Blocks.YELLOW_CONCRETE.defaultBlockState());
        }
    }
}
