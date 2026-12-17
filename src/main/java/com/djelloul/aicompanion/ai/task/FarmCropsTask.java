package com.djelloul.aicompanion.ai.task;

import com.djelloul.aicompanion.entity.AICompanionEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

public class FarmCropsTask implements AITask {
    private BlockPos targetCrop = null;
    private int harvestCooldown = 0;
    private int replantCooldown = 0;

    @Override
    public String getName() {
        return "farm_crops";
    }

    @Override
    public int getPriority() {
        return 5;
    }

    @Override
    public void onStart(AICompanionEntity companion) {
        companion.setFarming(true);
        targetCrop = companion.getTargetBlockPos();
    }

    @Override
    public void tick(AICompanionEntity companion) {
        if (targetCrop == null) {
            // Find new crop
            targetCrop = findMatureCrop(companion);
            if (targetCrop == null) return;
            companion.setTargetBlockPos(targetCrop);
        }

        double distance = companion.distanceToSqr(Vec3.atCenterOf(targetCrop));

        if (distance > 4.0) {
            // Move to crop
            PathNavigation nav = companion.getNavigation();
            nav.moveTo(targetCrop.getX() + 0.5, targetCrop.getY(), targetCrop.getZ() + 0.5, 1.0);
        } else {
            // At crop - harvest if mature
            BlockState state = companion.level().getBlockState(targetCrop);
            if (state.getBlock() instanceof CropBlock crop && crop.isMaxAge(state)) {
                if (harvestCooldown <= 0) {
                    harvestCrop(companion, targetCrop, crop, state);
                    harvestCooldown = 10; // 0.5 seconds
                } else {
                    harvestCooldown--;
                }
            } else {
                // Not mature anymore, find new one
                targetCrop = null;
                companion.setTargetBlockPos(null);
            }
        }

        // Replant if we have seeds
        if (replantCooldown > 0) replantCooldown--;
    }

    private void harvestCrop(AICompanionEntity companion, BlockPos pos, CropBlock crop, BlockState state) {
        // Break the crop
        companion.level().destroyBlock(pos, true, companion);
        companion.swing(companion.getUsedItemHand());

        // Try to replant if we have seeds
        ItemStack seeds = getSeedsForCrop(companion, crop);
        if (!seeds.isEmpty() && CompanionConfig.COMMON.autoFarm.get()) {
            if (replantCooldown <= 0) {
                BlockState newState = crop.getStateForAge(0);
                if (companion.level().setBlock(pos, newState, 3)) {
                    companion.getCompanionInventory().extractItem(seeds.getItem(), 1, false);
                    replantCooldown = 20;
                }
            }
        }
    }

    private BlockPos findMatureCrop(AICompanionEntity companion) {
        BlockPos pos = companion.blockPosition();
        int range = 16;

        for (int x = -range; x <= range; x++) {
            for (int z = -range; z <= range; z++) {
                for (int y = -4; y <= 4; y++) {
                    BlockPos checkPos = pos.offset(x, y, z);
                    BlockState state = companion.level().getBlockState(checkPos);
                    if (state.getBlock() instanceof CropBlock crop && crop.isMaxAge(state)) {
                        return checkPos;
                    }
                }
            }
        }
        return null;
    }

    private ItemStack getSeedsForCrop(AICompanionEntity companion, CropBlock crop) {
        // Check inventory for appropriate seeds
        for (int i = 0; i < companion.getCompanionInventory().getSlots(); i++) {
            ItemStack stack = companion.getCompanionInventory().getStackInSlot(i);
            if (isSeedForCrop(stack, crop)) {
                return stack;
            }
        }
        return ItemStack.EMPTY;
    }

    private boolean isSeedForCrop(ItemStack seed, CropBlock crop) {
        // Map crops to their seeds
        if (crop == Blocks.WHEAT) return seed.is(Items.WHEAT_SEEDS);
        if (crop == Blocks.CARROTS) return seed.is(Items.CARROT);
        if (crop == Blocks.POTATOES) return seed.is(Items.POTATO);
        if (crop == Blocks.BEETROOTS) return seed.is(Items.BEETROOT_SEEDS);
        if (crop == Blocks.NETHER_WART) return seed.is(Items.NETHER_WART);
        return false;
    }

    @Override
    public void onFinish(AICompanionEntity companion) {
        companion.setFarming(false);
        targetCrop = null;
        companion.setTargetBlockPos(null);
    }

    @Override
    public boolean isFinished() {
        // We can't call findMatureCrop here without companion, so just check if targetCrop is null
        return targetCrop == null;
    }

    @Override
    public boolean conflictsWith(AITask other) {
        return other.getName().equals("attack_target") ||
               other.getName().equals("mine_ores") ||
               other.getName().equals("build_structure") ||
               other.getName().equals("follow_owner");
    }

    // Need to access config
    private static final com.djelloul.aicompanion.config.CompanionConfig CompanionConfig =
            com.djelloul.aicompanion.config.CompanionConfig.COMMON;
}