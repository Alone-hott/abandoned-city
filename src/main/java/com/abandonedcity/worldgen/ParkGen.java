package com.abandonedcity.worldgen;

import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;

import java.util.Random;

/** Overgrown park: pond with lily pads, crossing paths, dense trees, playground and gazebo. */
final class ParkGen {
    private ParkGen() {}

    static void generate(Canvas c, int x0, int z0) {
        Random rng = new Random(c.seed);
        int L = Layout.LOT;
        Ground.grass(c, x0, z0, L, L, 0.55f);

        // crossing paths
        int pc = x0 + L / 2 - 1, pz = z0 + L / 2 - 1;
        Ground.path(c, pc, z0, 0, 1, L);
        Ground.path(c, x0, pz, 1, 0, L);

        // pond in a random quadrant
        int qx = rng.nextBoolean() ? x0 + 5 : x0 + L - 6;
        int qz = rng.nextBoolean() ? z0 + 5 : z0 + L - 6;
        pond(c, qx, qz, 4);

        // gazebo and playground in the other corners
        int gx = qx < x0 + L / 2 ? x0 + L - 8 : x0 + 2;
        int gz = qz < z0 + L / 2 ? z0 + L - 8 : z0 + 2;
        gazebo(c, gx, gz);
        int px = qx < x0 + L / 2 ? x0 + L - 8 : x0 + 2;
        int pzz = qz < z0 + L / 2 ? z0 + 2 : z0 + L - 9;
        if (px != gx || pzz != gz) playground(c, px, pzz, rng);

        // trees, bushes, benches
        for (int i = 0; i < 16; i++) {
            int x = x0 + 1 + rng.nextInt(L - 2), z = z0 + 1 + rng.nextInt(L - 2);
            if (Math.abs(x - pc) <= 2 || Math.abs(z - pz) <= 2) { // keep paths clear, put benches beside them
                if (i % 3 == 0) Props.bench(c, x, z, Math.abs(z - pz) <= 2);
                continue;
            }
            if (Math.hypot(x - qx, z - qz) < 6) continue;
            if (Math.abs(x - gx - 3) < 5 && Math.abs(z - gz - 3) < 5) continue;
            int k = rng.nextInt(5);
            if (k <= 1) Props.oakTree(c, x, z, 5 + rng.nextInt(3), i);
            else if (k == 2) Props.deadTree(c, x, z, 4 + rng.nextInt(4), i);
            else Props.bush(c, x, z, i);
        }
    }

    private static void pond(Canvas c, int cx, int cz, int r) {
        for (int dx = -r - 1; dx <= r + 1; dx++) {
            for (int dz = -r - 1; dz <= r + 1; dz++) {
                double dist = Math.sqrt(dx * dx + dz * dz + 0.7 * c.rnd(cx + dx, 0, cz + dz, 1100) * 4);
                int x = cx + dx, z = cz + dz;
                if (!c.inChunk(x, z)) continue;
                if (dist <= r) {
                    c.set(x, -3, z, Blocks.CLAY.defaultBlockState());
                    c.set(x, -2, z, Blocks.CLAY.defaultBlockState());
                    c.set(x, -1, z, Mat.water());
                    c.set(x, 0, z, Mat.AIR);
                    if (c.chance(x, 0, z, 1101, 0.18f)) c.set(x, 0, z, Blocks.LILY_PAD.defaultBlockState());
                } else if (dist <= r + 1.6) {
                    c.set(x, -1, z, c.chance(x, 0, z, 1102, 0.5f) ? Blocks.MUD.defaultBlockState() : Blocks.GRASS_BLOCK.defaultBlockState());
                    if (c.chance(x, 1, z, 1103, 0.35f)) c.set(x, 0, z, Blocks.TALL_GRASS.defaultBlockState());
                }
            }
        }
    }

    private static void gazebo(Canvas c, int x, int z) {
        int s = 6;
        for (int dx = 0; dx < s; dx++)
            for (int dz = 0; dz < s; dz++) c.set(x + dx, -1, z + dz, Blocks.STONE_BRICKS.defaultBlockState());
        int[][] posts = {{0, 0}, {s - 1, 0}, {0, s - 1}, {s - 1, s - 1}};
        for (int[] p : posts)
            for (int y = 0; y < 4; y++)
                if (y < 2 || !c.chance(x + p[0], y, z + p[1], 1110, 0.3f))
                    c.set(x + p[0], y, z + p[1], Mat.log(Blocks.SPRUCE_LOG, Direction.Axis.Y));
        for (int dx = -1; dx <= s; dx++)
            for (int dz = -1; dz <= s; dz++) {
                if (c.chance(x + dx, 4, z + dz, 1111, 0.22f)) continue;
                boolean edge = dx == -1 || dz == -1 || dx == s || dz == s;
                if (edge) {
                    Direction f = dx == -1 ? Direction.EAST : dx == s ? Direction.WEST : dz == -1 ? Direction.SOUTH : Direction.NORTH;
                    c.set(x + dx, 4, z + dz, Mat.stairs(Blocks.SPRUCE_STAIRS, f, false));
                } else {
                    c.set(x + dx, 4, z + dz, Blocks.SPRUCE_PLANKS.defaultBlockState());
                }
            }
        c.set(x + 2, 0, z + 2, Mat.slab(Blocks.SPRUCE_SLAB, false));
        c.set(x + 3, 0, z + 3, Mat.slab(Blocks.SPRUCE_SLAB, false));
    }

    private static void playground(Canvas c, int x, int z, Random rng) {
        // sandbox
        for (int dx = 0; dx < 4; dx++)
            for (int dz = 0; dz < 4; dz++) {
                boolean edge = dx == 0 || dz == 0 || dx == 3 || dz == 3;
                c.set(x + dx, -1, z + dz, Blocks.SAND.defaultBlockState());
                if (edge && !c.chance(x + dx, 0, z + dz, 1120, 0.2f)) c.set(x + dx, 0, z + dz, Mat.slab(Blocks.OAK_SLAB, false));
            }
        // swing set
        int sx = x + 6, sz = z;
        for (int y = 0; y < 4; y++) {
            c.set(sx, y, sz, Mat.log(Blocks.OAK_LOG, Direction.Axis.Y));
            c.set(sx + 4, y, sz, Mat.log(Blocks.OAK_LOG, Direction.Axis.Y));
        }
        for (int dx = 0; dx <= 4; dx++) c.set(sx + dx, 4, sz, Mat.log(Blocks.OAK_LOG, Direction.Axis.X));
        for (int dx = 1; dx <= 3; dx += 2) {
            if (c.chance(sx + dx, 0, sz, 1121, 0.7f)) {
                c.set(sx + dx, 3, sz, Blocks.CHAIN.defaultBlockState());
                c.set(sx + dx, 2, sz, Blocks.CHAIN.defaultBlockState());
                c.set(sx + dx, 1, sz, Mat.slab(Blocks.OAK_SLAB, true));
            }
        }
        // slide
        int lx = x, lz = z + 6;
        for (int k = 0; k < 4; k++) {
            c.set(lx + k, 3 - k, lz, Mat.stairs(Blocks.SMOOTH_QUARTZ_STAIRS, Direction.WEST, false));
        }
        c.set(lx + 4, 0, lz, Blocks.OAK_FENCE.defaultBlockState());
        c.set(lx + 4, 1, lz, Blocks.OAK_FENCE.defaultBlockState());
        c.set(lx + 4, 2, lz, Blocks.OAK_FENCE.defaultBlockState());
        c.set(lx + 4, 3, lz, Mat.slab(Blocks.OAK_SLAB, false));
    }
}
