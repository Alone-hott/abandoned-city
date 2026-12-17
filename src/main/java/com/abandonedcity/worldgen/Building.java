package com.abandonedcity.worldgen;

import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** A multi-storey building: facade, slabs, collapse damage. Furniture lives in {@link Interior}. */
final class Building {
    record Style(Block wall, Block wallB, Block wallC, Block pillar, Block floor,
                 Block glass, Block glassB, Block pane, boolean curtain) {}

    static final Style[] STYLES = {
            // 0 weathered concrete
            new Style(Blocks.LIGHT_GRAY_CONCRETE, Blocks.GRAY_CONCRETE, Blocks.ANDESITE, Blocks.STONE,
                    Blocks.SMOOTH_STONE, Blocks.GLASS, Blocks.GRAY_STAINED_GLASS, Blocks.GLASS_PANE, false),
            // 1 brick
            new Style(Blocks.BRICKS, Blocks.COBBLESTONE, Blocks.MOSSY_COBBLESTONE, Blocks.STONE_BRICKS,
                    Blocks.STONE, Blocks.GLASS, Blocks.GRAY_STAINED_GLASS, Blocks.GLASS_PANE, false),
            // 2 stone brick
            new Style(Blocks.STONE_BRICKS, Blocks.CRACKED_STONE_BRICKS, Blocks.MOSSY_STONE_BRICKS,
                    Blocks.CHISELED_STONE_BRICKS, Blocks.SMOOTH_STONE, Blocks.GLASS, Blocks.GRAY_STAINED_GLASS,
                    Blocks.GLASS_PANE, false),
            // 3 glass curtain-wall tower
            new Style(Blocks.LIGHT_GRAY_CONCRETE, Blocks.GRAY_CONCRETE, Blocks.ANDESITE, Blocks.LIGHT_GRAY_CONCRETE,
                    Blocks.SMOOTH_STONE, Blocks.CYAN_STAINED_GLASS, Blocks.GRAY_STAINED_GLASS,
                    Blocks.GRAY_STAINED_GLASS_PANE, true),
            // 4 terracotta apartments
            new Style(Blocks.WHITE_TERRACOTTA, Blocks.LIGHT_GRAY_TERRACOTTA, Blocks.TERRACOTTA, Blocks.STONE_BRICKS,
                    Blocks.STONE, Blocks.GLASS, Blocks.GRAY_STAINED_GLASS, Blocks.GLASS_PANE, false),
    };

    final Canvas c;
    final BuildingGen.Kind kind;
    final int bx0, bz0, w, d, floors, fh = 4, H;
    final Style st;
    final int entrance;          // 0: west wall (x = 0), 1: north wall (z = 0)
    final List<int[]> holes = new ArrayList<>();
    final List<int[]> cuts = new ArrayList<>();   // {cx, cz, radius, slope*10}

    Building(Canvas c, BuildingGen.Kind kind, int bx0, int bz0, int w, int d, int floors, int styleIdx, int entrance) {
        this.c = c;
        this.kind = kind;
        this.bx0 = bx0;
        this.bz0 = bz0;
        this.w = w;
        this.d = d;
        this.floors = floors;
        this.H = floors * fh;
        this.st = STYLES[styleIdx];
        this.entrance = entrance;

        Random rng = new Random(c.seed ^ 0xBADC0DEL);
        int nHoles = 2 + rng.nextInt(3);
        for (int i = 0; i < nHoles; i++) {
            int side = rng.nextInt(4);
            int hx = side == 0 ? 0 : side == 1 ? w - 1 : rng.nextInt(w);
            int hz = side == 2 ? 0 : side == 3 ? d - 1 : rng.nextInt(d);
            int hy = (int) (H * (0.25 + rng.nextDouble() * 0.7));
            holes.add(new int[]{hx, hy, hz, 2 + rng.nextInt(4)});
        }
        int nCuts = rng.nextInt(10) < 6 ? 1 + rng.nextInt(2) : 0;
        for (int i = 0; i < nCuts; i++) {
            int cx = rng.nextBoolean() ? 0 : w - 1;
            int cz = rng.nextBoolean() ? 0 : d - 1;
            cuts.add(new int[]{cx, cz, 4 + rng.nextInt(5), 22 + rng.nextInt(14)});
        }
    }

    // ------------------------------------------------------------------ geometry helpers

    int ins(int f) {
        if (kind != BuildingGen.Kind.TOWER) return 0;
        int s = 0;
        if (floors >= 13 && f >= floors - 5) s = 2;
        if (floors >= 17 && f >= floors - 2) s = 3;
        return s;
    }

    boolean inside(int x, int z, int i) {
        return x >= i && x <= w - 1 - i && z >= i && z <= d - 1 - i;
    }

    boolean perimeter(int x, int z, int i) {
        return inside(x, z, i) && (x == i || x == w - 1 - i || z == i || z == d - 1 - i);
    }

    /** Highest intact y of the column (collapsed corners cut it down). */
    int top(int x, int z) {
        int t = H + 14;
        for (int[] cut : cuts) {
            double dist = Math.hypot(x - cut[0], z - cut[1]);
            if (dist < cut[2]) {
                int tt = H - (int) ((cut[2] - dist) * cut[3] / 10.0) - (int) (c.rnd(x, 0, z, 79) * 2);
                t = Math.min(t, tt);
            }
        }
        return t;
    }

    boolean cutColumn(int x, int z) {
        return top(x, z) < H + 14;
    }

    boolean inHole(int x, int y, int z) {
        for (int[] h : holes) {
            int dx = x - h[0], dy = y - h[1], dz = z - h[2];
            double d2 = dx * dx + dy * dy * 1.4 + dz * dz;
            double r = h[3] * (0.8 + 0.4 * c.rnd(x, y, z, 78));
            if (d2 < r * r) return true;
        }
        return false;
    }

    boolean destroyed(int x, int y, int z) {
        return y > top(x, z) || inHole(x, y, z);
    }

    /** Place a block at building coordinates unless that spot collapsed. */
    void put(int x, int y, int z, BlockState s) {
        if (!c.inChunk(bx0 + x, bz0 + z)) return;
        if (destroyed(x, y, z)) return;
        c.set(bx0 + x, y, bz0 + z, s);
    }

    void putAir(int x, int y, int z) {
        c.set(bx0 + x, y, bz0 + z, Mat.AIR);
    }

    // ------------------------------------------------------------------ shell

    void renderShell() {
        for (int x = 0; x < w; x++) {
            for (int z = 0; z < d; z++) {
                if (!c.inChunk(bx0 + x, bz0 + z)) continue;
                int top = top(x, z);
                boolean cut = top < H + 14;
                for (int y = 0; y <= H; y++) {
                    if (y > top) break;
                    if (inHole(x, y, z)) continue;
                    BlockState s = blockAt(x, y, z);
                    if (s != null) c.set(bx0 + x, y, bz0 + z, s);
                }
                if (cut) { // rebar sticking out of the broken edge
                    if (top >= 0 && c.chance(x, 0, z, 80, 0.07f)) {
                        int len = 1 + (int) (c.rnd(x, 1, z, 81) * 3);
                        for (int k = 1; k <= len; k++)
                            c.set(bx0 + x, top + k, bz0 + z, Blocks.IRON_BARS.defaultBlockState());
                    }
                }
            }
        }
    }

    private BlockState blockAt(int x, int y, int z) {
        int f = y / fh, ly = y % fh;
        if (ly == 0) {
            int below = ins(Math.max(f - 1, 0));
            if (!inside(x, z, below)) return null;
            if (f < floors && perimeter(x, z, ins(f))) return wallBase(x, y, z); // facade band
            if (f == floors && perimeter(x, z, below)) return parapetBase(x, y, z);
            return slab(x, y, z, f);
        }
        if (f >= floors) return null;
        int i = ins(f);
        if (perimeter(x, z, i)) return wallBlock(x, y, z, f, ly, i);
        int below = ins(Math.max(f - 1, 0));
        if (ly == 1 && i > below && perimeter(x, z, below)) { // terrace railing
            return c.chance(x, y, z, 82, 0.8f) ? Mat.thin(Blocks.IRON_BARS, z == below || z == d - 1 - below) : null;
        }
        return null;
    }

    private BlockState parapetBase(int x, int y, int z) {
        return wallBase(x, y, z);
    }

    private BlockState slab(int x, int y, int z, int f) {
        float r = c.rnd(x, y, z, 83);
        if (f == floors) { // roof
            if (r < 0.07f) return null;
            return (r < 0.3f ? Blocks.STONE : r < 0.5f ? Blocks.ANDESITE : r < 0.6f ? Blocks.MOSSY_COBBLESTONE : Blocks.SMOOTH_STONE)
                    .defaultBlockState();
        }
        if (f > 0 && r < 0.06f) return null;
        if (r < 0.2f) return Blocks.ANDESITE.defaultBlockState();
        if (r < 0.28f) return Blocks.CRACKED_STONE_BRICKS.defaultBlockState();
        return st.floor().defaultBlockState();
    }

    BlockState wallBase(int x, int y, int z) {
        float r = c.rnd(x, y, z, 84);
        if (r < 0.62f) return st.wall().defaultBlockState();
        if (r < 0.80f) return st.wallB().defaultBlockState();
        if (r < 0.92f) return st.wallC().defaultBlockState();
        return Blocks.MOSSY_STONE_BRICKS.defaultBlockState();
    }

    private boolean isEntrance(int x, int z, int ly) {
        if (ly > 3) return false;
        if (entrance == 0) return x == 0 && Math.abs(z - d / 2) <= 1 && ly <= 3;
        return z == 0 && Math.abs(x - w / 2) <= 1 && ly <= 3;
    }

    private BlockState wallBlock(int x, int y, int z, int f, int ly, int i) {
        boolean ox = x == i || x == w - 1 - i;
        boolean oz = z == i || z == d - 1 - i;
        boolean corner = ox && oz;
        boolean alongX = oz; // wall runs along X when z is constant
        int along = alongX ? x : z;
        boolean pil = corner || ((along - i) % 4 == 0);

        if (f == 0 && i == 0 && isEntrance(x, z, ly)) {
            if (ly == 3) return st.pillar().defaultBlockState(); // lintel
            // a broken door leaf in some entrances
            if (ly <= 2 && c.chance(x, 0, z, 85, 0.45f)) {
                boolean upper = ly == 2;
                Direction face = entrance == 0 ? Direction.WEST : Direction.NORTH;
                if ((entrance == 0 ? z == d / 2 : x == w / 2))
                    return Mat.door(Blocks.IRON_DOOR, face, upper, true);
            }
            return null;
        }
        float r = c.rnd(x, y, z, 86);
        if (pil) {
            if (r < 0.02f) return null;
            return (r < 0.78f ? st.pillar() : st.wallB()).defaultBlockState();
        }
        if (st.curtain()) {
            if (r < 0.28f) return st.glass().defaultBlockState();
            if (r < 0.48f) return st.glassB().defaultBlockState();
            if (r < 0.62f) return Blocks.LIGHT_GRAY_STAINED_GLASS.defaultBlockState();
            if (r < 0.66f) return Blocks.SPRUCE_PLANKS.defaultBlockState();
            return null;
        }
        boolean shopFront = kind == BuildingGen.Kind.SHOP && f == 0;
        boolean win = ly >= 2 || shopFront;
        if (!win) return wallBase(x, y, z);
        if (r < 0.30f) return Mat.thin(st.pane(), alongX);
        if (r < 0.42f) return Mat.thin(Blocks.GRAY_STAINED_GLASS_PANE, alongX);
        if (r < 0.48f) return Blocks.SPRUCE_PLANKS.defaultBlockState(); // boarded up
        return null; // smashed window
    }
}
