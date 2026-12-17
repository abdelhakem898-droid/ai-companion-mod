package com.djelloul.aicompanion.compat;

import com.djelloul.aicompanion.entity.AICompanionEntity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.fml.ModList;

import java.lang.reflect.Method;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Epic Fight Compatibility Layer
 * Uses reflection to avoid hard dependency while providing full API access
 */
public class EpicFightCompat {
    private static boolean initialized = false;
    private static boolean available = false;

    // Cached classes
    private static Class<?> epicFightModClass;
    private static Class<?> capabilitiesClass;
    private static Class<?> combatCapabilityClass;
    private static Class<?> animationCapabilityClass;
    private static Class<?> skillCapabilityClass;
    private static Class<?> dataManagerClass;
    private static Class<?> animationManagerClass;
    private static Class<?> clientAnimatorClass;
    private static Class<?> serverAnimatorClass;

    // Cached methods
    private static Method getCombatCapability;
    private static Method getAnimationCapability;
    private static Method getSkillCapability;
    private static Method playAnimation;
    private static Method playAnimationSync;
    private static Method getCurrentAnimation;
    private static Method setAttackTarget;
    private static Method getAttackTarget;
    private static Method executeSkill;
    private static Method getCombo;
    private static Method setCombo;

    public static void init() {
        if (initialized) return;
        initialized = true;

        available = ModList.get().isLoaded("epicfight");
        if (!available) {
            return;
        }

        try {
            // Load classes via reflection
            epicFightModClass = Class.forName("yesman.epicfight.EpicFightMod");
            capabilitiesClass = Class.forName("yesman.epicfight.api.utils.capabilities.Capabilities");
            combatCapabilityClass = Class.forName("yesman.epicfight.world.capabilities.EpicFightCapabilities");
            animationCapabilityClass = Class.forName("yesman.epicfight.world.capabilities.entitypatch.animations.AnimationCapability");
            skillCapabilityClass = Class.forName("yesman.epicfight.world.capabilities.entitypatch.skill.SkillCapability");
            dataManagerClass = Class.forName("yesman.epicfight.world.capabilities.entitypatch.data.DataManager");

            // Get methods
            getCombatCapability = capabilitiesClass.getMethod("getCombatCapability", net.minecraft.world.entity.Entity.class);
            getAnimationCapability = capabilitiesClass.getMethod("getAnimationCapability", net.minecraft.world.entity.Entity.class);
            getSkillCapability = capabilitiesClass.getMethod("getSkillCapability", net.minecraft.world.entity.Entity.class);

            // Combat capability methods
            Class<?> combatCap = Class.forName("yesman.epicfight.world.capabilities.entitypatch.combat.CombatCapability");
            setAttackTarget = combatCap.getMethod("setAttackTarget", LivingEntity.class);
            getAttackTarget = combatCap.getMethod("getAttackTarget");
            executeSkill = combatCap.getMethod("executeSkill", String.class);
            getCombo = combatCap.getMethod("getCombo");
            setCombo = combatCap.getMethod("setCombo", int.class);

            // Animation capability methods
            playAnimation = animationCapabilityClass.getMethod("playAnimation", String.class, boolean.class);
            playAnimationSync = animationCapabilityClass.getMethod("playAnimationSync", String.class, boolean.class, boolean.class);
            getCurrentAnimation = animationCapabilityClass.getMethod("getCurrentAnimation");

            System.out.println("[AI Companion] Epic Fight compatibility loaded successfully");
        } catch (Exception e) {
            System.err.println("[AI Companion] Failed to load Epic Fight compatibility: " + e.getMessage());
            available = false;
        }
    }

    public static boolean isAvailable() {
        return available;
    }

    /**
     * Get combat capability for entity
     */
    public static Object getCombatCap(LivingEntity entity) {
        if (!available) return null;
        try {
            return getCombatCapability.invoke(null, entity);
        } catch (Exception e) {
            return null;
        }
    }

    /**
     * Get animation capability for entity
     */
    public static Object getAnimationCap(LivingEntity entity) {
        if (!available) return null;
        try {
            return getAnimationCapability.invoke(null, entity);
        } catch (Exception e) {
            return null;
        }
    }

    /**
     * Get skill capability for entity
     */
    public static Object getSkillCap(LivingEntity entity) {
        if (!available) return null;
        try {
            return getSkillCapability.invoke(null, entity);
        } catch (Exception e) {
            return null;
        }
    }

    /**
     * Set attack target using Epic Fight combat system
     */
    public static void setAttackTarget(LivingEntity entity, LivingEntity target) {
        Object cap = getCombatCap(entity);
        if (cap != null && setAttackTarget != null) {
            try {
                setAttackTarget.invoke(cap, target);
            } catch (Exception ignored) {}
        }
    }

    /**
     * Get current attack target from Epic Fight
     */
    public static LivingEntity getAttackTarget(LivingEntity entity) {
        Object cap = getCombatCap(entity);
        if (cap != null && getAttackTarget != null) {
            try {
                return (LivingEntity) getAttackTarget.invoke(cap);
            } catch (Exception ignored) {}
        }
        return null;
    }

    /**
     * Execute a skill by name (e.g., "dash", "uppercut", "whirlwind")
     */
    public static boolean executeSkill(LivingEntity entity, String skillName) {
        Object cap = getCombatCap(entity);
        if (cap != null && executeSkill != null) {
            try {
                return (boolean) executeSkill.invoke(cap, skillName);
            } catch (Exception ignored) {}
        }
        return false;
    }

    /**
     * Play animation on entity
     */
    public static void playAnimation(LivingEntity entity, String animationName, boolean sync) {
        Object cap = getAnimationCap(entity);
        if (cap != null) {
            try {
                if (sync && playAnimationSync != null) {
                    playAnimationSync.invoke(cap, animationName, true, false);
                } else if (playAnimation != null) {
                    playAnimation.invoke(cap, animationName, true);
                }
            } catch (Exception ignored) {}
        }
    }

    /**
     * Get current animation name
     */
    public static String getCurrentAnimation(LivingEntity entity) {
        Object cap = getAnimationCap(entity);
        if (cap != null && getCurrentAnimation != null) {
            try {
                return (String) getCurrentAnimation.invoke(cap);
            } catch (Exception ignored) {}
        }
        return null;
    }

    /**
     * Get current combo count
     */
    public static int getCombo(LivingEntity entity) {
        Object cap = getCombatCap(entity);
        if (cap != null && getCombo != null) {
            try {
                return (int) getCombo.invoke(cap);
            } catch (Exception ignored) {}
        }
        return 0;
    }

    /**
     * Set combo count
     */
    public static void setCombo(LivingEntity entity, int combo) {
        Object cap = getCombatCap(entity);
        if (cap != null && setCombo != null) {
            try {
                setCombo.invoke(cap, combo);
            } catch (Exception ignored) {}
        }
    }

    /**
     * Copy player's combat state to companion
     * This is the key method for "any move player does, bot does"
     */
    public static void copyPlayerCombatState(Player player, AICompanionEntity companion) {
        if (!available) return;

        // Copy attack target
        LivingEntity target = getAttackTarget(player);
        if (target != null) {
            setAttackTarget(companion, target);
        }

        // Copy combo
        int combo = getCombo(player);
        setCombo(companion, combo);

        // Copy current animation
        String anim = getCurrentAnimation(player);
        if (anim != null && !anim.isEmpty()) {
            playAnimation(companion, anim, true);
        }
    }

    /**
     * Replicate player's skill usage
     */
    public static void replicatePlayerSkill(Player player, AICompanionEntity companion, String skillName) {
        if (!available) return;
        executeSkill(companion, skillName);
    }

    /**
     * Check if entity has Epic Fight capabilities
     */
    public static boolean hasCapabilities(LivingEntity entity) {
        return available && getCombatCap(entity) != null;
    }

    /**
     * Get all available skills for entity
     */
    public static java.util.List<String> getAvailableSkills(LivingEntity entity) {
        Object skillCap = getSkillCap(entity);
        if (skillCap != null) {
            try {
                Method getSkills = skillCapabilityClass.getMethod("getSkills");
                return (java.util.List<String>) getSkills.invoke(skillCap);
            } catch (Exception ignored) {}
        }
        return java.util.Collections.emptyList();
    }

    /**
     * Check if entity is in combat stance
     */
    public static boolean isInCombatStance(LivingEntity entity) {
        Object cap = getCombatCap(entity);
        if (cap != null) {
            try {
                Method method = cap.getClass().getMethod("isInCombatStance");
                return (boolean) method.invoke(cap);
            } catch (Exception ignored) {}
        }
        return false;
    }

    /**
     * Set combat stance
     */
    public static void setCombatStance(LivingEntity entity, boolean stance) {
        Object cap = getCombatCap(entity);
        if (cap != null) {
            try {
                Method method = cap.getClass().getMethod("setCombatStance", boolean.class);
                method.invoke(cap, stance);
            } catch (Exception ignored) {}
        }
    }

    /**
     * Get combo damage multiplier for Epic Fight
     */
    public static float getComboDamageMultiplier(LivingEntity entity) {
        int combo = getCombo(entity);
        if (combo <= 1) return 1.0f;
        if (combo <= 3) return 1.25f;
        if (combo <= 5) return 1.5f;
        return 2.0f; // Max combo multiplier
    }
}