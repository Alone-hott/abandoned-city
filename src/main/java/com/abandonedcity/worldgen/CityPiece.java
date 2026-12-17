package com.abandonedcity.worldgen;

import com.abandonedcity.AbandonedCityMod;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;

/** One 30x30 city cell (road strips + one lot), or one segment of the terrain-blending skirt. */
public class CityPiece extends StructurePiece {
    private static final int DEPTH_BELOW = 40;

    private final int gi, gj, pw, pd, baseY, type, cityOx, cityOz;
    private final long citySeed;

    public CityPiece(int gi, int gj, int ox, int oz, int pw, int pd, int baseY, int type,
                     int cityOx, int cityOz, long citySeed) {
        super(AbandonedCityMod.CITY_PIECE.get(), 0, makeBox(ox, oz, pw, pd, baseY, type));
        this.gi = gi;
        this.gj = gj;
        this.pw = pw;
        this.pd = pd;
        this.baseY = baseY;
        this.type = type;
        this.cityOx = cityOx;
        this.cityOz = cityOz;
        this.citySeed = citySeed;
    }

    public CityPiece(CompoundTag tag) {
        super(AbandonedCityMod.CITY_PIECE.get(), tag);
        this.gi = tag.getInt("gi");
        this.gj = tag.getInt("gj");
        this.pw = tag.getInt("pw");
        this.pd = tag.getInt("pd");
        this.baseY = tag.getInt("baseY");
        this.type = tag.getInt("lot");
        this.cityOx = tag.getInt("cityOx");
        this.cityOz = tag.getInt("cityOz");
        this.citySeed = tag.getLong("citySeed");
    }

    private static BoundingBox makeBox(int ox, int oz, int pw, int pd, int baseY, int type) {
        int top = (type == Layout.SKIRT_TYPE) ? 40 : Layout.heightOf(type);
        return new BoundingBox(ox, baseY - DEPTH_BELOW, oz, ox + pw - 1, baseY + top, oz + pd - 1);
    }

    @Override
    protected void addAdditionalSaveData(StructurePieceSerializationContext ctx, CompoundTag tag) {
        tag.putInt("gi", gi);
        tag.putInt("gj", gj);
        tag.putInt("pw", pw);
        tag.putInt("pd", pd);
        tag.putInt("baseY", baseY);
        tag.putInt("lot", type);
        tag.putInt("cityOx", cityOx);
        tag.putInt("cityOz", cityOz);
        tag.putLong("citySeed", citySeed);
    }

    @Override
    public void postProcess(WorldGenLevel level, StructureManager structures, ChunkGenerator gen,
                            RandomSource random, BoundingBox chunkBox, ChunkPos chunkPos, BlockPos pivot) {
        int ox = boundingBox.minX();
        int oz = boundingBox.minZ();
        long seed = Canvas.mix(citySeed ^ (gi * 73856093L) ^ (gj * 19349663L) ^ 0x1234567L);
        Canvas c = new Canvas(level, chunkBox, ox, baseY, oz, seed, citySeed);
        int top = boundingBox.maxY() - baseY;

        if (type == Layout.SKIRT_TYPE) {
            Terrain.skirt(c, pw, pd, cityOx - ox, cityOz - oz, top);
            return;
        }

        Terrain.prepare(c, pw, pd, top);
        Roads.render(c, pw, pd, gi, gj);

        if (type == Layout.ROAD_ONLY) return;
        int x0 = Layout.ROAD, z0 = Layout.ROAD;
        switch (type) {
            case Layout.PLAZA -> PlazaGen.generate(c, x0, z0, gi == Layout.N / 2 && gj == Layout.N / 2);
            case Layout.TOWER -> BuildingGen.generate(c, x0, z0, BuildingGen.Kind.TOWER);
            case Layout.APARTMENT -> BuildingGen.generate(c, x0, z0, BuildingGen.Kind.APARTMENT);
            case Layout.SHOP -> BuildingGen.generate(c, x0, z0, BuildingGen.Kind.SHOP);
            case Layout.HOUSE -> HouseGen.generate(c, x0, z0);
            case Layout.PARK -> ParkGen.generate(c, x0, z0);
            case Layout.PARKING -> ParkingGen.generate(c, x0, z0);
            case Layout.RUBBLE -> RubbleGen.generate(c, x0, z0);
            case Layout.GAS -> GasGen.generate(c, x0, z0);
            default -> {}
        }
    }
}
