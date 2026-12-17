package com.abandonedcity.worldgen;

import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import java.util.Random;

/** Cracked surface parking lot with faded stall lines, abandoned cars, a guard booth and a barrier. */
final class ParkingGen {
    private ParkingGen() {}

    static void generate(Canvas c, int x0, int z0) {
        Random rng = new Random(c.seed);
        int L = Layout.LOT;

        for (int x = x0; x < x0 + L; x++)
            for (int z = z0; z < z0 + L; z++) {
                if (!c.inChunk(x, z)) continue;
                float r = c.rndW(x, 0, z, 1300);
                float n = c.noise(x, z, 6f, 1301);
                BlockState s;
                if (n > 0.78f && r < 0.5f) s = Blocks.COARSE_DIRT.defaultBlockState();
                else if (r < 0.04f) s = Blocks.GRASS_BLOCK.defaultBlockState();
                else if (r < 0.28f) s = Blocks.GRAY_CONCRETE.defaultBlockState();
                else s = Blocks.BLACK_CONCRETE.defaultBlockState();
                c.set(x, -1, z, s);
                if (s.is(Blocks.GRASS_BLOCK) || s.is(Blocks.COARSE_DIRT)) Ground.plant(c, x, z, 7);
            }

        // stall rows: z-offsets of the 5-long stalls
        int[] rows = {1, 8, 13};
        for (int row : rows) {
            for (int k = 0; k <= 5; k++) { // divider lines
                int lx = x0 + k * 4 + 0;
                for (int dz = 0; dz < 5; dz++) {
                    int lz = z0 + row + dz;
                    if (lx < x0 + L && c.rndW(lx, 1, lz, 1302) > 0.3f) c.set(lx, -1, lz, Blocks.WHITE_CONCRETE.defaultBlockState());
                }
            }
            for (int k = 0; k < 5; k++) {
                if (rng.nextInt(100) < 52) {
                    int cx = x0 + k * 4 + 1;
                    int cz = z0 + row;
                    int jitter = rng.nextInt(3) - 1;
                    Props.car(c, cx, cz + (rng.nextInt(4) == 0 ? jitter : 0), false, rng.nextInt(10), 1303 + k);
                }
            }
        }
        // guard booth and barrier at the west entrance
        int bx = x0 + 18, bz = z0 + 6;
        for (int dx = 0; dx < 3; dx++)
            for (int dz = 0; dz < 3; dz++) {
                c.set(bx + dx, -1, bz + dz, Blocks.STONE_BRICKS.defaultBlockState());
                boolean edge = dx == 0 || dz == 0 || dx == 2 || dz == 2;
                if (edge) {
                    for (int y = 0; y < 3; y++) {
                        float r = c.rnd(bx + dx, y, bz + dz, 1304);
                        if (y == 1 && r < 0.5f) c.set(bx + dx, y, bz + dz, Blocks.GLASS.defaultBlockState());
                        else if (r < 0.85f) c.set(bx + dx, y, bz + dz, Blocks.LIGHT_GRAY_CONCRETE.defaultBlockState());
                    }
                }
                c.set(bx + dx, 3, bz + dz, Mat.slab(Blocks.SMOOTH_STONE_SLAB, false));
            }
        c.set(bx + 1, 0, bz + 1, Blocks.AIR.defaultBlockState());
        for (int i = 0; i < 4; i++) {
            if (c.chance(bx - 1 - i, 0, bz, 1305, 0.2f)) continue;
            c.set(bx - 1 - i, 1, bz + 1, i % 2 == 0 ? Blocks.RED_CONCRETE.defaultBlockState() : Blocks.WHITE_CONCRETE.defaultBlockState());
        }
        c.set(bx - 1, 0, bz + 1, Blocks.POLISHED_BLACKSTONE_WALL.defaultBlockState());

        // lamps and rubble
        for (int i = 0; i < 4; i++) {
            Props.lamp(c, x0 + 5 + (i % 2) * 11, z0 + 5 + (i / 2) * 11, false, 1306 + i);
        }
        for (int i = 0; i < 3; i++)
            Props.rubblePile(c, x0 + 2 + rng.nextInt(L - 4), z0 + 6 + rng.nextInt(2), 1, 1307 + i);
    }
}
