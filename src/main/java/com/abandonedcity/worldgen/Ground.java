package com.abandonedcity.worldgen;

import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/** Lot-level ground: cracked pavement, overgrown grass, dirt, weeds. Surface is y = -1. */
final class Ground {
    private Ground() {}

    static BlockState pavement(float r) {
        if (r < 0.40f) return Blocks.STONE_BRICKS.defaultBlockState();
        if (r < 0.65f) return Blocks.CRACKED_STONE_BRICKS.defaultBlockState();
        if (r < 0.80f) return Blocks.MOSSY_STONE_BRICKS.defaultBlockState();
        if (r < 0.90f) return Blocks.ANDESITE.defaultBlockState();
        return Blocks.COBBLESTONE.defaultBlockState();
    }

    static void plant(Canvas c, int x, int z, int salt) {
        float r = c.rnd(x, 0, z, 600 + salt);
        if (r < 0.50f) c.set(x, 0, z, Blocks.GRASS.defaultBlockState());
        else if (r < 0.58f) c.set(x, 0, z, Blocks.FERN.defaultBlockState());
        else if (r < 0.62f) c.set(x, 0, z, Blocks.DEAD_BUSH.defaultBlockState());
        else if (r < 0.66f) c.set(x, 0, z, Blocks.DANDELION.defaultBlockState());
        else if (r < 0.68f) c.set(x, 0, z, Blocks.POPPY.defaultBlockState());
        else if (r < 0.70f) c.set(x, 0, z, Blocks.TALL_GRASS.defaultBlockState());
    }

    /** Pavement that is progressively overgrown. overgrowth 0..1 */
    static void pave(Canvas c, int x0, int z0, int w, int d, float overgrowth) {
        for (int x = x0; x < x0 + w; x++) {
            for (int z = z0; z < z0 + d; z++) {
                if (!c.inChunk(x, z)) continue;
                float n = c.noise(x, z, 5f, 9);
                float r = c.rndW(x, 6, z, 8);
                if (n + r * 0.25f > 1.05f - overgrowth * 0.55f) {
                    c.set(x, -1, z, r < 0.1f ? Blocks.COARSE_DIRT.defaultBlockState() : Blocks.GRASS_BLOCK.defaultBlockState());
                    plant(c, x, z, 1);
                } else {
                    c.set(x, -1, z, pavement(r));
                    if (r > 0.97f) plant(c, x, z, 2);
                }
            }
        }
    }

    static void grass(Canvas c, int x0, int z0, int w, int d, float plantDensity) {
        for (int x = x0; x < x0 + w; x++) {
            for (int z = z0; z < z0 + d; z++) {
                if (!c.inChunk(x, z)) continue;
                float r = c.rndW(x, 7, z, 12);
                c.set(x, -1, z, r < 0.07f ? Blocks.COARSE_DIRT.defaultBlockState()
                        : r < 0.11f ? Blocks.PODZOL.defaultBlockState() : Blocks.GRASS_BLOCK.defaultBlockState());
                if (c.rndW(x, 8, z, 13) < plantDensity) plant(c, x, z, 3);
            }
        }
    }

    /** Stone path from (x,z) toward lot edge in direction dx/dz for len blocks, 2 wide. */
    static void path(Canvas c, int x, int z, int dx, int dz, int len) {
        for (int i = 0; i < len; i++) {
            for (int s = 0; s < 2; s++) {
                int px = x + dx * i + (dz != 0 ? s : 0);
                int pz = z + dz * i + (dx != 0 ? s : 0);
                if (c.chance(px, 0, pz, 14, 0.12f)) continue;
                c.set(px, -1, pz, c.chance(px, 1, pz, 15, 0.5f) ? Blocks.DIRT_PATH.defaultBlockState()
                        : Blocks.COBBLESTONE.defaultBlockState());
                c.set(px, 0, pz, Mat.AIR);
            }
        }
    }
}
