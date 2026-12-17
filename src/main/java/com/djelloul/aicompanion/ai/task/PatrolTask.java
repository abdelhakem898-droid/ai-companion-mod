package com.djelloul.aicompanion.ai.task;

import com.djelloul.aicompanion.entity.AICompanionEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.util.RandomSource;

import java.util.ArrayList;
import java.util.List;

public class PatrolTask implements AITask {
    private final List<BlockPos> patrolPoints = new ArrayList<>();
    private int currentPointIndex = 0;
    private int waitTicks = 0;
    private boolean initialized = false;

    @Override
    public String getName() {
        return "patrol";
    }

    @Override
    public int getPriority() {
        return 2;
    }

    @Override
    public void onStart(AICompanionEntity companion) {
        if (!initialized) {
            generatePatrolPoints(companion);
            initialized = true;
        }
        currentPointIndex = 0;
    }

    @Override
    public void tick(AICompanionEntity companion) {
        if (patrolPoints.isEmpty()) return;

        BlockPos target = patrolPoints.get(currentPointIndex);
        double distance = companion.distanceToSqr(net.minecraft.world.phys.Vec3.atCenterOf(target));

        if (distance < 2.0) {
            // Reached point, wait a bit
            if (waitTicks <= 0) {
                currentPointIndex = (currentPointIndex + 1) % patrolPoints.size();
                waitTicks = 60 + companion.getRandom().nextInt(120); // 3-9 seconds
            } else {
                waitTicks--;
                companion.getNavigation().stop();
            }
        } else {
            PathNavigation nav = companion.getNavigation();
            nav.moveTo(target.getX() + 0.5, target.getY(), target.getZ() + 0.5, 1.0);
        }
    }

    private void generatePatrolPoints(AICompanionEntity companion) {
        BlockPos center = companion.getHomePos() != null ? companion.getHomePos() : companion.blockPosition();
        RandomSource random = companion.getRandom();

        for (int i = 0; i < 4; i++) {
            int angle = i * 90 + random.nextInt(45) - 22;
            double rad = Math.toRadians(angle);
            int radius = 10 + random.nextInt(10);
            int x = center.getX() + (int) (Math.cos(rad) * radius);
            int z = center.getZ() + (int) (Math.sin(rad) * radius);
            int y = companion.level().getHeight(net.minecraft.world.level.LevelHeightAccessor.Types.MOTION_BLOCKING_NO_LEAVES, x, z);

            BlockPos pos = new BlockPos(x, y, z);
            if (companion.level().getBlockState(pos.below()).isSolid()) {
                patrolPoints.add(pos);
            }
        }
    }

    @Override
    public void onFinish(AICompanionEntity companion) {
        patrolPoints.clear();
        initialized = false;
    }

    @Override
    public boolean isFinished() {
        return false; // Patrols indefinitely
    }

    @Override
    public boolean conflictsWith(AITask other) {
        return other.getName().equals("attack_target") ||
               other.getName().equals("farm_crops") ||
               other.getName().equals("mine_ores") ||
               other.getName().equals("build_structure") ||
               other.getName().equals("follow_owner") ||
               other.getName().equals("guard");
    }
}