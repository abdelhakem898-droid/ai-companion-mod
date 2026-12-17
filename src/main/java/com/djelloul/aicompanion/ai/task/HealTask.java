package com.djelloul.aicompanion.ai.task;

import com.djelloul.aicompanion.entity.AICompanionEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.food.FoodProperties;

public class HealTask implements AITask {
    private int healCooldown = 0;

    @Override
    public String getName() {
        return "heal";
    }

    @Override
    public int getPriority() {
        return 12; // High priority but below attack
    }

    @Override
    public boolean shouldRun(AICompanionEntity companion) {
        return companion.getHealth() < companion.getMaxHealth() * 0.7;
    }

    @Override
    public void onStart(AICompanionEntity companion) {
        healCooldown = 0;
    }

    @Override
    public void tick(AICompanionEntity companion) {
        if (healCooldown > 0) {
            healCooldown--;
            return;
        }

        // Find food in inventory
        ItemStack food = findFood(companion);
        if (!food.isEmpty()) {
            eatFood(companion, food);
            healCooldown = 40; // 2 seconds between eating
        }
    }

    private ItemStack findFood(AICompanionEntity companion) {
        ItemStack bestFood = ItemStack.EMPTY;
        int bestNutrition = 0;

        for (int i = 0; i < companion.getCompanionInventory().getSlots(); i++) {
            ItemStack stack = companion.getCompanionInventory().getStackInSlot(i);
            if (stack.isEmpty()) continue;

            FoodProperties food = stack.getItem().getFoodProperties();
            if (food != null && food.getNutrition() > bestNutrition) {
                bestNutrition = food.getNutrition();
                bestFood = stack;
            }
        }

        return bestFood;
    }

    private void eatFood(AICompanionEntity companion, ItemStack food) {
        companion.setItemSlot(net.minecraft.world.entity.EquipmentSlot.MAINHAND, food.copy());
        companion.getCompanionInventory().extractItem(food.getItem(), 1, false);

        // Simulate eating
        companion.startUsingItem(net.minecraft.world.InteractionHand.MAIN_HAND);
        companion.playSound(net.minecraft.sounds.SoundEvents.PLAYER_BURP, 0.5f, 1.0f);

        // Heal
        float nutrition = food.getItem().getFoodProperties().getNutrition();
        companion.heal(nutrition * 0.5f); // Convert nutrition to health
    }

    @Override
    public void onFinish(AICompanionEntity companion) {
        // Restore held item if needed
    }

    @Override
    public boolean isFinished() {
        return false; // Runs when needed
    }

    @Override
    public boolean conflictsWith(AITask other) {
        return other.getName().equals("attack_target");
    }
}