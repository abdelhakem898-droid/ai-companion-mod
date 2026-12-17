package com.djelloul.aicompanion.ai.task;

import com.djelloul.aicompanion.config.CompanionConfig;
import com.djelloul.aicompanion.entity.AICompanionEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.phys.Vec3;

public class FollowOwnerTask implements AITask {
    private int stuckCounter = 0;
    private BlockPos lastPos;
    private int lastPosTick = 0;

    @Override
    public String getName() {
        return "follow_owner";
    }

    @Override
    public int getPriority() {
        return 10; // High priority
    }

    @Override
    public void onStart(AICompanionEntity companion) {
        companion.setFollowing(true);
        stuckCounter = 0;
        lastPos = companion.blockPosition();
        lastPosTick = 0;
    }

    @Override
    public void tick(AICompanionEntity companion) {
        var owner = companion.getOwner();
        if (owner == null || !owner.isAlive()) {
            return; // Will finish naturally
        }

        double distance = companion.distanceTo(owner);
        double followDist = CompanionConfig.COMMON.followDistance.get();

        if (distance > followDist + 2.0) {
            // Too far - pathfind to owner
            PathNavigation nav = companion.getNavigation();
            if (!nav.moveTo(owner, 1.2)) {
                // Can't pathfind, try teleport
                if (distance > CompanionConfig.COMMON.maxFollowDistance.get()) {
                    companion.teleportToOwner(owner);
                }
            }

            // Check if stuck
            BlockPos currentPos = companion.blockPosition();
            if (currentPos.equals(lastPos)) {
                stuckCounter++;
                if (stuckCounter > 40) { // Stuck for 2 seconds
                    companion.teleportToOwner(owner);
                    stuckCounter = 0;
                }
            } else {
                stuckCounter = 0;
                lastPos = currentPos;
            }
        } else if (distance < followDist - 1.0) {
            // Too close - back off slightly
            Vec3 away = companion.position().subtract(owner.position()).normalize().scale(0.5);
            companion.getNavigation().moveTo(companion.getX() + away.x, companion.getY(), companion.getZ() + away.z, 0.8);
        } else {
            // Good distance - stop moving
            companion.getNavigation().stop();
        }
    }

    @Override
    public void onFinish(AICompanionEntity companion) {
        companion.setFollowing(false);
        companion.getNavigation().stop();
    }

    @Override
    public boolean isFinished() {
        // Never finishes on its own - only interrupted by other commands
        return false;
    }

    @Override
    public boolean conflictsWith(AITask other) {
        return other.getName().equals("attack_target") ||
               other.getName().equals("farm_crops") ||
               other.getName().equals("mine_ores") ||
               other.getName().equals("build_structure") ||
               other.getName().equals("deposit_items") ||
               other.getName().equals("patrol") ||
               other.getName().equals("guard");
    }
}