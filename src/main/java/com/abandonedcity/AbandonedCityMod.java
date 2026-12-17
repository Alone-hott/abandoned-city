package com.abandonedcity;

import com.abandonedcity.worldgen.CityPiece;
import com.abandonedcity.worldgen.CityStructure;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

@Mod(AbandonedCityMod.MOD_ID)
public class AbandonedCityMod {
    public static final String MOD_ID = "abandonedcity";

    public static final DeferredRegister<StructureType<?>> STRUCTURE_TYPES =
            DeferredRegister.create(Registries.STRUCTURE_TYPE, MOD_ID);
    public static final DeferredRegister<StructurePieceType> PIECE_TYPES =
            DeferredRegister.create(Registries.STRUCTURE_PIECE, MOD_ID);

    public static final RegistryObject<StructureType<CityStructure>> CITY_TYPE =
            STRUCTURE_TYPES.register("abandoned_city", AbandonedCityMod::cityType);
    public static final RegistryObject<StructurePieceType> CITY_PIECE =
            PIECE_TYPES.register("city_piece", AbandonedCityMod::cityPiece);

    private static StructureType<CityStructure> cityType() {
        return () -> CityStructure.CODEC;
    }

    private static StructurePieceType cityPiece() {
        return (StructurePieceType.ContextlessType) CityPiece::new;
    }

    public AbandonedCityMod() {
        IEventBus bus = FMLJavaModLoadingContext.get().getModEventBus();
        STRUCTURE_TYPES.register(bus);
        PIECE_TYPES.register(bus);
    }
}
