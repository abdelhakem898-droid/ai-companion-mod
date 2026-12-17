package com.djelloul.aicompanion.compat;

import com.djelloul.aicompanion.entity.AICompanionEntity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.fml.ModList;

import java.lang.reflect.Method;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Punchy Compatibility Layer
 * Full integration with Punchy and Punchy Moves
 */
public class PunchyCompat {
    private static boolean initialized = false;
    private static boolean available = false;
    private static boolean punchyMovesAvailable = false;

    // Punchy classes
    private static Class<?> punchyClass;
    private static Class<?> punchyCapabilityClass;
    private static Class<?> comboClass;
    private static Class<?> moveClass;
    private static Class<?> moveRegistryClass;

    // Punchy Moves classes
    private static Class<?> punchyMovesClass;

    // Cached methods
    private static Method getCapability;
    private static Method getCombo;
    private static Method setCombo;
    private static Method getCurrentMove;
    private static Method executeMove;
    private static Method getMoves;
    private static Method registerMove;
    private static Method isInCombo;
    private static Method getComboTimer;
    private static Method setComboTimer;

    // Move IDs cache
    private static final ConcurrentHashMap<String, Object> moveCache = new ConcurrentHashMap<>();

    public static void init() {
        if (initialized) return;
        initialized = true;

        available = ModList.get().isLoaded("punchy");
        punchyMovesAvailable = ModList.get().isLoaded("punchy_moves");

        if (!available) {
            return;
        }

        try {
            // Load Punchy classes
            punchyClass = Class.forName("com.volmit.punchy.Punchy");
            punchyCapabilityClass = Class.forName("com.volmit.punchy.capability.PunchyCapability");
            comboClass = Class.forName("com.volmit.punchy.combo.Combo");
            moveClass = Class.forName("com.volmit.punchy.move.Move");
            moveRegistryClass = Class.forName("com.volmit.punchy.move.MoveRegistry");

            // Get capability methods
            getCapability = punchyCapabilityClass.getMethod("getCapability", net.minecraft.world.entity.Entity.class);

            // Capability methods
            getCombo = punchyCapabilityClass.getMethod("getCombo");
            setCombo = punchyCapabilityClass.getMethod("setCombo", int.class);
            getCurrentMove = punchyCapabilityClass.getMethod("getCurrentMove");
            executeMove = punchyCapabilityClass.getMethod("executeMove", moveClass);
            getMoves = punchyCapabilityClass.getMethod("getMoves");
            isInCombo = punchyCapabilityClass.getMethod("isInCombo");
            getComboTimer = punchyCapabilityClass.getMethod("getComboTimer");
            setComboTimer = punchyCapabilityClass.getMethod("setComboTimer", int.class);

            // Load Punchy Moves if available
            if (punchyMovesAvailable) {
                punchyMovesClass = Class.forName("com.volmit.punchy.moves.PunchyMoves");
                registerMove = punchyMovesClass.getMethod("registerMove", moveClass);
                loadPunchyMoves();
            }

            System.out.println("[AI Companion] Punchy compatibility loaded successfully" +
                    (punchyMovesAvailable ? " with Punchy Moves" : ""));
        } catch (Exception e) {
            System.err.println("[AI Companion] Failed to load Punchy compatibility: " + e.getMessage());
            e.printStackTrace();
            available = false;
        }
    }

    private static void loadPunchyMoves() {
        // Pre-cache known moves from Punchy Moves
        String[] knownMoves = {
            "punch", "kick", "uppercut", "dash", "slam", "spin_kick",
            "combo_finisher", "air_combo", "ground_slam", "rapid_fists"
        };

        for (String moveName : knownMoves) {
            try {
                Method getMove = moveRegistryClass.getMethod("getMove", String.class);
                Object move = getMove.invoke(null, moveName);
                if (move != null) {
                    moveCache.put(moveName, move);
                }
            } catch (Exception ignored) {}
        }
    }

    public static boolean isAvailable() {
        return available;
    }

    public static boolean isPunchyMovesAvailable() {
        return punchyMovesAvailable;
    }

    /**
     * Get Punchy capability for entity
     */
    public static Object getCapability(LivingEntity entity) {
        if (!available) return null;
        try {
            return getCapability.invoke(null, entity);
        } catch (Exception e) {
            return null;
        }
    }

    /**
     * Get current combo count
     */
    public static int getCombo(LivingEntity entity) {
        Object cap = getCapability(entity);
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
        Object cap = getCapability(entity);
        if (cap != null && setCombo != null) {
            try {
                setCombo.invoke(cap, combo);
            } catch (Exception ignored) {}
        }
    }

    /**
     * Get current move being executed
     */
    public static Object getCurrentMove(LivingEntity entity) {
        Object cap = getCapability(entity);
        if (cap != null && getCurrentMove != null) {
            try {
                return getCurrentMove.invoke(cap);
            } catch (Exception ignored) {}
        }
        return null;
    }

    /**
     * Execute a move by name
     */
    public static boolean executeMove(LivingEntity entity, String moveName) {
        Object move = getMove(moveName);
        if (move != null) {
            return executeMove(entity, move);
        }
        return false;
    }

    /**
     * Execute a move object
     */
    public static boolean executeMove(LivingEntity entity, Object move) {
        Object cap = getCapability(entity);
        if (cap != null && executeMove != null && move != null) {
            try {
                return (boolean) executeMove.invoke(cap, move);
            } catch (Exception ignored) {}
        }
        return false;
    }

    /**
     * Get move by name from registry
     */
    public static Object getMove(String name) {
        return moveCache.computeIfAbsent(name, n -> {
            try {
                Method getMove = moveRegistryClass.getMethod("getMove", String.class);
                return getMove.invoke(null, n);
            } catch (Exception e) {
                return null;
            }
        });
    }

    /**
     * Get all available moves for entity
     */
    @SuppressWarnings("unchecked")
    public static List<Object> getAvailableMoves(LivingEntity entity) {
        Object cap = getCapability(entity);
        if (cap != null && getMoves != null) {
            try {
                return (List<Object>) getMoves.invoke(cap);
            } catch (Exception ignored) {}
        }
        return List.of();
    }

    /**
     * Check if entity is in combo
     */
    public static boolean isInCombo(LivingEntity entity) {
        Object cap = getCapability(entity);
        if (cap != null && isInCombo != null) {
            try {
                return (boolean) isInCombo.invoke(cap);
            } catch (Exception ignored) {}
        }
        return false;
    }

    /**
     * Get combo timer
     */
    public static int getComboTimer(LivingEntity entity) {
        Object cap = getCapability(entity);
        if (cap != null && getComboTimer != null) {
            try {
                return (int) getComboTimer.invoke(cap);
            } catch (Exception ignored) {}
        }
        return 0;
    }

    /**
     * Set combo timer
     */
    public static void setComboTimer(LivingEntity entity, int timer) {
        Object cap = getCapability(entity);
        if (cap != null && setComboTimer != null) {
            try {
                setComboTimer.invoke(cap, timer);
            } catch (Exception ignored) {}
        }
    }

    /**
     * Copy player's Punchy state to companion
     * Key method for "any move player does, bot does"
     */
    public static void copyPlayerPunchyState(Player player, AICompanionEntity companion) {
        if (!available) return;

        // Copy combo
        int combo = getCombo(player);
        setCombo(companion, combo);

        // Copy combo timer
        int timer = getComboTimer(player);
        setComboTimer(companion, timer);

        // Copy current move
        Object currentMove = getCurrentMove(player);
        if (currentMove != null) {
            executeMove(companion, currentMove);
        }
    }

    /**
     * Replicate player's move execution
     */
    public static void replicatePlayerMove(Player player, AICompanionEntity companion, String moveName) {
        if (!available) return;
        executeMove(companion, moveName);
    }

    /**
     * Replicate player's move execution (with move object)
     */
    public static void replicatePlayerMove(Player player, AICompanionEntity companion, Object move) {
        if (!available) return;
        executeMove(companion, move);
    }

    /**
     * Check if entity has Punchy capabilities
     */
    public static boolean hasCapabilities(LivingEntity entity) {
        return available && getCapability(entity) != null;
    }

    /**
     * Get combo damage multiplier
     */
    public static float getComboDamageMultiplier(LivingEntity entity) {
        int combo = getCombo(entity);
        if (combo <= 1) return 1.0f;
        if (combo <= 3) return 1.25f;
        if (combo <= 5) return 1.5f;
        return 2.0f; // Max combo multiplier
    }

    /**
     * Perform a combo attack sequence
     */
    public static void performComboAttack(LivingEntity entity, LivingEntity target, int comboLength) {
        if (!available) return;

        String[] comboMoves = {"punch", "punch", "kick", "uppercut", "spin_kick"};

        for (int i = 0; i < Math.min(comboLength, comboMoves.length); i++) {
            String move = comboMoves[i];
            // Schedule moves with delay
            final int index = i;
            entity.level().getServer().execute(() -> {
                try {
                    Thread.sleep(index * 200); // 200ms between moves
                } catch (InterruptedException ignored) {}
                executeMove(entity, move);
            });
        }
    }

    /**
     * Register custom move (for Punchy Moves integration)
     */
    public static void registerCustomMove(Object move) {
        if (punchyMovesAvailable && registerMove != null) {
            try {
                registerMove.invoke(null, move);
            } catch (Exception ignored) {}
        }
    }
}