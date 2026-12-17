package com.djelloul.aicompanion.ai.blueprint;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;

public class BlueprintManager {
    private static Blueprint defaultBlueprint;

    static {
        initializeDefaultBlueprint();
    }

    private static void initializeDefaultBlueprint() {
        defaultBlueprint = new Blueprint("simple_house");

        // Simple 5x5 house foundation
        for (int x = 0; x < 5; x++) {
            for (int z = 0; z < 5; z++) {
                defaultBlueprint.addBlock(new BlockPos(x, 0, z), Blocks.COBBLESTONE.defaultBlockState());
            }
        }

        // Walls (3 blocks high)
        for (int y = 1; y <= 3; y++) {
            for (int x = 0; x < 5; x++) {
                for (int z = 0; z < 5; z++) {
                    if (x == 0 || x == 4 || z == 0 || z == 4) {
                        if (!(y == 2 && x == 2 && z == 0)) { // Door opening
                            defaultBlueprint.addBlock(new BlockPos(x, y, z), Blocks.STONE_BRICKS.defaultBlockState());
                        }
                    }
                }
            }
        }

        // Roof
        for (int x = 0; x < 5; x++) {
            for (int z = 0; z < 5; z++) {
                defaultBlueprint.addBlock(new BlockPos(x, 4, z), Blocks.DARK_OAK_STAIRS.defaultBlockState());
            }
        }

        // Door
        defaultBlueprint.addBlock(new BlockPos(2, 1, 0), Blocks.OAK_DOOR.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.SOUTH));
        defaultBlueprint.addBlock(new BlockPos(2, 2, 0), Blocks.OAK_DOOR.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.SOUTH).setValue(BlockStateProperties.DOOR_HALF, DoubleBlockHalf.UPPER));
    }

    public static Blueprint getDefaultBlueprint() {
        return defaultBlueprint;
    }

    public static void registerBlueprint(Blueprint blueprint) {
        // Future: registry for multiple blueprints
    }
}