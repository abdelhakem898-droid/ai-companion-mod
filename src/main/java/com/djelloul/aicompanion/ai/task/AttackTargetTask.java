package com.djelloul.aicompanion.ai.task;

import com.djelloul.aicompanion.compat.EpicFightCompat;
import com.djelloul.aicompanion.compat.PunchyCompat;
import com.djelloul.aicompanion.entity.AICompanionEntity;
import com.djelloul.aicompanion.config.CompanionConfig;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;

public class AttackTargetTask implements AITask {
    private int attackCooldown = 0;

    @Override
    public String getName() {
        return "attack_target";
    }

    @Override
    public int getPriority() {
        return 15; // Highest priority
    }

    @Override
    public void onStart(AICompanionEntity companion) {
        companion.setAttacking(true);
        attackCooldown = 0;
    }

    @Override
    public void tick(AICompanionEntity companion) {
        LivingEntity target = companion.getAttackTargetEntity();
        if (target == null || !target.isAlive()) {
            return; // Will finish
        }

        double distance = companion.distanceTo(target);
        double reach = companion.getAttributeValue(Attributes.ATTACK_RANGE) != 0 ? companion.getAttributeValue(Attributes.ATTACK_RANGE) + 0.5 : 3.0;

        // Check which combat mod is active
        boolean useEpicFight = EpicFightCompat.isAvailable() && EpicFightCompat.hasCapabilities(companion);
        boolean usePunchy = PunchyCompat.isAvailable() && PunchyCompat.hasCapabilities(companion);

        if (distance <= reach) {
            // In range - attack
            if (attackCooldown <= 0) {
                if (useEpicFight) {
                    performEpicFightAttack(companion, target);
                } else if (usePunchy) {
                    performPunchyAttack(companion, target);
                } else {
                    performVanillaAttack(companion, target);
                }
                attackCooldown = calculateAttackCooldown(companion);
            } else {
                attackCooldown--;
            }

            // Face target
            companion.getLookControl().setLookAt(target, 30.0f, 30.0f);
        } else {
            // Move to target
            companion.getNavigation().moveTo(target, 1.3);
            attackCooldown = Math.max(0, attackCooldown - 1);
        }
    }

    private void performVanillaAttack(AICompanionEntity companion, LivingEntity target) {
        companion.swing(companion.getUsedItemHand());
        companion.doHurtTarget(target);
        companion.playSound(companion.getAttackSound(), 1.0f, 1.0f);
    }

    private void performEpicFightAttack(AICompanionEntity companion, LivingEntity target) {
        // Use Epic Fight's combat system
        // Set attack target in Epic Fight
        EpicFightCompat.setAttackTarget(companion, target);

        // Execute combo attack based on current combo
        int combo = EpicFightCompat.getCombo(companion);
        if (combo <= 0) {
            combo = 1;
        }

        // Try to execute skill based on weapon type
        ItemStack mainHand = companion.getMainHandItem();
        String skillName = getSkillForWeapon(mainHand, combo);

        if (!skillName.isEmpty()) {
            EpicFightCompat.executeSkill(companion, skillName);
        } else {
            // Fallback to basic attack animation
            EpicFightCompat.playAnimation(companion, "attack_" + combo, true);
            companion.doHurtTarget(target);
        }

        // Apply combo damage multiplier
        float damageMultiplier = EpicFightCompat.getComboDamageMultiplier(companion);
        // Damage is handled by Epic Fight's capability
    }

    private void performPunchyAttack(AICompanionEntity companion, LivingEntity target) {
        // Use Punchy's combo system
        int combo = PunchyCompat.getCombo(companion);

        // Execute move based on combo
        String moveName;
        if (combo <= 1) {
            moveName = "punch";
        } else if (combo <= 2) {
            moveName = "punch";
        } else if (combo <= 3) {
            moveName = "kick";
        } else if (combo <= 4) {
            moveName = "uppercut";
        } else {
            moveName = "spin_kick";
        }

        // Execute the move
        PunchyCompat.executeMove(companion, moveName);

        // Apply damage with combo multiplier
        float multiplier = PunchyCompat.getComboDamageMultiplier(companion);
        companion.doHurtTarget(target);
    }

    private String getSkillForWeapon(ItemStack weapon, int combo) {
        if (weapon.isEmpty()) return "";

        String weaponType = weapon.getItem().getDescriptionId();

        if (weaponType.contains("sword")) {
            return switch (combo) {
                case 1 -> "slash";
                case 2 -> "double_slash";
                case 3 -> "whirlwind";
                default -> "finisher";
            };
        } else if (weaponType.contains("axe")) {
            return switch (combo) {
                case 1 -> "chop";
                case 2 -> "heavy_chop";
                case 3 -> "ground_slam";
                default -> "executioner";
            };
        } else if (weaponType.contains("spear") || weaponType.contains("trident")) {
            return switch (combo) {
                case 1 -> "thrust";
                case 2 -> "double_thrust";
                case 3 -> "whirlwind_thrust";
                default -> "impale";
            };
        } else if (weaponType.contains("fist") || weaponType.contains("knuckle") || weapon.isEmpty()) {
            return switch (combo) {
                case 1 -> "punch";
                case 2 -> "double_punch";
                case 3 -> "uppercut";
                default -> "rapid_fists";
            };
        }

        return "";
    }

    private int calculateAttackCooldown(AICompanionEntity companion) {
        float attackSpeed = companion.getAttributeValue(Attributes.ATTACK_SPEED);
        return Math.max(1, (int) (20.0 / attackSpeed));
    }

    @Override
    public void onFinish(AICompanionEntity companion) {
        companion.setAttacking(false);
        companion.setAttackTarget(null);
        companion.setEpicFightCombo(0);
    }

    @Override
    public boolean isFinished() {
        return false; // Runs until target dead or command changed
    }

    @Override
    public boolean conflictsWith(AITask other) {
        return other.getName().equals("follow_owner") ||
               other.getName().equals("farm_crops") ||
               other.getName().equals("mine_ores") ||
               other.getName().equals("build_structure") ||
               other.getName().equals("deposit_items") ||
               other.getName().equals("patrol");
    }
}