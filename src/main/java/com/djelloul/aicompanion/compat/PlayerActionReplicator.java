package com.djelloul.aicompanion.compat;

import com.djelloul.aicompanion.entity.AICompanionEntity;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;

/**
 * Replicates player actions to their companions in real-time
 * This is the core system for "any move player does, bot does"
 */
@Mod.EventBusSubscriber(modid = "aicompanion", bus = Mod.EventBusSubscriber.Bus.FORGE)
public class PlayerActionReplicator {
    // Queue of actions to replicate
    private static final ConcurrentLinkedQueue<ReplicatedAction> actionQueue = new ConcurrentLinkedQueue<>();

    // Track player-companion pairs
    private static final Map<UUID, Set<AICompanionEntity>> playerCompanions = new ConcurrentHashMap<>();

    // Action cooldowns per companion
    private static final Map<Integer, Map<String, Long>> actionCooldowns = new ConcurrentHashMap<>();

    // Configuration
    private static final int REPLICATION_DELAY_TICKS = 1; // 1 tick delay (50ms)
    private static final int MAX_QUEUE_SIZE = 100;

    public static void registerCompanion(ServerPlayer player, AICompanionEntity companion) {
        playerCompanions.computeIfAbsent(player.getUUID(), k -> ConcurrentHashMap.newKeySet()).add(companion);
    }

    public static void unregisterCompanion(ServerPlayer player, AICompanionEntity companion) {
        Set<AICompanionEntity> companions = playerCompanions.get(player.getUUID());
        if (companions != null) {
            companions.remove(companion);
            if (companions.isEmpty()) {
                playerCompanions.remove(player.getUUID());
            }
        }
    }

    public static Set<AICompanionEntity> getCompanions(ServerPlayer player) {
        return playerCompanions.getOrDefault(player.getUUID(), Collections.emptySet());
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;

        processActionQueue();
    }

    private static void processActionQueue() {
        int processed = 0;
        while (!actionQueue.isEmpty() && processed < 20) {
            ReplicatedAction action = actionQueue.poll();
            if (action != null) {
                replicateAction(action);
                processed++;
            }
        }
    }

    private static void replicateAction(ReplicatedAction action) {
        ServerPlayer player = action.player();
        if (player == null || !player.isAlive()) return;

        Set<AICompanionEntity> companions = getCompanions(player);
        for (AICompanionEntity companion : companions) {
            if (companion == null || !companion.isAlive()) continue;

            // Check cooldown
            if (isOnCooldown(companion, action.type())) continue;

            // Replicate based on action type
            switch (action.type()) {
                case ATTACK -> replicateAttack(player, companion, action);
                case SKILL -> replicateSkill(player, companion, action);
                case MOVE -> replicateMove(player, companion, action);
                case ANIMATION -> replicateAnimation(player, companion, action);
                case BLOCK_INTERACT -> replicateBlockInteract(player, companion, action);
                case ITEM_USE -> replicateItemUse(player, companion, action);
            }

            setCooldown(companion, action.type(), 2); // 2 tick cooldown
        }
    }

    private static void replicateAttack(ServerPlayer player, AICompanionEntity companion, ReplicatedAction action) {
        LivingEntity target = action.target();
        if (target == null || !target.isAlive()) return;

        // Set attack target
        companion.setAttackTarget(target);

        // Replicate via Epic Fight
        if (EpicFightCompat.isAvailable() && EpicFightCompat.hasCapabilities(player)) {
            EpicFightCompat.copyPlayerCombatState(player, companion);

            // If player used a skill, replicate it
            String skill = action.data();
            if (skill != null && !skill.isEmpty()) {
                EpicFightCompat.replicatePlayerSkill(player, companion, skill);
            }
        }

        // Replicate via Punchy
        if (PunchyCompat.isAvailable() && PunchyCompat.hasCapabilities(player)) {
            PunchyCompat.copyPlayerPunchyState(player, companion);

            // If player executed a move, replicate it
            Object move = action.moveObject();
            if (move != null) {
                PunchyCompat.replicatePlayerMove(player, companion, move);
            }
        }
    }

    private static void replicateSkill(ServerPlayer player, AICompanionEntity companion, ReplicatedAction action) {
        String skillName = action.data();
        if (skillName == null || skillName.isEmpty()) return;

        if (EpicFightCompat.isAvailable()) {
            EpicFightCompat.executeSkill(companion, skillName);
        }
    }

    private static void replicateMove(ServerPlayer player, AICompanionEntity companion, ReplicatedAction action) {
        String moveName = action.data();
        if (moveName == null || moveName.isEmpty()) return;

        if (PunchyCompat.isAvailable()) {
            PunchyCompat.executeMove(companion, moveName);
        }
    }

    private static void replicateAnimation(ServerPlayer player, AICompanionEntity companion, ReplicatedAction action) {
        String animName = action.data();
        if (animName == null || animName.isEmpty()) return;

        if (EpicFightCompat.isAvailable()) {
            EpicFightCompat.playAnimation(companion, animName, true);
        }
    }

    private static void replicateBlockInteract(ServerPlayer player, AICompanionEntity companion, ReplicatedAction action) {
        // Companion interacts with same block (if in range)
        // This would require pathfinding to the block
        Vec3 blockPos = action.blockPos();
        if (blockPos != null) {
            companion.getNavigation().moveTo(blockPos.x, blockPos.y, blockPos.z, 1.0);
        }
    }

    private static void replicateItemUse(ServerPlayer player, AICompanionEntity companion, ReplicatedAction action) {
        // Use same item type if available in inventory
        ItemStack playerStack = action.itemStack();
        if (playerStack != null && !playerStack.isEmpty()) {
            for (int i = 0; i < companion.getCompanionInventory().getSlots(); i++) {
                ItemStack stack = companion.getCompanionInventory().getStackInSlot(i);
                if (ItemStack.isSameItem(stack, playerStack)) {
                    companion.setItemSlot(net.minecraft.world.entity.EquipmentSlot.MAINHAND, stack.copy());
                    // Use the item - start using it
                    companion.startUsingItem(net.minecraft.world.InteractionHand.MAIN_HAND);
                    break;
                }
            }
        }
    }

    // Public API for other mods to queue actions
    public static void queueAttack(ServerPlayer player, LivingEntity target, String skillName) {
        queueAction(new ReplicatedAction(player, ActionType.ATTACK, target, skillName, null, null, null));
    }

    public static void queueSkill(ServerPlayer player, String skillName) {
        queueAction(new ReplicatedAction(player, ActionType.SKILL, null, skillName, null, null, null));
    }

    public static void queueMove(ServerPlayer player, String moveName) {
        queueAction(new ReplicatedAction(player, ActionType.MOVE, null, moveName, null, null, null));
    }

    public static void queueAnimation(ServerPlayer player, String animName) {
        queueAction(new ReplicatedAction(player, ActionType.ANIMATION, null, animName, null, null, null));
    }

    public static void queueBlockInteract(ServerPlayer player, Vec3 blockPos) {
        queueAction(new ReplicatedAction(player, ActionType.BLOCK_INTERACT, null, null, blockPos, null, null));
    }

    public static void queueItemUse(ServerPlayer player, ItemStack stack) {
        queueAction(new ReplicatedAction(player, ActionType.ITEM_USE, null, null, null, stack, null));
    }

    // Punchy-specific: queue move with object
    public static void queuePunchyMove(ServerPlayer player, Object move) {
        ReplicatedAction action = new ReplicatedAction(player, ActionType.MOVE, null, null, null, null, move);
        queueAction(action);
    }

    private static void queueAction(ReplicatedAction action) {
        if (actionQueue.size() >= MAX_QUEUE_SIZE) {
            actionQueue.poll(); // Remove oldest
        }
        actionQueue.offer(action);
    }

    private static boolean isOnCooldown(AICompanionEntity companion, ActionType type) {
        Map<String, Long> cooldowns = actionCooldowns.get(companion.getId());
        if (cooldowns == null) return false;
        Long lastUse = cooldowns.get(type.name());
        if (lastUse == null) return false;
        return companion.tickCount - lastUse < REPLICATION_DELAY_TICKS;
    }

    private static void setCooldown(AICompanionEntity companion, ActionType type, int ticks) {
        actionCooldowns.computeIfAbsent(companion.getId(), k -> new ConcurrentHashMap<>())
                .put(type.name(), (long) companion.tickCount);
    }

    // Event handlers for automatic replication
    @SubscribeEvent
    public static void onAttackEntity(AttackEntityEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            var target = event.getTarget();
            if (target instanceof LivingEntity living) {
                queueAttack(player, living, null);
            }
        }
    }

    // Record for action data
    public record ReplicatedAction(
            ServerPlayer player,
            ActionType type,
            LivingEntity target,
            String data,
            Vec3 blockPos,
            ItemStack itemStack,
            Object moveObject
    ) {}

    public enum ActionType {
        ATTACK, SKILL, MOVE, ANIMATION, BLOCK_INTERACT, ITEM_USE
    }
}