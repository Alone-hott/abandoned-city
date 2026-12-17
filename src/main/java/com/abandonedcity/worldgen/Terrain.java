package com.abandonedcity.worldgen;

import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/** Flattens terrain under the city and blends it into the surroundings. */
final class Terrain {
    private Terrain() {}

    private static boolean isGround(BlockState st) {
        return !st.isAir() && st.getFluidState().isEmpty() && !st.canBeReplaced()
                && !st.is(BlockTags.LEAVES) && !st.is(BlockTags.LOGS);
    }

    /** Level the footprint at y = -1 (surface) and clear everything above. */
    static void prepare(Canvas c, int w, int d, int top) {
        BlockState dirt = Blocks.DIRT.defaultBlockState();
        BlockState stone = Blocks.STONE.defaultBlockState();
        BlockState grass = Blocks.GRASS_BLOCK.defaultBlockState();
        for (int x = 0; x < w; x++) {
            for (int z = 0; z < d; z++) {
                if (!c.inChunk(x, z)) continue;
                // support below
                for (int y = -1; y >= -38; y--) {
                    if (isGround(c.get(x, y, z))) break;
                    c.set(x, y, z, y > -4 ? dirt : stone);
                }
                // clear above
                for (int y = 0; y <= top; y++) {
                    if (!c.get(x, y, z).isAir()) c.set(x, y, z, Mat.AIR);
                }
                c.set(x, -1, z, grass);
            }
        }
    }

    /** Smooth slope between the flattened city and natural terrain. */
    static void skirt(Canvas c, int w, int d, int cityRelX, int cityRelZ, int top) {
        BlockState dirt = Blocks.DIRT.defaultBlockState();
        BlockState stone = Blocks.STONE.defaultBlockState();
        BlockState grass = Blocks.GRASS_BLOCK.defaultBlockState();
        for (int x = 0; x < w; x++) {
            for (int z = 0; z < d; z++) {
                if (!c.inChunk(x, z)) continue;
                int rx = x - cityRelX;
                int rz = z - cityRelZ;
                int dx = rx < 0 ? -rx : (rx >= Layout.CITY ? rx - Layout.CITY + 1 : 0);
                int dz = rz < 0 ? -rz : (rz >= Layout.CITY ? rz - Layout.CITY + 1 : 0);
                int t = Math.max(dx, dz); // 1..SKIRT
                if (t <= 0) continue;
                // natural surface
                int natural = -39;
                for (int y = top; y >= -38; y--) {
                    if (isGround(c.get(x, y, z))) {
                        natural = y;
                        break;
                    }
                }
                float k = Math.min(1f, (t - 1) / (float) Layout.SKIRT);
                int target = Math.round(-1 + (natural + 1) * k); // surface block height
                if (target > natural) {
                    for (int y = natural + 1; y < target; y++) c.set(x, y, z, y > target - 4 ? dirt : stone);
                }
                for (int y = target + 1; y <= top; y++) {
                    if (!c.get(x, y, z).isAir()) c.set(x, y, z, Mat.AIR);
                }
                c.set(x, target, z, grass);
                // roughen the rim
                if (t <= 3 && c.chance(x, 0, z, 11, 0.25f)) {
                    c.set(x, target, z, Blocks.COARSE_DIRT.defaultBlockState());
                }
            }
        }
    }
}
