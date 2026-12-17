package com.abandonedcity.worldgen;

import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;

import java.util.Random;

/** Towers, apartment blocks and shops: orchestrates Building, Interior, roof equipment and the yard. */
final class BuildingGen {
    private BuildingGen() {}

    enum Kind { TOWER, APARTMENT, SHOP }

    static void generate(Canvas c, int x0, int z0, Kind kind) {
        Random rng = new Random(c.seed);
        int w, d, floors, style;
        switch (kind) {
            case TOWER -> {
                w = 14 + rng.nextInt(7);
                d = 14 + rng.nextInt(7);
                floors = 10 + rng.nextInt(10);
                int s = rng.nextInt(100);
                style = s < 55 ? 3 : (s < 78 ? 0 : 2);
            }
            case APARTMENT -> {
                w = 14 + rng.nextInt(7);
                d = 12 + rng.nextInt(7);
                floors = 4 + rng.nextInt(5);
                style = new int[]{1, 4, 0, 1}[rng.nextInt(4)];
            }
            default -> {
                w = 16 + rng.nextInt(5);
                d = 13 + rng.nextInt(6);
                floors = 1 + rng.nextInt(2);
                style = new int[]{1, 2, 0}[rng.nextInt(3)];
            }
        }
        int bx0 = x0 + (Layout.LOT - w) / 2;
        int bz0 = z0 + (Layout.LOT - d) / 2;
        int entrance = rng.nextInt(2);

        Ground.pave(c, x0, z0, Layout.LOT, Layout.LOT, 0.45f);

        Building b = new Building(c, kind, bx0, bz0, w, d, floors, style, entrance);
        b.renderShell();
        Interior.furnish(b);
        roof(b, rng);
        facadeExtras(b, kind, rng);
        entranceYard(b, x0, z0);
        yard(c, b, x0, z0, rng);
    }

    // ------------------------------------------------------------------ roof

    private static void roof(Building b, Random rng) {
        int ri = b.ins(b.floors - 1);
        int H = b.H;
        // parapet
        for (int x = ri; x <= b.w - 1 - ri; x++) {
            for (int z = ri; z <= b.d - 1 - ri; z++) {
                if (!b.perimeter(x, z, ri)) continue;
                float r = b.c.rnd(x, H, z, 900);
                if (r < 0.25f) continue;
                b.put(x, H + 1, z, r < 0.85f ? Mat.slab(Blocks.STONE_BRICK_SLAB, false)
                        : Blocks.STONE_BRICK_WALL.defaultBlockState());
            }
        }
        int x1 = ri + 2, x2 = b.w - 3 - ri, z1 = ri + 2, z2 = b.d - 3 - ri;
        // air-conditioning units
        int units = 2 + rng.nextInt(3);
        for (int k = 0; k < units; k++) {
            int ux = x1 + 5 + rng.nextInt(Math.max(1, x2 - x1 - 6));
            int uz = z1 + rng.nextInt(Math.max(1, z2 - z1 - 2));
            for (int dx = 0; dx < 2; dx++)
                for (int dz = 0; dz < 2; dz++) {
                    b.put(ux + dx, H + 1, uz + dz, Blocks.LIGHT_GRAY_CONCRETE.defaultBlockState());
                    b.put(ux + dx, H + 2, uz + dz, Mat.trapdoor(Blocks.IRON_TRAPDOOR, Direction.NORTH, true, true));
                }
        }
        // antenna mast
        int ax = x2, az = z2;
        int mast = 5 + rng.nextInt(6);
        if (rng.nextInt(10) < 4) mast = 2 + rng.nextInt(2); // snapped
        for (int y = 1; y <= mast; y++) b.put(ax, H + y, az, Blocks.IRON_BARS.defaultBlockState());
        if (mast >= 6) b.put(ax, H + mast + 1, az, Blocks.LIGHTNING_ROD.defaultBlockState());

        // water tank on residential roofs
        if (b.kind != Kind.TOWER) {
            int tx = x1 + 6, tz = z2 - 3;
            for (int dx = 0; dx < 3; dx++)
                for (int dz = 0; dz < 3; dz++) {
                    boolean leg = (dx != 1) && (dz != 1);
                    if (leg) {
                        b.put(tx + dx, H + 1, tz + dz, Blocks.OAK_FENCE.defaultBlockState());
                        b.put(tx + dx, H + 2, tz + dz, Blocks.OAK_FENCE.defaultBlockState());
                    }
                    b.put(tx + dx, H + 3, tz + dz, Blocks.SPRUCE_PLANKS.defaultBlockState());
                    b.put(tx + dx, H + 4, tz + dz, dx == 1 && dz == 1 ? Mat.slab(Blocks.SPRUCE_SLAB, false)
                            : Blocks.SPRUCE_PLANKS.defaultBlockState());
                }
        }
        // helipad on big towers
        if (b.kind == Kind.TOWER && ri == 0 && b.floors >= 15 && b.w >= 16 && b.d >= 16 && rng.nextBoolean()) {
            int hx = b.w / 2, hz = b.d / 2;
            for (int dx = -6; dx <= 6; dx++)
                for (int dz = -6; dz <= 6; dz++) {
                    double dist = Math.sqrt(dx * dx + dz * dz);
                    if (dist > 6.4) continue;
                    boolean ring = dist > 5.2;
                    boolean hMark = (Math.abs(dx) == 2 && Math.abs(dz) <= 3) || (dz == 0 && Math.abs(dx) <= 2);
                    if (ring) b.put(hx + dx, H, hz + dz, Blocks.YELLOW_CONCRETE.defaultBlockState());
                    else if (hMark && !b.c.chance(hx + dx, H, hz + dz, 901, 0.3f))
                        b.put(hx + dx, H, hz + dz, Blocks.WHITE_CONCRETE.defaultBlockState());
                    else b.put(hx + dx, H, hz + dz, Blocks.GRAY_CONCRETE.defaultBlockState());
                }
        }
    }

    // ------------------------------------------------------------------ facade extras

    private static void facadeExtras(Building b, Kind kind, Random rng) {
        Canvas c = b.c;
        int w = b.w, d = b.d;
        // vines creeping up the walls
        for (int side = 0; side < 4; side++) {
            Direction out = Mat.HORIZ[side];
            int len = (side % 2 == 0) ? w : d;
            for (int t = 1; t < len - 1; t++) {
                int x = side == 0 || side == 2 ? t : (side == 1 ? w - 1 : 0);
                int z = side == 0 ? 0 : side == 2 ? d - 1 : t;
                // NORTH side is z = 0, SOUTH is z = d-1, EAST x = w-1, WEST x = 0
                if (side == 1) { x = w - 1; z = t; }
                if (side == 3) { x = 0; z = t; }
                if (!c.chance(x, 0, z, 910, 0.10f)) continue;
                int start = 3 + (int) (c.rnd(x, 1, z, 911) * (b.H - 3));
                int vl = 3 + (int) (c.rnd(x, 2, z, 912) * 7);
                for (int k = 0; k < vl; k++) {
                    int y = start - k;
                    if (y < 1) break;
                    c.setIfAir(b.bx0 + x + out.getStepX(), y, b.bz0 + z + out.getStepZ(),
                            Mat.vine(out.getOpposite()));
                }
                // rubble at the foot of the wall
                if (c.chance(x, 3, z, 913, 0.18f)) {
                    Props.rubblePile(c, b.bx0 + x + out.getStepX() * 2, b.bz0 + z + out.getStepZ() * 2, 1, 914);
                }
            }
        }
        // apartment balconies on the south and east faces
        if (kind == Kind.APARTMENT) {
            for (int f = 1; f < b.floors; f++) {
                int y = f * b.fh;
                for (int x = 2; x < w - 2; x += 4) {
                    if (c.chance(x, y, 0, 920, 0.35f)) continue;
                    for (int dx = 0; dx < 2; dx++) {
                        b.put(x + dx, y, d, Mat.slab(Blocks.SMOOTH_STONE_SLAB, false));
                        b.put(x + dx, y + 1, d, Mat.thin(Blocks.IRON_BARS, true));
                    }
                    if (c.chance(x, y, 1, 921, 0.4f)) b.put(x, y + 1, d, Blocks.POTTED_DEAD_BUSH.defaultBlockState());
                }
            }
        }
        // shop awning above the entrance wall
        if (kind == Kind.SHOP) {
            Direction in = b.entrance == 0 ? Direction.EAST : Direction.SOUTH;
            int len = b.entrance == 0 ? d : w;
            for (int t = 2; t < len - 2; t++) {
                if (c.chance(t, 0, 0, 930, 0.2f)) continue;
                int x = b.entrance == 0 ? -1 : t;
                int z = b.entrance == 0 ? t : -1;
                b.put(x, 3, z, Mat.stairs(Blocks.BRICK_STAIRS, in, false));
                if (c.chance(t, 1, 0, 931, 0.5f)) b.put(x, 2, z, Blocks.CHAIN.defaultBlockState());
            }
        }
    }

    // ------------------------------------------------------------------ ground

    private static void entranceYard(Building b, int x0, int z0) {
        Canvas c = b.c;
        if (b.entrance == 0) {
            Ground.path(c, x0, b.bz0 + b.d / 2, 1, 0, b.bx0 - x0);
            // steps and planters
            c.set(b.bx0 - 1, 0, b.bz0 + b.d / 2 + 3, Blocks.MOSSY_COBBLESTONE.defaultBlockState());
        } else {
            Ground.path(c, b.bx0 + b.w / 2, z0, 0, 1, b.bz0 - z0);
            c.set(b.bx0 + b.w / 2 + 3, 0, b.bz0 - 1, Blocks.MOSSY_COBBLESTONE.defaultBlockState());
        }
    }

    /** Scatter props on free ground of the lot. */
    private static void yard(Canvas c, Building b, int x0, int z0, Random rng) {
        for (int attempt = 0; attempt < 14; attempt++) {
            int x = x0 + rng.nextInt(Layout.LOT);
            int z = z0 + rng.nextInt(Layout.LOT);
            int kind = rng.nextInt(7);
            // keep 1 block away from the building footprint
            boolean near = x >= b.bx0 - 1 && x <= b.bx0 + b.w && z >= b.bz0 - 1 && z <= b.bz0 + b.d;
            if (near) continue;
            // keep entrance path clear
            if (b.entrance == 0 && z >= b.bz0 + b.d / 2 - 1 && z <= b.bz0 + b.d / 2 + 2 && x < b.bx0) continue;
            if (b.entrance == 1 && x >= b.bx0 + b.w / 2 - 1 && x <= b.bx0 + b.w / 2 + 2 && z < b.bz0) continue;
            switch (kind) {
                case 0, 1 -> Props.deadTree(c, x, z, 4 + rng.nextInt(4), attempt);
                case 2 -> Props.oakTree(c, x, z, 5 + rng.nextInt(3), attempt);
                case 3 -> Props.bush(c, x, z, attempt);
                case 4 -> Props.trashCan(c, x, z);
                case 5 -> Props.rubblePile(c, x, z, 1, attempt);
                default -> Props.bench(c, x, z, rng.nextBoolean());
            }
        }
    }
}
