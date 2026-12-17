package com.djelloul.aicompanion.ai.task;

import com.djelloul.aicompanion.entity.AICompanionEntity;
import com.djelloul.aicompanion.config.CompanionConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.Tiers;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;

public class MineOresTask implements AITask {
    private BlockPos targetOre = null;
    private int mineCooldown = 0;
    private int toolCheckCooldown = 0;

    @Override
    public String getName() {
        return "mine_ores";
    }

    @Override
    public int getPriority() {
        return 5;
    }

    @Override
    public void onStart(AICompanionEntity companion) {
        companion.setMining(true);
        targetOre = companion.getTargetBlockPos();
        ensureMiningTool(companion);
    }

    @Override
    public void tick(AICompanionEntity companion) {
        if (targetOre == null) {
            targetOre = findMineableOre(companion);
            if (targetOre == null) return;
            companion.setTargetBlockPos(targetOre);
        }

        double distance = companion.distanceToSqr(net.minecraft.world.phys.Vec3.atCenterOf(targetOre));

        if (distance > 4.0) {
            PathNavigation nav = companion.getNavigation();
            nav.moveTo(targetOre.getX() + 0.5, targetOre.getY(), targetOre.getZ() + 0.5, 1.0);
        } else {
            BlockState state = companion.level().getBlockState(targetOre);
            if (isMineable(state)) {
                if (mineCooldown <= 0) {
                    mineBlock(companion, targetOre, state);
                    mineCooldown = calculateMineTime(companion, state);
                } else {
                    mineCooldown--;
                }
                // Face the block
                companion.getLookControl().setLookAt(
                        targetOre.getX() + 0.5, targetOre.getY() + 0.5, targetOre.getZ() + 0.5,
                        30.0f, 30.0f);
            } else {
                // No longer mineable
                targetOre = null;
                companion.setTargetBlockPos(null);
            }
        }

        // Periodically check for better tool
        if (toolCheckCooldown > 0) toolCheckCooldown--;
        else if (toolCheckCooldown == 0) {
            ensureMiningTool(companion);
            toolCheckCooldown = 200; // Every 10 seconds
        }
    }

    private void mineBlock(AICompanionEntity companion, BlockPos pos, BlockState state) {
        companion.level().destroyBlock(pos, true, companion);
        companion.swing(companion.getUsedItemHand());
        companion.playSound(state.getSoundType(companion.level(), pos, companion).getBreakSound(), 0.5f, 1.0f);

        // Damage the tool
        ItemStack tool = companion.getMainHandItem();
        if (tool.canPerformAction(net.minecraftforge.common.ToolActions.PICKAXE_DIG)) {
            tool.hurtAndBreak(1, companion, e -> e.broadcastBreakEvent(companion.getUsedItemHand()));
        }
    }

    private BlockPos findMineableOre(AICompanionEntity companion) {
        BlockPos pos = companion.blockPosition();
        int range = 16;

        for (int x = -range; x <= range; x++) {
            for (int z = -range; z <= range; z++) {
                for (int y = -16; y <= 16; y++) {
                    BlockPos checkPos = pos.offset(x, y, z);
                    BlockState state = companion.level().getBlockState(checkPos);
                    if (isMineable(state) && !isCommonStone(state)) {
                        return checkPos;
                    }
                }
            }
        }
        return null;
    }

    private boolean isMineable(BlockState state) {
        return state.is(BlockTags.MINEABLE_WITH_PICKAXE) &&
               state.getDestroySpeed(null, BlockPos.ZERO) > 0;
    }

    private boolean isCommonStone(BlockState state) {
        return state.is(Blocks.STONE) || state.is(Blocks.COBBLESTONE) ||
               state.is(Blocks.DEEPSLATE) || state.is(Blocks.COBBLED_DEEPSLATE) ||
               state.is(Blocks.BLACKSTONE) || state.is(Blocks.BASALT) ||
               state.is(Blocks.END_STONE) || state.is(Blocks.NETHERRACK);
    }

    private void ensureMiningTool(AICompanionEntity companion) {
        ItemStack mainHand = companion.getMainHandItem();
        if (mainHand.canPerformAction(net.minecraftforge.common.ToolActions.PICKAXE_DIG)) {
            return; // Already has pickaxe
        }

        // Find pickaxe in inventory
        for (int i = 0; i < companion.getCompanionInventory().getSlots(); i++) {
            ItemStack stack = companion.getCompanionInventory().getStackInSlot(i);
            if (stack.canPerformAction(net.minecraftforge.common.ToolActions.PICKAXE_DIG)) {
                companion.setItemSlot(net.minecraft.world.entity.EquipmentSlot.MAINHAND, stack.copy());
                companion.getCompanionInventory().extractItem(stack.getItem(), 1, false);
                return;
            }
        }

        // Craft basic pickaxe if materials available
        craftPickaxe(companion);
    }

    private void craftPickaxe(AICompanionEntity companion) {
        // Check for crafting materials
        int sticks = countItems(companion, Items.STICK);
        int ingots = countItems(companion, Items.IRON_INGOT) +
                     countItems(companion, Items.GOLD_INGOT) +
                     countItems(companion, Items.DIAMOND) * 3;

        if (sticks >= 2 && ingots >= 3) {
            // Extract materials
            extractItems(companion, Items.STICK, 2);
            if (countItems(companion, Items.DIAMOND) >= 3) {
                extractItems(companion, Items.DIAMOND, 3);
                companion.setItemSlot(net.minecraft.world.entity.EquipmentSlot.MAINHAND,
                        new ItemStack(Items.DIAMOND_PICKAXE));
            } else if (countItems(companion, Items.IRON_INGOT) >= 3) {
                extractItems(companion, Items.IRON_INGOT, 3);
                companion.setItemSlot(net.minecraft.world.entity.EquipmentSlot.MAINHAND,
                        new ItemStack(Items.IRON_PICKAXE));
            } else if (countItems(companion, Items.GOLD_INGOT) >= 3) {
                extractItems(companion, Items.GOLD_INGOT, 3);
                companion.setItemSlot(net.minecraft.world.entity.EquipmentSlot.MAINHAND,
                        new ItemStack(Items.GOLDEN_PICKAXE));
            }
        }
    }

    private int countItems(AICompanionEntity companion, net.minecraft.world.item.Item item) {
        int count = 0;
        for (int i = 0; i < companion.getCompanionInventory().getSlots(); i++) {
            ItemStack stack = companion.getCompanionInventory().getStackInSlot(i);
            if (stack.is(item)) count += stack.getCount();
        }
        return count;
    }

    private void extractItems(AICompanionEntity companion, net.minecraft.world.item.Item item, int amount) {
        int remaining = amount;
        for (int i = 0; i < companion.getCompanionInventory().getSlots() && remaining > 0; i++) {
            ItemStack stack = companion.getCompanionInventory().getStackInSlot(i);
            if (stack.is(item)) {
                int take = Math.min(stack.getCount(), remaining);
                companion.getCompanionInventory().extractItem(item, take, false);
                remaining -= take;
            }
        }
    }

    private int calculateMineTime(AICompanionEntity companion, BlockState state) {
        float speed = companion.getMainHandItem().getDestroySpeed(state);
        float hardness = state.getDestroySpeed(companion.level(), BlockPos.ZERO);
        int time = Mth.ceil((hardness * 30) / speed);
        return Math.max(1, time);
    }

    @Override
    public void onFinish(AICompanionEntity companion) {
        companion.setMining(false);
        targetOre = null;
        companion.setTargetBlockPos(null);
    }

    @Override
    public boolean isFinished() {
        // We can't call findMineableOre here without companion, so just check if targetOre is null
        return targetOre == null;
    }

    @Override
    public boolean conflictsWith(AITask other) {
        return other.getName().equals("attack_target") ||
               other.getName().equals("farm_crops") ||
               other.getName().equals("build_structure") ||
               other.getName().equals("follow_owner");
    }
}