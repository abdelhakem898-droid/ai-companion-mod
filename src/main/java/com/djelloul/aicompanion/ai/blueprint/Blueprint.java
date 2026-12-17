package com.djelloul.aicompanion.ai.blueprint;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import java.util.List;
import java.util.ArrayList;

public class Blueprint {
    private final String name;
    private final List<BlockData> blocks = new ArrayList<>();

    public Blueprint(String name) {
        this.name = name;
    }

    public void addBlock(BlockPos pos, BlockState state) {
        blocks.add(new BlockData(pos, state));
    }

    public List<BlockData> getBlocks() {
        return blocks;
    }

    public String getName() {
        return name;
    }

    public static class BlockData {
        private final BlockPos pos;
        private final BlockState state;

        public BlockData(BlockPos pos, BlockState state) {
            this.pos = pos;
            this.state = state;
        }

        public BlockPos pos() { return pos; }
        public BlockState state() { return state; }
    }
}