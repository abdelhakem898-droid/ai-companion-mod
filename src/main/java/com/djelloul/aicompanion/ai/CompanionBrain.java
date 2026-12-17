package com.djelloul.aicompanion.ai;

import com.djelloul.aicompanion.entity.AICompanionEntity;
import com.djelloul.aicompanion.ai.task.*;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import java.util.*;
import java.util.concurrent.ConcurrentLinkedQueue;

public class CompanionBrain {
    private final AICompanionEntity companion;
    private final Queue<AITask> activeTasks = new ConcurrentLinkedQueue<>();
    private final Map<String, AITask> taskRegistry = new HashMap<>();
    private int tickCounter = 0;

    public CompanionBrain(AICompanionEntity companion) {
        this.companion = companion;
        registerDefaultTasks();
    }

    public static void init() {
        // Static initialization if needed
    }

    private void registerDefaultTasks() {
        registerTask(new FollowOwnerTask());
        registerTask(new AttackTargetTask());
        registerTask(new FarmCropsTask());
        registerTask(new MineOresTask());
        registerTask(new BuildStructureTask());
        registerTask(new DepositItemsTask());
        registerTask(new PatrolTask());
        registerTask(new GuardTask());
        registerTask(new HealTask());
        registerTask(new EquipBestGearTask());
    }

    public void registerTask(AITask task) {
        taskRegistry.put(task.getName(), task);
    }

    public void tick() {
        tickCounter++;

        // Update active tasks
        Iterator<AITask> iterator = activeTasks.iterator();
        while (iterator.hasNext()) {
            AITask task = iterator.next();
            if (task.isFinished()) {
                task.onFinish(companion);
                iterator.remove();
            } else if (task.shouldRun(companion)) {
                task.tick(companion);
            } else {
                task.onInterrupt(companion);
                iterator.remove();
            }
        }

        // Check for new tasks based on current command
        if (tickCounter % 20 == 0) { // Every second
            evaluateTasks();
        }
    }

    private void evaluateTasks() {
        AICompanionEntity.Command command = companion.getCurrentCommand();

        switch (command) {
            case FOLLOW -> {
                if (companion.getOwner() != null && !hasTask("follow_owner")) {
                    addTask("follow_owner");
                }
            }
            case STAY -> {
                clearTasks();
                companion.getNavigation().stop();
            }
            case ATTACK_TARGET -> {
                if (companion.getAttackTargetEntity() != null && !hasTask("attack_target")) {
                    addTask("attack_target");
                }
            }
            case FARM -> {
                if (companion.getTargetBlockPos() != null && !hasTask("farm_crops")) {
                    addTask("farm_crops");
                } else if (companion.getTargetBlockPos() == null) {
                    // Find new farm
                    findFarmTask();
                }
            }
            case MINE -> {
                if (companion.getTargetBlockPos() != null && !hasTask("mine_ores")) {
                    addTask("mine_ores");
                } else if (companion.getTargetBlockPos() == null) {
                    findMineTask();
                }
            }
            case BUILD -> {
                if (!hasTask("build_structure")) {
                    addTask("build_structure");
                }
            }
            case DEPOSIT -> {
                if (companion.getTargetBlockPos() != null && !hasTask("deposit_items")) {
                    addTask("deposit_items");
                } else if (companion.getTargetBlockPos() == null) {
                    findDepositTask();
                }
            }
            case PATROL -> {
                if (!hasTask("patrol")) {
                    addTask("patrol");
                }
            }
            case GUARD -> {
                if (!hasTask("guard")) {
                    addTask("guard");
                }
            }
        }

        // Always check for healing
        if (companion.getHealth() < companion.getMaxHealth() * 0.5 && !hasTask("heal")) {
            addTask("heal");
        }

        // Check equipment every 60 seconds
        if (tickCounter % 1200 == 0 && !hasTask("equip_best")) {
            addTask("equip_best");
        }
    }

    private void findFarmTask() {
        // This would be called from entity to find nearby farms
    }

    private void findMineTask() {
        // This would be called from entity to find nearby ores
    }

    private void findDepositTask() {
        // This would be called from entity to find containers
    }

    public void addTask(String taskName) {
        AITask task = taskRegistry.get(taskName);
        if (task != null) {
            // Remove conflicting tasks
            removeConflictingTasks(task);
            activeTasks.offer(task);
            task.onStart(companion);
        }
    }

    private void removeConflictingTasks(AITask newTask) {
        Iterator<AITask> iterator = activeTasks.iterator();
        while (iterator.hasNext()) {
            AITask task = iterator.next();
            if (task.conflictsWith(newTask)) {
                task.onInterrupt(companion);
                iterator.remove();
            }
        }
    }

    public void removeTask(String taskName) {
        Iterator<AITask> iterator = activeTasks.iterator();
        while (iterator.hasNext()) {
            AITask task = iterator.next();
            if (task.getName().equals(taskName)) {
                task.onInterrupt(companion);
                iterator.remove();
                break;
            }
        }
    }

    public void clearTasks() {
        for (AITask task : activeTasks) {
            task.onInterrupt(companion);
        }
        activeTasks.clear();
    }

    public boolean hasTask(String taskName) {
        for (AITask task : activeTasks) {
            if (task.getName().equals(taskName)) return true;
        }
        return false;
    }

    public AITask getTask(String taskName) {
        for (AITask task : activeTasks) {
            if (task.getName().equals(taskName)) return task;
        }
        return null;
    }

    public List<AITask> getActiveTasks() {
        return new ArrayList<>(activeTasks);
    }
}