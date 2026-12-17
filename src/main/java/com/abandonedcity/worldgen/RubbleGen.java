package com.abandonedcity.worldgen;

import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;

import java.util.Random;

/** A collapsed building: foundation remnants, wall stubs, rebar, broken columns and rubble mounds. */
final class RubbleGen {
    private RubbleGen() {}

    static void generate(Canvas c, int x0, int z0) {
        Random rng = new Random(c.seed);
        int L = Layout.LOT;
        Ground.pave(c, x0, z0, L, L, 0.7f);

        int w = 14 + rng.nextInt(6), d = 12 + rng.nextInt(6);
        int bx = x0 + (L - w) / 2, bz = z0 + (L - d) / 2;
        int cx = bx + w / 2, cz = bz + d / 2;

        for (int x = bx - 2; x < bx + w + 2; x++) {
            for (int z = bz - 2; z < bz + d + 2; z++) {
                if (!c.inChunk(x, z)) continue;
                int lx = x - bx, lz = z - bz;
                boolean inFoot = lx >= 0 && lx < w && lz >= 0 && lz < d;
                float n = c.noise(x, z, 4f, 1400);
                double dist = Math.hypot(x - cx, z - cz) / (Math.max(w, d) * 0.6);
                // mound height: high in the middle, lumpy
                int h = (int) Math.max(0, (1.1 - dist) * 5.5 * (0.5 + n) + c.rnd(x, 0, z, 1401) * 1.3 - 0.8);
                if (inFoot) {
                    c.set(x, -1, z, c.chance(x, 1, z, 1402, 0.3f) ? Blocks.COARSE_DIRT.defaultBlockState()
                            : Blocks.SMOOTH_STONE.defaultBlockState());
                    if (c.chance(x, 2, z, 1403, 0.06f)) c.set(x, -1, z, Blocks.GRAVEL.defaultBlockState());
                }
                for (int y = 0; y < h; y++) {
                    float r = c.rnd(x, y, z, 1404);
                    if (r < 0.10f) continue; // voids inside the heap
                    c.set(x, y, z, Mat.rubble(c.rnd(x, y, z, 1405)));
                }
                // wall stubs along the old perimeter
                boolean perim = inFoot && (lx == 0 || lx == w - 1 || lz == 0 || lz == d - 1);
                if (perim && c.chance(x, 3, z, 1406, 0.55f)) {
                    int sh = 1 + (int) (c.rnd(x, 4, z, 1407) * 4);
                    for (int y = 0; y < sh; y++)
                        c.set(x, y, z, (c.chance(x, y, z, 1408, 0.5f) ? Blocks.STONE_BRICKS : Blocks.CRACKED_STONE_BRICKS)
                                .defaultBlockState());
                }
                // rebar sprouting from the heap
                if (h > 1 && c.chance(x, 5, z, 1409, 0.07f)) {
                    int len = 1 + (int) (c.rnd(x, 6, z, 1410) * 3);
                    for (int k = 0; k < len; k++) c.setIfAir(x, h + k, z, Blocks.IRON_BARS.defaultBlockState());
                }
            }
        }
        // broken concrete columns
        for (int i = 0; i < 5; i++) {
            int x = bx + 2 + rng.nextInt(w - 3), z = bz + 2 + rng.nextInt(d - 3);
            int h = 3 + rng.nextInt(7);
            for (int y = 0; y < h; y++) {
                if (y > 3 && c.chance(x, y, z, 1411, 0.25f)) break;
                c.set(x, y, z, Blocks.LIGHT_GRAY_CONCRETE.defaultBlockState());
            }
        }
        // a fallen slab leaning on the heap
        int sx = cx - 3, sz = cz - 2;
        for (int k = 0; k < 6; k++)
            for (int dz = 0; dz < 3; dz++) {
                c.set(sx + k, 2 + k / 2, sz + dz, Mat.slab(Blocks.SMOOTH_STONE_SLAB, k % 2 == 1));
            }
        // twisted car under the debris, plants taking over
        if (rng.nextBoolean()) Props.car(c, bx - 1, bz + d + 1, true, rng.nextInt(10), 1412);
        for (int i = 0; i < 6; i++) {
            int x = x0 + 1 + rng.nextInt(L - 2), z = z0 + 1 + rng.nextInt(L - 2);
            if (x >= bx - 1 && x < bx + w + 1 && z >= bz - 1 && z < bz + d + 1) continue;
            if (rng.nextInt(3) == 0) Props.oakTree(c, x, z, 5 + rng.nextInt(3), i);
            else Props.deadTree(c, x, z, 4 + rng.nextInt(3), i);
        }
        // vines draped over the pile
        for (int i = 0; i < 8; i++) {
            Direction dir = Mat.HORIZ[i % 4];
            int vx = cx + (rng.nextInt(9) - 4), vz = cz + (rng.nextInt(9) - 4);
            for (int y = 8; y >= 1; y--) {
                if (c.isAir(vx, y, vz) && !c.isAir(vx - dir.getStepX(), y, vz - dir.getStepZ()))
                    c.set(vx, y, vz, Mat.vine(dir.getOpposite()));
            }
        }
    }
}
