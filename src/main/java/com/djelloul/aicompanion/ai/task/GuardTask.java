package com.djelloul.aicompanion.ai.task;

import com.djelloul.aicompanion.entity.AICompanionEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.targeting.TargetingConditions;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.phys.AABB;

import java.util.List;
import java.util.function.Predicate;

public class GuardTask implements AITask {
    private int scanCooldown = 0;

    @Override
    public String getName() {
        return "guard";
    }

    @Override
    public int getPriority() {
        return 8;
    }

    @Override
    public void onStart(AICompanionEntity companion) {
        companion.setWaiting(true);
        companion.getNavigation().stop();
    }

    @Override
    public void tick(AICompanionEntity companion) {
        if (scanCooldown > 0) {
            scanCooldown--;
            return;
        }

        scanCooldown = 20; // Scan every second

        // Look for hostile mobs near home position
        BlockPos homePos = companion.getHomePos() != null ? companion.getHomePos() : companion.blockPosition();
        AABB scanArea = new AABB(homePos).inflate(16.0);

        List<Monster> hostiles = companion.level().getEntitiesOfClass(Monster.class, scanArea,
                entity -> entity.isAlive() && entity.distanceToSqr(homePos.getX() + 0.5, homePos.getY(), homePos.getZ() + 0.5) <= 256.0);

        if (!hostiles.isEmpty()) {
            // Found enemy - switch to attack
            LivingEntity target = hostiles.get(0);
            companion.getBrain().addTask("attack_target");
            companion.setAttackTarget(target);
        }
    }

    @Override
    public void onFinish(AICompanionEntity companion) {
        companion.setWaiting(false);
    }

    @Override
    public boolean isFinished() {
        return false; // Guards indefinitely
    }

    @Override
    public boolean conflictsWith(AITask other) {
        return other.getName().equals("attack_target") ||
               other.getName().equals("farm_crops") ||
               other.getName().equals("mine_ores") ||
               other.getName().equals("build_structure") ||
               other.getName().equals("follow_owner") ||
               other.getName().equals("patrol");
    }
}