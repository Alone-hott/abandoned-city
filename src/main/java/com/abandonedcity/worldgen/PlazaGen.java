package com.abandonedcity.worldgen;

import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import java.util.Random;

/** City-centre plaza with fountain and clock tower, or a smaller square with a monument / dry fountain / market. */
final class PlazaGen {
    private PlazaGen() {}

    static void generate(Canvas c, int x0, int z0, boolean center) {
        Random rng = new Random(c.seed);
        int L = Layout.LOT;
        Ground.pave(c, x0, z0, L, L, 0.35f);
        // decorative concentric pattern
        int cx = center ? x0 + 9 : x0 + L / 2, cz = z0 + L / 2;
        for (int x = x0; x < x0 + L; x++)
            for (int z = z0; z < z0 + L; z++) {
                if (!c.inChunk(x, z)) continue;
                double dist = Math.hypot(x - cx, z - cz);
                if (((int) dist) % 4 == 3 && c.rndW(x, 3, z, 1200) > 0.25f && c.get(x, -1, z).is(Blocks.GRASS_BLOCK) == false)
                    c.set(x, -1, z, Blocks.POLISHED_ANDESITE.defaultBlockState());
            }
        if (center) {
            fountain(c, cx, cz, 6, true);
            clockTower(c, x0 + 17, z0 + 9, rng);
        } else {
            switch (rng.nextInt(3)) {
                case 0 -> obelisk(c, cx, cz, rng);
                case 1 -> fountain(c, cx, cz, 5, false);
                default -> market(c, x0, z0, rng);
            }
        }
        // benches, lamps, trees on the edge
        for (int i = 0; i < 8; i++) {
            int x = x0 + 1 + rng.nextInt(L - 2), z = z0 + 1 + rng.nextInt(L - 2);
            if (Math.hypot(x - cx, z - cz) < 8) continue;
            if (center && x >= x0 + 15) continue;
            switch (rng.nextInt(4)) {
                case 0 -> Props.bench(c, x, z, rng.nextBoolean());
                case 1 -> Props.deadTree(c, x, z, 4 + rng.nextInt(3), i);
                case 2 -> Props.bush(c, x, z, i);
                default -> Props.rubblePile(c, x, z, 1, i);
            }
        }
    }

    private static BlockState brick(Canvas c, int x, int y, int z) {
        float r = c.rnd(x, y, z, 1210);
        return (r < 0.5f ? Blocks.STONE_BRICKS : r < 0.75f ? Blocks.CRACKED_STONE_BRICKS : Blocks.MOSSY_STONE_BRICKS)
                .defaultBlockState();
    }

    /** Round basin; wet = filled with water + lily pads, otherwise dry and overgrown. */
    private static void fountain(Canvas c, int cx, int cz, int r, boolean wet) {
        for (int dx = -r - 1; dx <= r + 1; dx++) {
            for (int dz = -r - 1; dz <= r + 1; dz++) {
                int x = cx + dx, z = cz + dz;
                if (!c.inChunk(x, z)) continue;
                double dist = Math.hypot(dx, dz);
                if (dist > r + 0.5) continue;
                if (dist > r - 1) { // rim
                    c.set(x, -1, z, Blocks.STONE_BRICKS.defaultBlockState());
                    c.set(x, 0, z, brick(c, x, 0, z));
                    if (!c.chance(x, 1, z, 1211, 0.35f)) c.set(x, 1, z, Mat.slab(Blocks.STONE_BRICK_SLAB, false));
                } else {
                    c.set(x, -1, z, wet ? Blocks.STONE.defaultBlockState() : Blocks.MOSSY_COBBLESTONE.defaultBlockState());
                    if (wet) {
                        c.set(x, 0, z, Mat.water());
                        if (c.chance(x, 2, z, 1212, 0.15f)) c.set(x, 1, z, Blocks.LILY_PAD.defaultBlockState());
                    } else {
                        c.set(x, -1, z, c.chance(x, 3, z, 1213, 0.5f) ? Blocks.GRASS_BLOCK.defaultBlockState()
                                : Blocks.MOSSY_COBBLESTONE.defaultBlockState());
                        Ground.plant(c, x, z, 5);
                    }
                }
            }
        }
        // tiered centre
        for (int dx = -2; dx <= 2; dx++)
            for (int dz = -2; dz <= 2; dz++) {
                double dist = Math.hypot(dx, dz);
                if (dist > 2.4) continue;
                c.set(cx + dx, 0, cz + dz, brick(c, cx + dx, 0, cz + dz));
                if (dist <= 1.5) c.set(cx + dx, 1, cz + dz, brick(c, cx + dx, 1, cz + dz));
            }
        int h = 3 + (c.chance(cx, 0, cz, 1214, 0.5f) ? 2 : 0);
        for (int y = 2; y < 2 + h; y++) c.set(cx, y, cz, y % 2 == 0 ? Blocks.CHISELED_STONE_BRICKS.defaultBlockState()
                : Blocks.STONE_BRICK_WALL.defaultBlockState());
        c.set(cx, 2 + h, cz, Mat.slab(Blocks.STONE_BRICK_SLAB, false));
        if (wet) { // dripping tier bowls
            for (Direction d : Mat.HORIZ) c.set(cx + d.getStepX(), 2, cz + d.getStepZ(), Mat.stairs(Blocks.STONE_BRICK_STAIRS, d, true));
        }
    }

    private static void obelisk(Canvas c, int cx, int cz, Random rng) {
        for (int dx = -2; dx <= 2; dx++)
            for (int dz = -2; dz <= 2; dz++) {
                c.set(cx + dx, 0, cz + dz, brick(c, cx + dx, 0, cz + dz));
                if (Math.abs(dx) <= 1 && Math.abs(dz) <= 1) c.set(cx + dx, 1, cz + dz, brick(c, cx + dx, 1, cz + dz));
            }
        int h = 8 + rng.nextInt(5);
        boolean broken = rng.nextBoolean();
        if (broken) h -= 4;
        for (int y = 2; y < 2 + h; y++) c.set(cx, y, cz, Mat.log(Blocks.QUARTZ_PILLAR, Direction.Axis.Y));
        if (!broken) c.set(cx, 2 + h, cz, Blocks.GOLD_BLOCK.defaultBlockState());
        else c.set(cx + 1, 1, cz + 2, Blocks.QUARTZ_PILLAR.defaultBlockState()); // fallen chunk
        // flower beds with dead plants
        for (int dx = -4; dx <= 4; dx++)
            for (int dz = -4; dz <= 4; dz++) {
                double d = Math.hypot(dx, dz);
                if (d > 3.3 && d < 4.5) {
                    c.set(cx + dx, -1, cz + dz, Blocks.DIRT.defaultBlockState());
                    c.set(cx + dx, 0, cz + dz, c.chance(cx + dx, 0, cz + dz, 1220, 0.6f) ? Blocks.DEAD_BUSH.defaultBlockState()
                            : Blocks.POPPY.defaultBlockState());
                }
            }
    }

    private static void market(Canvas c, int x0, int z0, Random rng) {
        for (int s = 0; s < 3; s++) {
            int sx = x0 + 3 + s * 6, sz = z0 + 9;
            for (int dx = 0; dx < 4; dx++) {
                if (!c.chance(sx + dx, 0, sz, 1230, 0.2f)) c.set(sx + dx, 0, sz, Blocks.SPRUCE_PLANKS.defaultBlockState());
                if (c.chance(sx + dx, 1, sz, 1231, 0.5f)) c.set(sx + dx, 1, sz, Blocks.BARREL.defaultBlockState());
            }
            for (int y = 0; y < 3; y++) {
                c.set(sx, y, sz + 2, Blocks.OAK_FENCE.defaultBlockState());
                c.set(sx + 3, y, sz + 2, Blocks.OAK_FENCE.defaultBlockState());
                if (y < 2) {
                    c.set(sx, y, sz - 1, Blocks.OAK_FENCE.defaultBlockState());
                    c.set(sx + 3, y, sz - 1, Blocks.OAK_FENCE.defaultBlockState());
                }
            }
            for (int dx = 0; dx < 4; dx++)
                for (int dz = -1; dz <= 2; dz++) {
                    if (c.chance(sx + dx, 3, sz + dz, 1232, 0.35f)) continue; // torn canopy
                    c.set(sx + dx, 3, sz + dz, (s % 2 == 0 ? Blocks.RED_WOOL : Blocks.WHITE_WOOL).defaultBlockState());
                }
        }
    }

    private static void clockTower(Canvas c, int x, int z, Random rng) {
        int base = 4, shaft = 18;
        int top = shaft + 6;
        // plinth
        for (int dx = -1; dx <= base; dx++)
            for (int dz = -1; dz <= base; dz++) {
                c.set(x + dx, 0, z + dz, brick(c, x + dx, 0, z + dz));
            }
        for (int y = 1; y <= shaft; y++) {
            for (int dx = 0; dx < base; dx++)
                for (int dz = 0; dz < base; dz++) {
                    boolean corner = (dx == 0 || dx == base - 1) && (dz == 0 || dz == base - 1);
                    boolean hollow = (dx == 1 || dx == 2) && (dz == 1 || dz == 2);
                    if (hollow) continue;
                    float r = c.rnd(x + dx, y, z + dz, 1240);
                    if (!corner && y % 6 == 3 && (dx == 1 || dx == 2 || dz == 1 || dz == 2)) {
                        c.set(x + dx, y, z + dz, Blocks.IRON_BARS.defaultBlockState()); // arrow slits
                        continue;
                    }
                    if (r < 0.04f && y > 2) continue; // holes
                    c.set(x + dx, y, z + dz, corner ? Blocks.CHISELED_STONE_BRICKS.defaultBlockState() : brick(c, x + dx, y, z + dz));
                }
        }
        // clock stage (wider)
        for (int y = shaft + 1; y <= shaft + 5; y++) {
            for (int dx = -1; dx <= base; dx++)
                for (int dz = -1; dz <= base; dz++) {
                    boolean edge = dx == -1 || dx == base || dz == -1 || dz == base;
                    if (y == shaft + 1) {
                        c.set(x + dx, y, z + dz, Mat.slab(Blocks.STONE_BRICK_SLAB, false));
                        continue;
                    }
                    if (!edge && !(dx >= 0 && dx < base && dz >= 0 && dz < base)) continue;
                    boolean inner = dx >= 0 && dx < base && dz >= 0 && dz < base;
                    if (inner && !edge && (dx == 1 || dx == 2) && (dz == 1 || dz == 2)) continue;
                    if (edge && (dx == -1 || dx == base) && (dz == -1 || dz == base)) {
                        c.set(x + dx, y, z + dz, Blocks.CHISELED_STONE_BRICKS.defaultBlockState());
                        continue;
                    }
                    if (inner) c.set(x + dx, y, z + dz, brick(c, x + dx, y, z + dz));
                    // clock faces on the four sides
                    if (edge) {
                        boolean face = y >= shaft + 2 && y <= shaft + 4;
                        int along = (dx == -1 || dx == base) ? dz : dx;
                        if (face && along >= 1 && along <= 2) {
                            boolean hand = (y == shaft + 3) || (along == 1 && y == shaft + 4);
                            c.set(x + dx, y, z + dz, hand ? Blocks.BLACK_CONCRETE.defaultBlockState() : Blocks.QUARTZ_BLOCK.defaultBlockState());
                        } else {
                            c.set(x + dx, y, z + dz, brick(c, x + dx, y, z + dz));
                        }
                    }
                }
        }
        // pyramid roof (partly collapsed)
        int rl = 0;
        for (int layer = 0; layer < 3; layer++) {
            int inset = layer;
            for (int dx = -1 + inset; dx <= base - inset; dx++)
                for (int dz = -1 + inset; dz <= base - inset; dz++) {
                    boolean edge = dx == -1 + inset || dx == base - inset || dz == -1 + inset || dz == base - inset;
                    if (!edge) continue;
                    if (c.chance(x + dx, top + layer, z + dz, 1241, 0.15f)) continue;
                    Direction f = dx == -1 + inset ? Direction.EAST : dx == base - inset ? Direction.WEST : dz == -1 + inset ? Direction.SOUTH : Direction.NORTH;
                    c.set(x + dx, shaft + 6 + layer, z + dz, Mat.stairs(Blocks.STONE_BRICK_STAIRS, f, false));
                }
            rl = layer;
        }
        if (rng.nextInt(10) < 6) {
            for (int y = shaft + 9; y < shaft + 13; y++) c.set(x + 1, y, z + 1, Blocks.IRON_BARS.defaultBlockState());
        }
        // vines
        for (int i = 0; i < 14; i++) {
            Direction d = Mat.HORIZ[i % 4];
            int vx = x + (d.getStepX() == 0 ? (i / 4) % base : (d.getStepX() > 0 ? base : -1));
            int vz = z + (d.getStepZ() == 0 ? (i / 4) % base : (d.getStepZ() > 0 ? base : -1));
            int vy = shaft - (i % 5) * 2;
            for (int k = 0; k < 6; k++) c.setIfAir(vx, vy - k, vz, Mat.vine(d.getOpposite()));
        }
    }
}
