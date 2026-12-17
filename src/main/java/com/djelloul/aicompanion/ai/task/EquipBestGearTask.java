package com.djelloul.aicompanion.ai.task;

import com.djelloul.aicompanion.entity.AICompanionEntity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.PickaxeItem;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.Tiers;
import net.minecraft.tags.ItemTags;

public class EquipBestGearTask implements AITask {

    @Override
    public String getName() {
        return "equip_best";
    }

    @Override
    public int getPriority() {
        return 1;
    }

    @Override
    public void onStart(AICompanionEntity companion) {
        equipBestSword(companion);
        equipBestPickaxe(companion);
        equipBestArmor(companion);
    }

    @Override
    public void tick(AICompanionEntity companion) {
        // One-time task
    }

    @Override
    public void onFinish(AICompanionEntity companion) {}

    @Override
    public boolean isFinished() {
        return true; // Runs once
    }

    @Override
    public boolean conflictsWith(AITask other) {
        return false;
    }

    private void equipBestSword(AICompanionEntity companion) {
        ItemStack bestSword = ItemStack.EMPTY;
        int bestDamage = 0;

        // Check current
        ItemStack current = companion.getMainHandItem();
        if (current.getItem() instanceof SwordItem sword) {
            bestDamage = (int) sword.getTier().getAttackDamageBonus();
            bestSword = current;
        }

        // Check inventory
        for (int i = 0; i < companion.getCompanionInventory().getSlots(); i++) {
            ItemStack stack = companion.getCompanionInventory().getStackInSlot(i);
            if (stack.getItem() instanceof SwordItem sword) {
                int damage = (int) sword.getTier().getAttackDamageBonus();
                if (damage > bestDamage) {
                    bestDamage = damage;
                    bestSword = stack;
                }
            }
        }

        if (!bestSword.isEmpty() && bestSword != current) {
            companion.setItemSlot(EquipmentSlot.MAINHAND, bestSword.copy());
            if (current != bestSword) {
                companion.getCompanionInventory().insertItem(current);
            }
            companion.getCompanionInventory().extractItem(bestSword.getItem(), 1, false);
        }
    }

    private void equipBestPickaxe(AICompanionEntity companion) {
        // Only if not holding sword and we need mining
        ItemStack current = companion.getMainHandItem();
        if (current.getItem() instanceof SwordItem) return;

        ItemStack bestPickaxe = ItemStack.EMPTY;
        int bestSpeed = 0;

        for (int i = 0; i < companion.getCompanionInventory().getSlots(); i++) {
            ItemStack stack = companion.getCompanionInventory().getStackInSlot(i);
            if (stack.getItem() instanceof PickaxeItem pickaxe) {
                int speed = (int) (pickaxe.getTier().getSpeed() * 10);
                if (speed > bestSpeed) {
                    bestSpeed = speed;
                    bestPickaxe = stack;
                }
            }
        }

        if (!bestPickaxe.isEmpty()) {
            companion.setItemSlot(EquipmentSlot.MAINHAND, bestPickaxe.copy());
            companion.getCompanionInventory().extractItem(bestPickaxe.getItem(), 1, false);
        }
    }

    private void equipBestArmor(AICompanionEntity companion) {
        EquipmentSlot[] armorSlots = {
            EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET
        };

        for (EquipmentSlot slot : armorSlots) {
            ItemStack current = companion.getItemBySlot(slot);
            ItemStack bestArmor = current;
            int bestProtection = getArmorProtection(current);

            for (int i = 0; i < companion.getCompanionInventory().getSlots(); i++) {
                ItemStack stack = companion.getCompanionInventory().getStackInSlot(i);
                if (stack.getItem() instanceof ArmorItem armor && armor.getSlot() == slot.getType()) {
                    int protection = armor.getDefense() + armor.getToughness();
                    if (protection > bestProtection) {
                        bestProtection = protection;
                        bestArmor = stack;
                    }
                }
            }

            if (bestArmor != current && !bestArmor.isEmpty()) {
                companion.setItemSlot(slot, bestArmor.copy());
                companion.getCompanionInventory().extractItem(bestArmor.getItem(), 1, false);
                if (!current.isEmpty()) {
                    companion.getCompanionInventory().insertItem(current);
                }
            }
        }
    }

    private int getArmorProtection(ItemStack stack) {
        if (stack.getItem() instanceof ArmorItem armor) {
            return armor.getDefense() + armor.getToughness();
        }
        return 0;
    }
}