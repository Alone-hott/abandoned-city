package com.abandonedcity.worldgen;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

/**
 * Chunk-safe drawing surface. All coordinates are local to the piece origin (ox, oy, oz).
 * Every write is clipped to the chunk currently being generated, and all randomness is a pure
 * function of position, so a piece renders identically no matter in which chunk order it is drawn.
 */
public final class Canvas {
    public final WorldGenLevel level;
    public final BoundingBox box;
    public final int ox, oy, oz;
    public final long seed;      // per piece
    public final long citySeed;  // shared by the entire city
    private final BlockPos.MutableBlockPos mp = new BlockPos.MutableBlockPos();

    public Canvas(WorldGenLevel level, BoundingBox box, int ox, int oy, int oz, long seed, long citySeed) {
        this.level = level;
        this.box = box;
        this.ox = ox;
        this.oy = oy;
        this.oz = oz;
        this.seed = seed;
        this.citySeed = citySeed;
    }

    // ---------------------------------------------------------------- clipping / access

    public boolean inChunk(int x, int z) {
        int wx = ox + x, wz = oz + z;
        return wx >= box.minX() && wx <= box.maxX() && wz >= box.minZ() && wz <= box.maxZ();
    }

    public boolean inBox(int x, int y, int z) {
        return box.isInside(ox + x, oy + y, oz + z);
    }

    public void set(int x, int y, int z, BlockState s) {
        if (s == null || !inBox(x, y, z)) return;
        mp.set(ox + x, oy + y, oz + z);
        level.setBlock(mp, s, 2);
    }

    public BlockState get(int x, int y, int z) {
        if (!inBox(x, y, z)) return Blocks.AIR.defaultBlockState();
        mp.set(ox + x, oy + y, oz + z);
        return level.getBlockState(mp);
    }

    public boolean isAir(int x, int y, int z) {
        return get(x, y, z).isAir();
    }

    /** Place only where there is currently air (never overwrites anything). */
    public void setIfAir(int x, int y, int z, BlockState s) {
        if (isAir(x, y, z)) set(x, y, z, s);
    }

    public void fill(int x1, int y1, int z1, int x2, int y2, int z2, BlockState s) {
        int loX = Math.max(Math.min(x1, x2), box.minX() - ox);
        int hiX = Math.min(Math.max(x1, x2), box.maxX() - ox);
        int loY = Math.max(Math.min(y1, y2), box.minY() - oy);
        int hiY = Math.min(Math.max(y1, y2), box.maxY() - oy);
        int loZ = Math.max(Math.min(z1, z2), box.minZ() - oz);
        int hiZ = Math.min(Math.max(z1, z2), box.maxZ() - oz);
        for (int x = loX; x <= hiX; x++)
            for (int z = loZ; z <= hiZ; z++)
                for (int y = loY; y <= hiY; y++) {
                    mp.set(ox + x, oy + y, oz + z);
                    level.setBlock(mp, s, 2);
                }
    }

    /** Hollow rectangular shell (walls, floor and ceiling) */
    public void shell(int x1, int y1, int z1, int x2, int y2, int z2, BlockState s) {
        fill(x1, y1, z1, x2, y1, z2, s);
        fill(x1, y2, z1, x2, y2, z2, s);
        fill(x1, y1, z1, x1, y2, z2, s);
        fill(x2, y1, z1, x2, y2, z2, s);
        fill(x1, y1, z1, x2, y2, z1, s);
        fill(x1, y1, z2, x2, y2, z2, s);
    }

    // ---------------------------------------------------------------- randomness

    public static long mix(long a) {
        a ^= a >>> 33;
        a *= 0xff51afd7ed558ccdL;
        a ^= a >>> 33;
        a *= 0xc4ceb9fe1a85ec53L;
        a ^= a >>> 33;
        return a;
    }

    private static float hash(long seed, int x, int y, int z, int salt) {
        long h = seed ^ (x * 341873128712L) ^ (y * 132897987541L) ^ (z * 42317861L) ^ (salt * 0x9E3779B97F4A7C15L);
        return (mix(h) >>> 40) / (float) (1 << 24);
    }

    /** Random 0..1 bound to a local position of this piece. */
    public float rnd(int x, int y, int z, int salt) {
        return hash(seed, x, y, z, salt);
    }

    public boolean chance(int x, int y, int z, int salt, float p) {
        return hash(seed, x, y, z, salt) < p;
    }

    /** Random 0..1 bound to a WORLD position, identical between neighbouring pieces. */
    public float rndW(int x, int y, int z, int salt) {
        return hash(citySeed, ox + x, y, oz + z, salt);
    }

    /** Smooth value-noise in world space, continuous across pieces. Returns 0..1. */
    public float noise(int x, int z, float scale, int salt) {
        float fx = (ox + x) / scale, fz = (oz + z) / scale;
        int ix = (int) Math.floor(fx), iz = (int) Math.floor(fz);
        float tx = fx - ix, tz = fz - iz;
        tx = tx * tx * (3 - 2 * tx);
        tz = tz * tz * (3 - 2 * tz);
        float a = hash(citySeed, ix, 0, iz, salt);
        float b = hash(citySeed, ix + 1, 0, iz, salt);
        float c = hash(citySeed, ix, 0, iz + 1, salt);
        float d = hash(citySeed, ix + 1, 0, iz + 1, salt);
        float top = a + (b - a) * tx;
        float bot = c + (d - c) * tx;
        return top + (bot - top) * tz;
    }
}
