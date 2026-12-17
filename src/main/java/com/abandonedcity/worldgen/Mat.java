package com.abandonedcity.worldgen;

import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoorHingeSide;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.SlabType;

/** Block state helpers (orientation, connections) for blocks that never get neighbour updates in worldgen. */
public final class Mat {
    private Mat() {}

    public static final BlockState AIR = Blocks.AIR.defaultBlockState();

    public static BlockState s(Block b) {
        return b.defaultBlockState();
    }

    public static BlockState stairs(Block b, Direction facing, boolean top) {
        return b.defaultBlockState()
                .setValue(BlockStateProperties.HORIZONTAL_FACING, facing)
                .setValue(BlockStateProperties.HALF, top ? Half.TOP : Half.BOTTOM);
    }

    public static BlockState slab(Block b, boolean top) {
        return b.defaultBlockState().setValue(BlockStateProperties.SLAB_TYPE, top ? SlabType.TOP : SlabType.BOTTOM);
    }

    /** Glass pane / iron bars / fence running along X (true) or Z (false). */
    public static BlockState thin(Block b, boolean alongX) {
        BlockState st = b.defaultBlockState();
        if (alongX) {
            return st.setValue(BlockStateProperties.EAST, true).setValue(BlockStateProperties.WEST, true);
        }
        return st.setValue(BlockStateProperties.NORTH, true).setValue(BlockStateProperties.SOUTH, true);
    }

    public static BlockState log(Block b, Direction.Axis axis) {
        return b.defaultBlockState().setValue(BlockStateProperties.AXIS, axis);
    }

    public static BlockState trapdoor(Block b, Direction facing, boolean open, boolean top) {
        return b.defaultBlockState()
                .setValue(BlockStateProperties.HORIZONTAL_FACING, facing)
                .setValue(BlockStateProperties.OPEN, open)
                .setValue(BlockStateProperties.HALF, top ? Half.TOP : Half.BOTTOM);
    }

    public static BlockState door(Block b, Direction facing, boolean upper, boolean open) {
        return b.defaultBlockState()
                .setValue(BlockStateProperties.HORIZONTAL_FACING, facing)
                .setValue(BlockStateProperties.DOUBLE_BLOCK_HALF, upper ? DoubleBlockHalf.UPPER : DoubleBlockHalf.LOWER)
                .setValue(BlockStateProperties.DOOR_HINGE, DoorHingeSide.LEFT)
                .setValue(BlockStateProperties.OPEN, open);
    }

    public static BlockState bed(Block b, Direction facing, boolean head) {
        return b.defaultBlockState()
                .setValue(BlockStateProperties.HORIZONTAL_FACING, facing)
                .setValue(BlockStateProperties.BED_PART, head ? BedPart.HEAD : BedPart.FOOT);
    }

    public static BlockState vine(Direction face) {
        BlockState st = Blocks.VINE.defaultBlockState();
        switch (face) {
            case NORTH: return st.setValue(BlockStateProperties.NORTH, true);
            case SOUTH: return st.setValue(BlockStateProperties.SOUTH, true);
            case EAST: return st.setValue(BlockStateProperties.EAST, true);
            default: return st.setValue(BlockStateProperties.WEST, true);
        }
    }

    public static BlockState leaves(Block b) {
        return b.defaultBlockState().setValue(BlockStateProperties.PERSISTENT, true);
    }

    public static BlockState ladder(Direction facing) {
        return Blocks.LADDER.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, facing);
    }

    public static BlockState facing(Block b, Direction facing) {
        return b.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, facing);
    }

    public static BlockState hangingLantern() {
        return Blocks.LANTERN.defaultBlockState().setValue(BlockStateProperties.HANGING, true);
    }

    public static BlockState water() {
        return Blocks.WATER.defaultBlockState();
    }

    // ---------------------------------------------------------------- directions

    public static final Direction[] HORIZ = {Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST};

    // ---------------------------------------------------------------- palettes

    public static final Block[] CAR_COLORS = {
            Blocks.WHITE_CONCRETE, Blocks.LIGHT_GRAY_CONCRETE, Blocks.GRAY_CONCRETE, Blocks.RED_CONCRETE,
            Blocks.BLUE_CONCRETE, Blocks.YELLOW_CONCRETE, Blocks.GREEN_CONCRETE, Blocks.BLACK_CONCRETE,
            Blocks.ORANGE_CONCRETE, Blocks.CYAN_CONCRETE
    };

    public static final Block[] BEDS = {Blocks.RED_BED, Blocks.BLUE_BED, Blocks.WHITE_BED, Blocks.GRAY_BED, Blocks.GREEN_BED};

    /** Random weathered ground-clutter "rubble" block. */
    public static BlockState rubble(float r) {
        if (r < 0.30f) return Blocks.COBBLESTONE.defaultBlockState();
        if (r < 0.50f) return Blocks.GRAVEL.defaultBlockState();
        if (r < 0.65f) return Blocks.LIGHT_GRAY_CONCRETE.defaultBlockState();
        if (r < 0.78f) return Blocks.MOSSY_COBBLESTONE.defaultBlockState();
        if (r < 0.90f) return Blocks.ANDESITE.defaultBlockState();
        return Blocks.CRACKED_STONE_BRICKS.defaultBlockState();
    }
}
