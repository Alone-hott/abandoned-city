package com.abandonedcity.worldgen;

import com.abandonedcity.AbandonedCityMod;
import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;

import java.util.Arrays;
import java.util.Optional;

public class CityStructure extends Structure {
    public static final Codec<CityStructure> CODEC = simpleCodec(CityStructure::new);

    public CityStructure(Structure.StructureSettings settings) {
        super(settings);
    }

    @Override
    protected Optional<GenerationStub> findGenerationPoint(GenerationContext ctx) {
        ChunkPos cp = ctx.chunkPos();
        int cx = cp.getMiddleBlockX();
        int cz = cp.getMiddleBlockZ();
        int half = Layout.CITY / 2;
        ChunkGenerator gen = ctx.chunkGenerator();

        // sample terrain on a 3x3 grid over the city footprint
        int[] hs = new int[9];
        int k = 0;
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                int x = cx + dx * (half - 8);
                int z = cz + dz * (half - 8);
                hs[k++] = gen.getFirstOccupiedHeight(x, z, Heightmap.Types.WORLD_SURFACE_WG,
                        ctx.heightAccessor(), ctx.randomState());
            }
        }
        int[] sorted = hs.clone();
        Arrays.sort(sorted);
        int min = sorted[0];
        int max = sorted[8];
        int sea = gen.getSeaLevel();
        // no cities in oceans/lakes or on extreme mountains
        if (min <= sea + 1) return Optional.empty();
        if (max - min > 30) return Optional.empty();
        final int base = sorted[4];

        final long citySeed = ctx.random().nextLong();
        final int cityOx = cx - half;
        final int cityOz = cz - half;

        return Optional.of(new GenerationStub(new BlockPos(cx, base, cz), builder -> {
            int n = Layout.N;
            // road + lot cells (the extra row/column closes the east / south road)
            for (int i = 0; i <= n; i++) {
                for (int j = 0; j <= n; j++) {
                    int pw = (i == n) ? Layout.ROAD : Layout.CELL;
                    int pd = (j == n) ? Layout.ROAD : Layout.CELL;
                    int type = Layout.lotType(i, j, citySeed);
                    builder.addPiece(new CityPiece(i, j, cityOx + i * Layout.CELL, cityOz + j * Layout.CELL,
                            pw, pd, base, type, cityOx, cityOz, citySeed));
                }
            }
            // terrain blending ring (north, south, west, east strips)
            int s = Layout.SKIRT;
            int c = Layout.CITY;
            builder.addPiece(new CityPiece(-1, 0, cityOx - s, cityOz - s, c + 2 * s, s, base,
                    Layout.SKIRT_TYPE, cityOx, cityOz, citySeed));
            builder.addPiece(new CityPiece(-1, 1, cityOx - s, cityOz + c, c + 2 * s, s, base,
                    Layout.SKIRT_TYPE, cityOx, cityOz, citySeed));
            builder.addPiece(new CityPiece(-1, 2, cityOx - s, cityOz, s, c, base,
                    Layout.SKIRT_TYPE, cityOx, cityOz, citySeed));
            builder.addPiece(new CityPiece(-1, 3, cityOx + c, cityOz, s, c, base,
                    Layout.SKIRT_TYPE, cityOx, cityOz, citySeed));
        }));
    }

    @Override
    public StructureType<?> type() {
        return AbandonedCityMod.CITY_TYPE.get();
    }
}
