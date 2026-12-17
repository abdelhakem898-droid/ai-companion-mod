package com.djelloul.aicompanion.ai.task;

import com.djelloul.aicompanion.entity.AICompanionEntity;
import com.djelloul.aicompanion.ai.blueprint.Blueprint;
import com.djelloul.aicompanion.ai.blueprint.BlueprintManager;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

public class BuildStructureTask implements AITask {
    private Blueprint currentBlueprint = null;
    private int currentBlockIndex = 0;
    private int placeCooldown = 0;

    @Override
    public String getName() {
        return "build_structure";
    }

    @Override
    public int getPriority() {
        return 4;
    }

    @Override
    public void onStart(AICompanionEntity companion) {
        // Load blueprint from manager or create default
        currentBlueprint = BlueprintManager.getDefaultBlueprint();
        currentBlockIndex = 0;
    }

    @Override
    public void tick(AICompanionEntity companion) {
        if (currentBlueprint == null || currentBlockIndex >= currentBlueprint.getBlocks().size()) {
            return; // Done or no blueprint
        }

        var blockData = currentBlueprint.getBlocks().get(currentBlockIndex);
        BlockPos targetPos = companion.getHomePos().offset(blockData.pos());

        double distance = companion.distanceToSqr(net.minecraft.world.phys.Vec3.atCenterOf(targetPos));

        if (distance > 4.0) {
            PathNavigation nav = companion.getNavigation();
            nav.moveTo(targetPos.getX() + 0.5, targetPos.getY(), targetPos.getZ() + 0.5, 1.0);
        } else {
            if (placeCooldown <= 0) {
                placeBlock(companion, targetPos, blockData);
                placeCooldown = 10;
                currentBlockIndex++;
            } else {
                placeCooldown--;
            }
        }
    }

    private void placeBlock(AICompanionEntity companion, BlockPos pos, Blueprint.BlockData blockData) {
        BlockState state = blockData.state();
        Block block = state.getBlock();

        // Check if we have the block in inventory
        ItemStack blockItem = block.asItem().getDefaultInstance();
        if (companion.getCompanionInventory().hasItem(blockItem)) {
            if (companion.level().setBlock(pos, state, 3)) {
                companion.getCompanionInventory().extractItem(blockItem.getItem(), 1, false);
                companion.swing(companion.getUsedItemHand());
            }
        } else {
            // Try to find similar block
            ItemStack alternative = findAlternativeBlock(companion, block);
            if (!alternative.isEmpty()) {
                if (companion.level().setBlock(pos, alternative.getBlock().defaultBlockState(), 3)) {
                    companion.getCompanionInventory().extractItem(alternative.getItem(), 1, false);
                    companion.swing(companion.getUsedItemHand());
                }
            }
        }
    }

    private ItemStack findAlternativeBlock(AICompanionEntity companion, Block target) {
        for (int i = 0; i < companion.getCompanionInventory().getSlots(); i++) {
            ItemStack stack = companion.getCompanionInventory().getStackInSlot(i);
            if (stack.getBlock() != null && stack.getBlock() != Blocks.AIR) {
                return stack;
            }
        }
        return ItemStack.EMPTY;
    }

    @Override
    public void onFinish(AICompanionEntity companion) {
        currentBlueprint = null;
        currentBlockIndex = 0;
    }

    @Override
    public boolean isFinished() {
        return currentBlueprint == null || currentBlockIndex >= currentBlueprint.getBlocks().size();
    }

    @Override
    public boolean conflictsWith(AITask other) {
        return other.getName().equals("attack_target") ||
               other.getName().equals("farm_crops") ||
               other.getName().equals("mine_ores") ||
               other.getName().equals("follow_owner");
    }
}