package com.abandonedcity.worldgen;

import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import java.util.Random;

/** Suburban house with a gable roof, yard, fence, driveway and rotting interior. */
final class HouseGen {
    private HouseGen() {}

    private static final Block[][] STYLES = {
            // wall, wallB (decay), post, roof stairs, floor
            {Blocks.OAK_PLANKS, Blocks.SPRUCE_PLANKS, Blocks.OAK_LOG, Blocks.DARK_OAK_STAIRS, Blocks.SPRUCE_PLANKS},
            {Blocks.WHITE_TERRACOTTA, Blocks.LIGHT_GRAY_TERRACOTTA, Blocks.STONE_BRICKS, Blocks.BRICK_STAIRS, Blocks.OAK_PLANKS},
            {Blocks.COBBLESTONE, Blocks.MOSSY_COBBLESTONE, Blocks.SPRUCE_LOG, Blocks.STONE_BRICK_STAIRS, Blocks.SPRUCE_PLANKS},
            {Blocks.BRICKS, Blocks.COBBLESTONE, Blocks.STONE_BRICKS, Blocks.DEEPSLATE_TILE_STAIRS, Blocks.DARK_OAK_PLANKS},
    };

    static void generate(Canvas c, int x0, int z0) {
        Random rng = new Random(c.seed);
        int w = 10 + rng.nextInt(4), d = 8 + rng.nextInt(3);
        int floors = 1 + rng.nextInt(2);
        int H = floors * 4;
        int bx = x0 + 2 + rng.nextInt(Math.max(1, Layout.LOT - w - 3));
        int bz = z0 + 5 + rng.nextInt(2);
        Block[] st = STYLES[rng.nextInt(STYLES.length)];

        Ground.grass(c, x0, z0, Layout.LOT, Layout.LOT, 0.45f);
        // collapse zone
        int hx = rng.nextInt(w), hy = 2 + rng.nextInt(H + 3), hz = rng.nextInt(d), hr = 2 + rng.nextInt(3);
        boolean damaged = rng.nextInt(10) < 6;

        for (int x = -1; x <= w; x++) {
            for (int z = -1; z <= d; z++) {
                int wx = bx + x, wz = bz + z;
                if (!c.inChunk(wx, wz)) continue;
                boolean inside = x >= 0 && x < w && z >= 0 && z < d;
                // ---- roof (with 1-block eaves) ----
                int k = Math.min(z, d - 1 - z);
                int roofY = H + 1 + k;
                if (k >= -1 && x >= -1 && x <= w) {
                    boolean gone = (c.noise(wx, wz, 5f, 31) > 0.74f) || c.chance(x, roofY, z, 1000, 0.07f)
                            || (damaged && near(x, roofY, z, hx, hy + 2, hz, hr + 2));
                    if (!gone) {
                        Direction f = z < d / 2 ? Direction.SOUTH : Direction.NORTH;
                        if (d % 2 == 1 && z == d / 2) c.set(wx, roofY, wz, Mat.slab(slabOf(st[3]), false));
                        else c.set(wx, roofY, wz, Mat.stairs(st[3], f, false));
                    }
                    // gable end walls under the roof
                    if (inside && (x == 0 || x == w - 1)) {
                        for (int y = H + 1; y < roofY; y++)
                            if (!c.chance(x, y, z, 1001, 0.1f)) c.set(wx, y, wz, st[0].defaultBlockState());
                    }
                }
                if (!inside) continue;

                // ---- floor, walls ----
                float rf = c.rnd(x, 0, z, 1002);
                c.set(wx, -1, wz, Blocks.COBBLESTONE.defaultBlockState());
                if (rf > 0.08f) c.set(wx, 0, wz, (rf < 0.25f ? Blocks.COARSE_DIRT : st[4]).defaultBlockState());
                else c.set(wx, 0, wz, Blocks.GRASS_BLOCK.defaultBlockState());

                boolean perim = x == 0 || x == w - 1 || z == 0 || z == d - 1;
                boolean corner = (x == 0 || x == w - 1) && (z == 0 || z == d - 1);
                for (int y = 1; y <= H; y++) {
                    if (damaged && near(x, y, z, hx, hy, hz, hr)) continue;
                    int ly = (y - 1) % 4 + 1; // 1..4 within storey
                    if (y == H && !perim) { // ceiling / attic floor
                        if (!c.chance(x, y, z, 1003, 0.12f)) c.set(wx, y, wz, st[4].defaultBlockState());
                        continue;
                    }
                    if (floors == 2 && y == 4 && !perim) { // middle floor, ladder hole at (2,1)
                        if (!(x == 2 && z == 1) && !c.chance(x, y, z, 1004, 0.10f)) c.set(wx, y, wz, st[4].defaultBlockState());
                        continue;
                    }
                    if (!perim) continue;
                    int along = (x == 0 || x == w - 1) ? z : x;
                    float r = c.rnd(x, y, z, 1005);
                    if (corner) {
                        c.set(wx, y, wz, Mat.log(st[2], Direction.Axis.Y));
                    } else if (z == 0 && Math.abs(x - w / 2) <= 0 && y <= 2) {
                        if (r < 0.5f) c.set(wx, y, wz, Mat.door(Blocks.OAK_DOOR, Direction.NORTH, y == 2, true));
                    } else if ((ly == 2 || ly == 3) && along % 3 == 1) {
                        boolean alongX = z == 0 || z == d - 1;
                        if (r < 0.30f) c.set(wx, y, wz, Mat.thin(Blocks.GLASS_PANE, alongX));
                        else if (r < 0.40f) c.set(wx, y, wz, Blocks.SPRUCE_TRAPDOOR.defaultBlockState());
                    } else if (r < 0.62f) c.set(wx, y, wz, st[0].defaultBlockState());
                    else if (r < 0.82f) c.set(wx, y, wz, st[1].defaultBlockState());
                    else if (r < 0.92f) c.set(wx, y, wz, Blocks.MOSSY_COBBLESTONE.defaultBlockState());
                    // else: hole in the wall
                }
                // ladder to the upper floor
                if (floors == 2 && x == 2 && z == 1)
                    for (int y = 1; y <= 4; y++) c.set(wx, y, wz, Mat.ladder(Direction.SOUTH));
            }
        }
        furnish(c, bx, bz, w, d, floors, rng);

        // chimney
        int cxm = bx + w - 3, czm = bz + 2;
        for (int y = 1; y < H + 6; y++) {
            if (y > H + 3 && c.chance(cxm, y, czm, 1006, 0.3f)) break;
            c.set(cxm, y, czm, Blocks.BRICKS.defaultBlockState());
        }
        // porch
        for (int x = w / 2 - 2; x <= w / 2 + 2; x++)
            for (int z = -2; z <= -1; z++)
                c.set(bx + x, 0, bz + z, c.chance(x, 0, z, 1007, 0.2f) ? Blocks.MOSSY_COBBLESTONE.defaultBlockState()
                        : Blocks.COBBLESTONE.defaultBlockState());
        Ground.path(c, bx + w / 2, z0, 0, 1, bz - 2 - z0 + 1);
        yard(c, x0, z0, bx, bz, w, d, rng);
    }

    private static boolean near(int x, int y, int z, int cx, int cy, int cz, int r) {
        int dx = x - cx, dy = y - cy, dz = z - cz;
        return dx * dx + dy * dy * 1.4 + dz * dz < r * r;
    }

    private static Block slabOf(Block stairs) {
        if (stairs == Blocks.DARK_OAK_STAIRS) return Blocks.DARK_OAK_SLAB;
        if (stairs == Blocks.BRICK_STAIRS) return Blocks.BRICK_SLAB;
        if (stairs == Blocks.DEEPSLATE_TILE_STAIRS) return Blocks.DEEPSLATE_TILE_SLAB;
        return Blocks.STONE_BRICK_SLAB;
    }

    private static void furnish(Canvas c, int bx, int bz, int w, int d, int floors, Random rng) {
        // ground floor: table, chairs, kitchen, bookshelf, bed upstairs
        int tx = bx + w / 2 + 1, tz = bz + d / 2;
        c.set(tx, 1, tz, Blocks.OAK_FENCE.defaultBlockState());
        c.set(tx, 2, tz, Blocks.OAK_PRESSURE_PLATE.defaultBlockState());
        c.set(tx - 1, 1, tz, Mat.stairs(Blocks.OAK_STAIRS, Direction.EAST, false));
        c.set(tx + 1, 1, tz, Mat.stairs(Blocks.OAK_STAIRS, Direction.WEST, false));
        for (int x = bx + w - 4; x <= bx + w - 2; x++) c.set(x, 1, bz + d - 2, Mat.slab(Blocks.SMOOTH_STONE_SLAB, false));
        c.set(bx + w - 3, 1, bz + d - 2, Mat.facing(Blocks.FURNACE, Direction.NORTH));
        c.set(bx + w - 2, 1, bz + d - 2, Blocks.CAULDRON.defaultBlockState());
        for (int y = 1; y <= 2; y++) c.set(bx + 1, y, bz + d - 2, Blocks.BOOKSHELF.defaultBlockState());
        c.set(bx + 3, 1, bz + d - 2, Blocks.BARREL.defaultBlockState());
        if (floors == 2) {
            Block bed = Mat.BEDS[rng.nextInt(Mat.BEDS.length)];
            c.set(bx + w - 3, 5, bz + 2, Mat.bed(bed, Direction.SOUTH, false));
            c.set(bx + w - 3, 5, bz + 3, Mat.bed(bed, Direction.SOUTH, true));
            c.set(bx + 4, 5, bz + d - 2, Blocks.CRAFTING_TABLE.defaultBlockState());
        }
        // cobwebs and rubble
        for (int x = bx + 1; x < bx + w - 1; x++)
            for (int z = bz + 1; z < bz + d - 1; z++) {
                float r = c.rnd(x, 1, z, 1010);
                if (r < 0.05f) c.setIfAir(x, 3, z, Blocks.COBWEB.defaultBlockState());
                else if (r > 0.96f) c.setIfAir(x, 1, z, Mat.rubble(c.rnd(x, 2, z, 1011)));
                else if (r > 0.92f) c.setIfAir(x, 1, z, Blocks.MOSS_CARPET.defaultBlockState());
            }
    }

    private static void yard(Canvas c, int x0, int z0, int bx, int bz, int w, int d, Random rng) {
        // picket fence around the lot with gaps
        for (int i = 0; i < Layout.LOT; i++) {
            int[][] spots = {{x0 + i, z0}, {x0 + i, z0 + Layout.LOT - 1}, {x0, z0 + i}, {x0 + Layout.LOT - 1, z0 + i}};
            for (int s = 0; s < 4; s++) {
                int fx = spots[s][0], fz = spots[s][1];
                boolean gate = (s == 0 && Math.abs(fx - (bx + w / 2)) <= 1);
                if (gate || c.chance(fx, 0, fz, 1020 + s, 0.35f)) continue;
                c.set(fx, 0, fz, Mat.thin(Blocks.OAK_FENCE, s < 2));
                if (c.chance(fx, 1, fz, 1030, 0.15f)) c.set(fx, 1, fz, Blocks.OAK_FENCE.defaultBlockState());
            }
        }
        // driveway with a car
        int dx = bx + w + 1;
        if (dx + 3 < x0 + Layout.LOT && c.chance(bx, 0, bz, 1040, 0.6f)) {
            for (int x = dx; x < dx + 3; x++)
                for (int z = bz; z < bz + 8; z++)
                    c.set(x, -1, z, c.chance(x, 0, z, 1041, 0.15f) ? Blocks.GRAVEL.defaultBlockState()
                            : Blocks.GRAY_CONCRETE.defaultBlockState());
            if (c.chance(bx, 1, bz, 1042, 0.7f))
                Props.car(c, dx, bz + 1, false, rng.nextInt(10), 1043);
        }
        // trees and bushes
        for (int i = 0; i < 6; i++) {
            int x = x0 + 1 + rng.nextInt(Layout.LOT - 2), z = z0 + 1 + rng.nextInt(Layout.LOT - 2);
            if (x >= bx - 2 && x <= bx + w + 1 && z >= bz - 2 && z <= bz + d + 1) continue;
            if (x >= dx - 1 && x <= dx + 3 && z >= bz && z <= bz + 8) continue;
            if (Math.abs(x - (bx + w / 2)) <= 1 && z < bz) continue;
            int k = rng.nextInt(4);
            if (k == 0) Props.oakTree(c, x, z, 5 + rng.nextInt(3), i);
            else if (k == 1) Props.deadTree(c, x, z, 4 + rng.nextInt(4), i);
            else Props.bush(c, x, z, i);
        }
    }
}
