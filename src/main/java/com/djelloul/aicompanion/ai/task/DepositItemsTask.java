package com.djelloul.aicompanion.ai.task;

import com.djelloul.aicompanion.entity.AICompanionEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;
import net.minecraft.world.level.block.entity.ShulkerBoxBlockEntity;
import net.minecraft.world.level.block.entity.ContainerBlockEntity;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemHandlerHelper;

public class DepositItemsTask implements AITask {
    private BlockPos targetContainer = null;
    private int depositCooldown = 0;

    @Override
    public String getName() {
        return "deposit_items";
    }

    @Override
    public int getPriority() {
        return 3;
    }

    @Override
    public void onStart(AICompanionEntity companion) {
        targetContainer = companion.getTargetBlockPos();
        if (targetContainer == null) {
            targetContainer = findContainer(companion);
            if (targetContainer != null) {
                companion.setTargetBlockPos(targetContainer);
            }
        }
    }

    @Override
    public void tick(AICompanionEntity companion) {
        if (targetContainer == null) {
            return;
        }

        double distance = companion.distanceToSqr(net.minecraft.world.phys.Vec3.atCenterOf(targetContainer));

        if (distance > 4.0) {
            PathNavigation nav = companion.getNavigation();
            nav.moveTo(targetContainer.getX() + 0.5, targetContainer.getY(), targetContainer.getZ() + 0.5, 1.0);
        } else {
            if (depositCooldown <= 0) {
                depositItems(companion, targetContainer);
                depositCooldown = 20;
            } else {
                depositCooldown--;
            }
        }
    }

    private void depositItems(AICompanionEntity companion, BlockPos containerPos) {
        var blockEntity = companion.level().getBlockEntity(containerPos);
        if (!(blockEntity instanceof Container container)) {
            return;
        }

        container.getCapability(net.minecraftforge.common.capabilities.ForgeCapabilities.ITEM_HANDLER).ifPresent(handler -> {
            // Deposit all items except equipment and tools
            for (int i = 0; i < companion.getCompanionInventory().getSlots(); i++) {
                ItemStack stack = companion.getCompanionInventory().getStackInSlot(i);
                if (stack.isEmpty()) continue;

                // Skip equipment
                if (isEquipment(stack)) continue;

                ItemStack remaining = stack.copy();
                for (int slot = 0; slot < handler.getSlots() && !remaining.isEmpty(); slot++) {
                    remaining = handler.insertItem(slot, remaining, false);
                }

                int deposited = stack.getCount() - remaining.getCount();
                if (deposited > 0) {
                    companion.getCompanionInventory().extractItem(stack.getItem(), deposited, false);
                }
            }
        });
    }

    private boolean isEquipment(ItemStack stack) {
        return stack.getItem() instanceof net.minecraft.world.item.SwordItem ||
               stack.getItem() instanceof net.minecraft.world.item.PickaxeItem ||
               stack.getItem() instanceof net.minecraft.world.item.AxeItem ||
               stack.getItem() instanceof net.minecraft.world.item.ShovelItem ||
               stack.getItem() instanceof net.minecraft.world.item.HoeItem ||
               stack.getItem() instanceof net.minecraft.world.item.ArmorItem ||
               stack.getItem() instanceof net.minecraft.world.item.BowItem ||
               stack.getItem() instanceof net.minecraft.world.item.CrossbowItem;
    }

    private BlockPos findContainer(AICompanionEntity companion) {
        BlockPos pos = companion.blockPosition();
        int range = 16;

        for (int x = -range; x <= range; x++) {
            for (int z = -range; z <= range; z++) {
                for (int y = -4; y <= 4; y++) {
                    BlockPos checkPos = pos.offset(x, y, z);
                    var blockEntity = companion.level().getBlockEntity(checkPos);
                    if (blockEntity instanceof ChestBlockEntity ||
                        blockEntity instanceof BarrelBlockEntity ||
                        blockEntity instanceof ShulkerBoxBlockEntity) {
                        return checkPos;
                    }
                }
            }
        }
        return null;
    }

    @Override
    public void onFinish(AICompanionEntity companion) {
        targetContainer = null;
        companion.setTargetBlockPos(null);
    }

    @Override
    public boolean isFinished() {
        return targetContainer == null || companion.getCompanionInventory().getItems().stream().allMatch(ItemStack::isEmpty);
    }

    @Override
    public boolean conflictsWith(AITask other) {
        return other.getName().equals("attack_target") ||
               other.getName().equals("farm_crops") ||
               other.getName().equals("mine_ores");
    }
}