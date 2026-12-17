package com.djelloul.aicompanion.ai.task;

import com.djelloul.aicompanion.entity.AICompanionEntity;

public interface AITask {
    String getName();
    int getPriority();

    default boolean shouldRun(AICompanionEntity companion) {
        return true;
    }

    void onStart(AICompanionEntity companion);
    void tick(AICompanionEntity companion);
    void onFinish(AICompanionEntity companion);
    default void onInterrupt(AICompanionEntity companion) {}

    boolean isFinished();

    default boolean conflictsWith(AITask other) {
        return false;
    }

    default int getPriorityValue() {
        return getPriority();
    }
}