package com.abandonedcity.worldgen;

import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/** Small reusable street props. Every method is deterministic per position. */
final class Props {
    private Props() {}

    // ------------------------------------------------------------------ street lamps / lights

    /** alongX: the road this lamp stands next to runs along X (so the arm points along Z). */
    static void lamp(Canvas c, int x, int z, boolean alongX, int salt) {
        int dx = 0, dz = 0;
        if (alongX) dz = z >= Layout.ROAD / 2 ? -1 : 1;
        else dx = x >= Layout.ROAD / 2 ? -1 : 1;
        BlockState pole = Blocks.POLISHED_BLACKSTONE_WALL.defaultBlockState();
        float r = c.rnd(x, 0, z, salt);
        if (r < 0.20f) { // knocked over: only a stump remains
            c.set(x, 0, z, pole);
            if (r < 0.10f) c.set(x, 1, z, pole);
            return;
        }
        int h = 4 + (r < 0.6f ? 0 : 1);
        for (int y = 0; y < h; y++) c.set(x, y, z, pole);
        c.set(x, 0, z, Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState());
        c.set(x + dx, h, z + dz, Mat.slab(Blocks.POLISHED_BLACKSTONE_SLAB, false));
        c.set(x, h, z, Mat.slab(Blocks.POLISHED_BLACKSTONE_SLAB, false));
        if (r > 0.5f) c.set(x + dx, h - 1, z + dz, Mat.hangingLantern());
    }

    static void trafficLight(Canvas c, int x, int z, int salt) {
        float r = c.rnd(x, 0, z, 200 + salt);
        BlockState pole = Blocks.POLISHED_BLACKSTONE_WALL.defaultBlockState();
        if (r < 0.2f) return;
        for (int y = 0; y < 4; y++) c.set(x, y, z, pole);
        if (r < 0.35f) return;
        c.set(x, 4, z, Blocks.GRAY_CONCRETE.defaultBlockState());
        c.set(x, 5, z, Blocks.BLACK_CONCRETE.defaultBlockState());
        c.set(x, 6, z, Blocks.BLACK_CONCRETE.defaultBlockState());
        float g = c.rnd(x, 1, z, 210 + salt);
        c.set(x, 7, z, (g < 0.34f ? Blocks.RED_TERRACOTTA : g < 0.67f ? Blocks.YELLOW_TERRACOTTA : Blocks.GREEN_TERRACOTTA).defaultBlockState());
    }

    static void hydrant(Canvas c, int x, int z) {
        c.set(x, 0, z, Blocks.RED_CONCRETE.defaultBlockState());
        c.set(x, 1, z, Blocks.RED_TERRACOTTA.defaultBlockState());
        c.set(x, 2, z, Mat.slab(Blocks.POLISHED_ANDESITE_SLAB, false));
    }

    static void trashCan(Canvas c, int x, int z) {
        c.set(x, 0, z, Blocks.CAULDRON.defaultBlockState());
        if (c.chance(x, 0, z, 220, 0.5f)) c.set(x, 1, z, Blocks.OAK_TRAPDOOR.defaultBlockState());
    }

    static void bench(Canvas c, int x, int z, boolean alongX) {
        for (int i = 0; i < 3; i++) {
            int bx = alongX ? x + i : x, bz = alongX ? z : z + i;
            if (c.chance(bx, 0, bz, 230, 0.15f)) continue;
            c.set(bx, 0, bz, Mat.slab(Blocks.SPRUCE_SLAB, false));
            if (c.chance(bx, 1, bz, 231, 0.7f)) {
                Direction f = alongX ? Direction.SOUTH : Direction.EAST;
                c.set(bx + (alongX ? 0 : 1), 0, bz + (alongX ? 1 : 0),
                        Mat.trapdoor(Blocks.SPRUCE_TRAPDOOR, f.getOpposite(), true, false));
            }
        }
        // legs
        if (alongX) {
            c.set(x, -1, z, Blocks.COBBLESTONE.defaultBlockState());
            c.set(x + 2, -1, z, Blocks.COBBLESTONE.defaultBlockState());
        }
    }

    // ------------------------------------------------------------------ cars

    /** Abandoned car, 5 long, 3 wide, 3 tall. x,z = minimum corner. */
    static void car(Canvas c, int x, int z, boolean alongX, int colorIdx, int salt) {
        float kind = c.rnd(x, 0, z, 300 + salt);
        boolean burnt = kind < 0.12f;
        Block bodyBlock = Mat.CAR_COLORS[Math.floorMod(colorIdx, Mat.CAR_COLORS.length)];
        for (int a = 0; a < 5; a++) {
            for (int b = 0; b < 3; b++) {
                int px = alongX ? x + a : x + b;
                int pz = alongX ? z + b : z + a;
                BlockState body = bodyBlock.defaultBlockState();
                float rr = c.rnd(px, 1, pz, 301 + salt);
                if (burnt) body = (rr < 0.5f ? Blocks.BLACK_CONCRETE : Blocks.COAL_BLOCK).defaultBlockState();
                else if (rr < 0.16f) body = Blocks.ORANGE_TERRACOTTA.defaultBlockState();
                else if (rr < 0.26f) body = Blocks.BROWN_TERRACOTTA.defaultBlockState();
                else if (rr < 0.32f) body = Blocks.LIGHT_GRAY_CONCRETE.defaultBlockState();

                boolean wheel = (a == 0 || a == 4) && (b == 0 || b == 2);
                if (wheel) {
                    if (!c.chance(px, 2, pz, 302 + salt, 0.12f))
                        c.set(px, 0, pz, Blocks.BLACK_CONCRETE.defaultBlockState());
                } else if (b == 1) {
                    c.set(px, 0, pz, Blocks.GRAY_CONCRETE.defaultBlockState());
                }
                // body layer
                boolean cabin = a >= 1 && a <= 3;
                boolean side = b == 0 || b == 2;
                if (cabin && side) {
                    // side windows
                    if (burnt || c.chance(px, 3, pz, 303 + salt, 0.35f)) c.set(px, 1, pz, Mat.AIR);
                    else c.set(px, 1, pz, Blocks.GRAY_STAINED_GLASS.defaultBlockState());
                } else if (cabin && a == 3) {
                    // windshield
                    if (burnt || c.chance(px, 4, pz, 304 + salt, 0.35f)) c.set(px, 1, pz, Mat.AIR);
                    else c.set(px, 1, pz, Blocks.LIGHT_GRAY_STAINED_GLASS.defaultBlockState());
                } else if (cabin) {
                    c.set(px, 1, pz, Mat.AIR); // interior
                } else {
                    // hood / trunk
                    if (a == 4 && side) c.set(px, 1, pz, Blocks.REDSTONE_LAMP.defaultBlockState());
                    else if (a == 0 && side) c.set(px, 1, pz, Blocks.RED_TERRACOTTA.defaultBlockState());
                    else if (c.chance(px, 5, pz, 305 + salt, 0.08f)) c.set(px, 1, pz, Mat.AIR);
                    else c.set(px, 1, pz, body);
                }
                // roof
                if (cabin && !c.chance(px, 6, pz, 306 + salt, 0.10f)) {
                    c.set(px, 2, pz, body);
                    if (!burnt && c.chance(px, 7, pz, 307 + salt, 0.30f)) {
                        c.set(px, 3, pz, Blocks.MOSS_CARPET.defaultBlockState());
                    }
                }
            }
        }
        // seat
        if (!burnt) {
            int sx = alongX ? x + 2 : x + 1;
            int sz = alongX ? z + 1 : z + 2;
            Direction f = alongX ? Direction.EAST : Direction.SOUTH;
            c.set(sx, 1, sz, Mat.stairs(Blocks.POLISHED_ANDESITE_STAIRS, f, false));
        }
    }

    // ------------------------------------------------------------------ debris and plants

    static void rubblePile(Canvas c, int x, int z, int radius, int salt) {
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                double dist = Math.sqrt(dx * dx + dz * dz);
                if (dist > radius + 0.3) continue;
                int px = x + dx, pz = z + dz;
                float r = c.rnd(px, 0, pz, 400 + salt);
                int h = (int) Math.max(0, (1.0 - dist / (radius + 0.8)) * 2.6 + r * 1.2 - 0.4);
                for (int y = 0; y < h; y++) {
                    c.set(px, y, pz, Mat.rubble(c.rnd(px, y + 1, pz, 401 + salt)));
                }
                if (h > 0 && r > 0.8f) c.setIfAir(px, h, pz, Blocks.IRON_BARS.defaultBlockState());
            }
        }
    }

    static void cobweb(Canvas c, int x, int y, int z) {
        c.setIfAir(x, y, z, Blocks.COBWEB.defaultBlockState());
    }

    static void deadTree(Canvas c, int x, int z, int h, int salt) {
        Block logB = c.chance(x, 0, z, 500 + salt, 0.5f) ? Blocks.DARK_OAK_LOG : Blocks.OAK_LOG;
        for (int y = 0; y < h; y++) c.set(x, y, z, Mat.log(logB, Direction.Axis.Y));
        for (int y = 2; y < h; y += 2) {
            float r = c.rnd(x, y, z, 501 + salt);
            Direction d = Mat.HORIZ[(int) (r * 4) % 4];
            int len = 1 + (int) (c.rnd(x, y, z, 502 + salt) * 3);
            for (int i = 1; i <= len; i++) {
                c.set(x + d.getStepX() * i, y + (i > 1 ? 1 : 0), z + d.getStepZ() * i,
                        Mat.log(logB, d.getAxis()));
            }
        }
        c.set(x, h, z, Blocks.OAK_FENCE.defaultBlockState());
    }

    static void oakTree(Canvas c, int x, int z, int h, int salt) {
        Block logB = c.chance(x, 0, z, 510 + salt, 0.3f) ? Blocks.BIRCH_LOG : Blocks.OAK_LOG;
        Block leaf = logB == Blocks.BIRCH_LOG ? Blocks.BIRCH_LEAVES : Blocks.OAK_LEAVES;
        for (int y = 0; y < h; y++) c.set(x, y, z, Mat.log(logB, Direction.Axis.Y));
        int r = 3;
        for (int dx = -r; dx <= r; dx++)
            for (int dy = -2; dy <= 2; dy++)
                for (int dz = -r; dz <= r; dz++) {
                    double d = dx * dx + dz * dz + dy * dy * 1.6;
                    if (d > r * r + 1) continue;
                    if (c.chance(x + dx, h + dy, z + dz, 511 + salt, 0.22f)) continue;
                    c.setIfAir(x + dx, h - 1 + dy + 1, z + dz, Mat.leaves(leaf));
                }
        // hanging vines
        for (int i = 0; i < 4; i++) {
            Direction d = Mat.HORIZ[i];
            if (c.chance(x, i, z, 512 + salt, 0.5f)) {
                int len = 2 + (int) (c.rnd(x, i, z, 513 + salt) * 3);
                for (int k = 0; k < len; k++)
                    c.setIfAir(x + d.getStepX() * 3, h - 1 - k, z + d.getStepZ() * 3, Mat.vine(d.getOpposite()));
            }
        }
    }

    static void bush(Canvas c, int x, int z, int salt) {
        c.set(x, 0, z, Mat.leaves(Blocks.OAK_LEAVES));
        if (c.chance(x, 0, z, 520 + salt, 0.5f)) c.set(x, 1, z, Mat.leaves(Blocks.OAK_LEAVES));
        if (c.chance(x, 1, z, 521 + salt, 0.3f)) c.set(x, 1, z, Blocks.AZALEA_LEAVES.defaultBlockState());
    }
}
