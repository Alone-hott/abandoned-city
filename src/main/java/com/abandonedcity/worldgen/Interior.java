package com.abandonedcity.worldgen;

import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/** Stairwells, partitions, rooms and furniture, plus the dust, cobwebs and overgrowth of neglect. */
final class Interior {
    private Interior() {}

    static final int CORE_X = 4;
    static final int CORE_Z = 4;

    static void furnish(Building b) {
        for (int f = 0; f < b.floors; f++) {
            floor(b, f);
        }
    }

    private static void floor(Building b, int f) {
        Canvas c = b.c;
        int i = b.ins(f);
        int y0 = f * b.fh;
        int x1 = i + 1, x2 = b.w - 2 - i, z1 = i + 1, z2 = b.d - 2 - i;

        stairs(b, f);

        int vx = (x2 - x1 >= 10) ? x1 + (x2 - x1) / 2 : -1;
        int vz = (z2 - z1 >= 10) ? z1 + (z2 - z1) / 2 : -1;
        boolean office = b.kind == BuildingGen.Kind.TOWER || (b.kind == BuildingGen.Kind.SHOP && f > 0);

        // partitions
        if (vx > 0) partitionX(b, f, vx, z1, z2, vz, office);
        if (vz > 0) partitionZ(b, f, vz, x1, x2, vx, office);

        // rooms
        int rx = Math.max(x1, CORE_X + 3);
        if (vx > 0 && vz > 0) {
            room(b, f, vx + 1, z1, x2, vz - 1, 0, office);
            room(b, f, x1, vz + 1, vx - 1, z2, 1, office);
            room(b, f, vx + 1, vz + 1, x2, z2, 2, office);
            if (z1 + 6 < vz) room(b, f, x1, CORE_Z + 6, vx - 1, vz - 1, 3, office);
        } else if (vx > 0) {
            room(b, f, vx + 1, z1, x2, z2, 0, office);
            room(b, f, rx, CORE_Z + 6, vx - 1, z2, 1, office);
        } else {
            room(b, f, rx, z1, x2, z2, 0, office);
        }

        // dust, cobwebs, moss, debris on the whole floor
        for (int x = x1; x <= x2; x++) {
            for (int z = z1; z <= z2; z++) {
                if (!c.inChunk(b.bx0 + x, b.bz0 + z)) continue;
                float r = c.rnd(x, y0, z, 700);
                boolean corner = (x == x1 || x == x2) || (z == z1 || z == z2);
                if (corner && r < 0.10f) {
                    if (b.c.isAir(b.bx0 + x, y0 + 3, b.bz0 + z)) b.put(x, y0 + 3, z, Blocks.COBWEB.defaultBlockState());
                } else if (r > 0.97f) {
                    b.put(x, y0 + 1, z, Mat.rubble(c.rnd(x, y0, z, 701)));
                } else if (r > 0.93f) {
                    b.put(x, y0 + 1, z, Blocks.MOSS_CARPET.defaultBlockState());
                } else if (r > 0.90f) {
                    b.put(x, y0 + 1, z, Blocks.WHITE_CARPET.defaultBlockState()); // scattered paper
                } else if (f == 0 && r > 0.86f) {
                    b.put(x, y0 + 1, z, Blocks.GRASS.defaultBlockState());
                }
            }
        }
    }

    // ------------------------------------------------------------------ stairs

    private static void stairs(Building b, int f) {
        int y0 = f * b.fh;
        boolean even = f % 2 == 0;
        Direction face = even ? Direction.SOUTH : Direction.NORTH;
        for (int k = 0; k <= 3; k++) {
            int z = even ? CORE_Z + k : CORE_Z + 4 - k;
            for (int x = CORE_X; x <= CORE_X + 1; x++) {
                if (k == 3 && !b.inside(x, z, 0)) continue;
                float r = b.c.rnd(x, y0 + k, z, 710);
                if (r < 0.10f && k > 0) continue; // broken step
                b.put(x, y0 + 1 + k, z, Mat.stairs(Blocks.STONE_BRICK_STAIRS, face, false));
            }
        }
        // opening in the slab above
        int zo1 = even ? CORE_Z + 1 : CORE_Z + 2;
        for (int x = CORE_X; x <= CORE_X + 1; x++) {
            for (int z = zo1; z <= zo1 + 1; z++) {
                b.c.set(b.bx0 + x, y0 + b.fh, b.bz0 + z, Mat.AIR);
            }
        }
        // railing on the open side
        int rxx = CORE_X + 2;
        for (int z = CORE_Z; z <= CORE_Z + 4; z++) {
            if (b.c.chance(rxx, y0, z, 711, 0.6f))
                b.put(rxx, y0 + 1, z, Mat.thin(Blocks.IRON_BARS, false));
        }
    }

    // ------------------------------------------------------------------ partitions

    private static void partitionX(Building b, int f, int vx, int z1, int z2, int vz, boolean office) {
        int y0 = f * b.fh;
        int mid1 = (vz > 0) ? (z1 + vz - 1) / 2 : (z1 + z2) / 2;
        int mid2 = (vz > 0) ? (vz + 1 + z2) / 2 : -99;
        for (int z = z1; z <= z2; z++) {
            for (int ly = 1; ly <= 3; ly++) {
                boolean door = ly <= 2 && (Math.abs(z - mid1) == 0 || Math.abs(z - mid2) == 0);
                if (door || z == vz) continue;
                partitionBlock(b, vx, y0 + ly, z, false, office);
            }
        }
    }

    private static void partitionZ(Building b, int f, int vz, int x1, int x2, int vx, boolean office) {
        int y0 = f * b.fh;
        int mid1 = (vx > 0) ? Math.max(x1, CORE_X + 3) + 1 : (x1 + x2) / 2;
        int mid2 = (vx > 0) ? (vx + 1 + x2) / 2 : -99;
        for (int x = Math.max(x1, CORE_X + 3); x <= x2; x++) {
            for (int ly = 1; ly <= 3; ly++) {
                boolean door = ly <= 2 && (x == mid1 || x == mid2);
                if (door) continue;
                partitionBlock(b, x, y0 + ly, vz, true, office);
            }
        }
    }

    private static void partitionBlock(Building b, int x, int y, int z, boolean alongX, boolean office) {
        float r = b.c.rnd(x, y, z, 720);
        if (r < 0.30f) return;
        if (office && y % b.fh >= 2) {
            b.put(x, y, z, Mat.thin(Blocks.GLASS_PANE, alongX));
            return;
        }
        b.put(x, y, z, (r < 0.7f ? Blocks.LIGHT_GRAY_CONCRETE : r < 0.85f ? Blocks.WHITE_CONCRETE : Blocks.GRAY_CONCRETE)
                .defaultBlockState());
    }

    // ------------------------------------------------------------------ rooms

    private static void room(Building b, int f, int x1, int z1, int x2, int z2, int quad, boolean office) {
        if (x2 - x1 < 3 || z2 - z1 < 3) return;
        int y = f * b.fh + 1;
        float r = b.c.rnd(x1, f, z1, 730 + quad);
        int preset;
        if (b.kind == BuildingGen.Kind.SHOP && f == 0) preset = 10;
        else if (office) preset = r < 0.40f ? 0 : r < 0.60f ? 1 : r < 0.75f ? 2 : 3;
        else preset = 4 + (int) (r * 4) % 4;

        switch (preset) {
            case 0 -> cubicles(b, x1, z1, x2, z2, y);
            case 1 -> meeting(b, x1, z1, x2, z2, y);
            case 2 -> servers(b, x1, z1, x2, z2, y);
            case 3 -> trashed(b, x1, z1, x2, z2, y);
            case 4 -> bedroom(b, x1, z1, x2, z2, y);
            case 5 -> living(b, x1, z1, x2, z2, y);
            case 6 -> kitchen(b, x1, z1, x2, z2, y);
            case 7 -> bath(b, x1, z1, x2, z2, y);
            default -> shop(b, x1, z1, x2, z2, y);
        }
    }

    private static void cubicles(Building b, int x1, int z1, int x2, int z2, int y) {
        for (int x = x1 + 1; x + 1 <= x2 - 1; x += 4) {
            for (int z = z1 + 1; z <= z2 - 2; z += 3) {
                if (b.c.chance(x, y, z, 740, 0.25f)) continue;
                b.put(x, y, z, Mat.slab(Blocks.SPRUCE_SLAB, false));
                b.put(x + 1, y, z, Mat.slab(Blocks.SPRUCE_SLAB, false));
                if (b.c.chance(x, y, z, 741, 0.4f)) b.put(x + 1, y + 1, z, Blocks.POTTED_DEAD_BUSH.defaultBlockState());
                if (b.c.chance(x, y, z, 742, 0.7f))
                    b.put(x, y, z + 1, Mat.stairs(Blocks.DARK_OAK_STAIRS, Direction.SOUTH, false));
                if (b.c.chance(x, y, z, 743, 0.3f)) // cubicle divider
                    b.put(x + 2, y, z, Mat.thin(Blocks.GLASS_PANE, false));
            }
        }
    }

    private static void meeting(Building b, int x1, int z1, int x2, int z2, int y) {
        int cx = (x1 + x2) / 2, cz = (z1 + z2) / 2;
        for (int x = cx - 2; x <= cx + 2; x++) {
            for (int z = cz; z <= cz + 1; z++) {
                if (b.c.chance(x, y, z, 750, 0.15f)) continue;
                b.put(x, y, z, Mat.slab(Blocks.DARK_OAK_SLAB, false));
            }
        }
        for (int x = cx - 2; x <= cx + 2; x++) {
            if (b.c.chance(x, y, cz, 751, 0.6f)) b.put(x, y, cz - 1, Mat.stairs(Blocks.SPRUCE_STAIRS, Direction.NORTH, false));
            if (b.c.chance(x, y, cz, 752, 0.6f)) b.put(x, y, cz + 2, Mat.stairs(Blocks.SPRUCE_STAIRS, Direction.SOUTH, false));
        }
    }

    private static void servers(Building b, int x1, int z1, int x2, int z2, int y) {
        for (int z = z1 + 1; z <= z2 - 1; z += 3) {
            for (int x = x1 + 1; x <= x2 - 1; x++) {
                if (b.c.chance(x, y, z, 760, 0.22f)) continue;
                b.put(x, y, z, Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState());
                b.put(x, y + 1, z, b.c.chance(x, y, z, 761, 0.5f)
                        ? Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState() : Blocks.REDSTONE_LAMP.defaultBlockState());
            }
        }
    }

    private static void trashed(Building b, int x1, int z1, int x2, int z2, int y) {
        for (int x = x1; x <= x2; x++) {
            for (int z = z1; z <= z2; z++) {
                float r = b.c.rnd(x, y, z, 770);
                if (r < 0.06f) b.put(x, y, z, Mat.rubble(b.c.rnd(x, y, z, 771)));
                else if (r < 0.10f) b.put(x, y, z, Mat.stairs(Blocks.DARK_OAK_STAIRS, Mat.HORIZ[(int) (b.c.rnd(x, y, z, 772) * 4) % 4], false));
                else if (r < 0.13f) b.put(x, y, z, Blocks.COBWEB.defaultBlockState());
                else if (r < 0.16f) b.put(x, y, z, Mat.trapdoor(Blocks.DARK_OAK_TRAPDOOR, Direction.NORTH, true, false));
            }
        }
    }

    private static void bedroom(Building b, int x1, int z1, int x2, int z2, int y) {
        int bx = x1 + 1, bz = z1 + 1;
        var bed = Mat.BEDS[(int) (b.c.rnd(x1, y, z1, 780) * Mat.BEDS.length) % Mat.BEDS.length];
        b.put(bx, y, bz, Mat.bed(bed, Direction.SOUTH, false));
        b.put(bx, y, bz + 1, Mat.bed(bed, Direction.SOUTH, true));
        for (int z = z1; z <= Math.min(z2, z1 + 1); z++)
            if (b.c.chance(x2, y, z, 781, 0.7f)) {
                b.put(x2, y, z, Blocks.BOOKSHELF.defaultBlockState());
                b.put(x2, y + 1, z, Blocks.BOOKSHELF.defaultBlockState());
            }
        if (x2 - x1 > 4) { // nightstand and lamp
            b.put(bx + 1, y, bz, Mat.slab(Blocks.OAK_SLAB, false));
        }
        b.put(x1 + (x2 - x1) / 2, y, z2, Blocks.CRAFTING_TABLE.defaultBlockState());
    }

    private static void living(Building b, int x1, int z1, int x2, int z2, int y) {
        int cx = (x1 + x2) / 2, cz = (z1 + z2) / 2;
        for (int x = cx - 1; x <= cx + 1; x++) {
            for (int z = cz - 1; z <= cz + 1; z++) {
                if (b.c.chance(x, y, z, 790, 0.85f)) b.put(x, y, z, Blocks.GRAY_CARPET.defaultBlockState());
            }
        }
        for (int x = cx - 1; x <= cx + 1; x++) {
            if (b.c.chance(x, y, cz, 791, 0.8f))
                b.put(x, y, cz + 2, Mat.stairs(Blocks.DARK_OAK_STAIRS, Direction.SOUTH, false)); // couch
        }
        b.put(cx, y, cz, Mat.slab(Blocks.SPRUCE_SLAB, false)); // coffee table
        if (b.c.chance(cx, y, cz, 792, 0.5f)) b.put(x2Safe(x2, x1), y, z1, Blocks.JUKEBOX.defaultBlockState());
    }

    private static int x2Safe(int x2, int x1) {
        return Math.max(x1, x2 - 1);
    }

    private static void kitchen(Building b, int x1, int z1, int x2, int z2, int y) {
        for (int x = x1; x <= Math.min(x2, x1 + 4); x++) {
            if (b.c.chance(x, y, z1, 800, 0.2f)) continue;
            b.put(x, y, z1, Blocks.SMOOTH_STONE.defaultBlockState());
        }
        b.put(x1 + 1, y + 1, z1, Mat.facing(Blocks.FURNACE, Direction.SOUTH));
        b.put(x1 + 2, y + 1, z1, Blocks.CAULDRON.defaultBlockState());
        b.put(x1 + 3, y + 1, z1, Mat.facing(Blocks.SMOKER, Direction.SOUTH));
        int tx = (x1 + x2) / 2, tz = (z1 + z2) / 2 + 1;
        b.put(tx, y, tz, Blocks.OAK_FENCE.defaultBlockState());
        b.put(tx, y + 1, tz, Blocks.OAK_PRESSURE_PLATE.defaultBlockState());
        b.put(tx - 1, y, tz, Mat.stairs(Blocks.OAK_STAIRS, Direction.EAST, false));
        b.put(tx + 1, y, tz, Mat.stairs(Blocks.OAK_STAIRS, Direction.WEST, false));
    }

    private static void bath(Building b, int x1, int z1, int x2, int z2, int y) {
        b.put(x1, y, z1, Blocks.CAULDRON.defaultBlockState());
        b.put(x1 + 2, y, z1, Mat.stairs(Blocks.QUARTZ_STAIRS, Direction.SOUTH, false));
        for (int z = z2 - 1; z <= z2; z++) {
            b.put(x2, y, z, Mat.slab(Blocks.QUARTZ_SLAB, false));
            b.put(x2 - 1, y, z, Mat.slab(Blocks.QUARTZ_SLAB, false));
        }
        if (b.c.chance(x1, y, z1, 810, 0.5f)) b.put(x1 + 1, y, z1, Mat.trapdoor(Blocks.IRON_TRAPDOOR, Direction.SOUTH, true, false));
    }

    private static void shop(Building b, int x1, int z1, int x2, int z2, int y) {
        // counter
        for (int x = x1; x <= Math.min(x2, x1 + 5); x++) {
            if (b.c.chance(x, y, z1 + 2, 820, 0.15f)) continue;
            b.put(x, y, z1 + 2, Blocks.SPRUCE_PLANKS.defaultBlockState());
            b.put(x, y + 1, z1 + 2, Mat.slab(Blocks.SMOOTH_STONE_SLAB, false));
        }
        // shelf aisles
        for (int z = z1 + 4; z <= z2 - 1; z += 3) {
            for (int x = x1 + 1; x <= x2 - 1; x++) {
                if (b.c.chance(x, y, z, 821, 0.30f)) continue;
                b.put(x, y, z, Blocks.OAK_PLANKS.defaultBlockState());
                b.put(x, y + 1, z, b.c.chance(x, y, z, 822, 0.5f) ? Blocks.BARREL.defaultBlockState()
                        : Mat.slab(Blocks.OAK_SLAB, false));
            }
        }
    }
}
