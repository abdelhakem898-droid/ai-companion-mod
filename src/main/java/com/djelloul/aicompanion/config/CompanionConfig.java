package com.djelloul.aicompanion.config;

import net.minecraftforge.common.ForgeConfigSpec;

public class CompanionConfig {
    public static final ForgeConfigSpec SPEC;
    public static final CompanionConfig COMMON;

    public final ForgeConfigSpec.IntValue followDistance;
    public final ForgeConfigSpec.IntValue maxFollowDistance;
    public final ForgeConfigSpec.BooleanValue autoFollow;
    public final ForgeConfigSpec.BooleanValue autoAttack;
    public final ForgeConfigSpec.BooleanValue autoFarm;
    public final ForgeConfigSpec.BooleanValue autoMine;
    public final ForgeConfigSpec.BooleanValue useEpicFight;
    public final ForgeConfigSpec.BooleanValue usePunchy;
    public final ForgeConfigSpec.DoubleValue attackDamage;
    public final ForgeConfigSpec.IntValue maxHealth;
    public final ForgeConfigSpec.IntValue inventorySize;
    public final ForgeConfigSpec.BooleanValue canOpenContainers;
    public final ForgeConfigSpec.BooleanValue shareXp;

    static {
        ForgeConfigSpec.Builder builder = new ForgeConfigSpec.Builder();
        builder.push("general");

        builder.comment("Distance to maintain from owner when following");
        final ForgeConfigSpec.IntValue followDistance = builder.defineInRange("followDistance", 3, 1, 20);

        builder.comment("Maximum distance before teleporting to owner");
        final ForgeConfigSpec.IntValue maxFollowDistance = builder.defineInRange("maxFollowDistance", 50, 10, 200);

        builder.comment("Automatically follow owner on spawn");
        final ForgeConfigSpec.BooleanValue autoFollow = builder.define("autoFollow", true);

        builder.comment("Automatically attack hostile mobs");
        final ForgeConfigSpec.BooleanValue autoAttack = builder.define("autoAttack", true);

        builder.comment("Automatically farm crops when near farms");
        final ForgeConfigSpec.BooleanValue autoFarm = builder.define("autoFarm", true);

        builder.comment("Automatically mine ores when mining with owner");
        final ForgeConfigSpec.BooleanValue autoMine = builder.define("autoMine", true);

        builder.comment("Use Epic Fight combat mechanics if available");
        final ForgeConfigSpec.BooleanValue useEpicFight = builder.define("useEpicFight", true);

        builder.comment("Use Punchy combat mechanics if available");
        final ForgeConfigSpec.BooleanValue usePunchy = builder.define("usePunchy", true);

        builder.pop();
        builder.push("combat");

        builder.comment("Base attack damage");
        final ForgeConfigSpec.DoubleValue attackDamage = builder.defineInRange("attackDamage", 8.0, 0.5, 100.0);

        builder.comment("Maximum health");
        final ForgeConfigSpec.IntValue maxHealth = builder.defineInRange("maxHealth", 40, 10, 1000);

        builder.pop();
        builder.push("inventory");

        builder.comment("Inventory size (slots)");
        final ForgeConfigSpec.IntValue inventorySize = builder.defineInRange("inventorySize", 27, 9, 54);

        builder.comment("Can open and use containers (chests, barrels, etc.)");
        final ForgeConfigSpec.BooleanValue canOpenContainers = builder.define("canOpenContainers", true);

        builder.pop();
        builder.push("progression");

        builder.comment("Share XP with owner");
        final ForgeConfigSpec.BooleanValue shareXp = builder.define("shareXp", true);

        builder.pop();

        SPEC = builder.build();
        COMMON = new CompanionConfig(followDistance, maxFollowDistance, autoFollow, autoAttack, autoFarm, autoMine,
                useEpicFight, usePunchy, attackDamage, maxHealth, inventorySize, canOpenContainers, shareXp);
    }

    public CompanionConfig(ForgeConfigSpec.IntValue followDistance, ForgeConfigSpec.IntValue maxFollowDistance,
                          ForgeConfigSpec.BooleanValue autoFollow, ForgeConfigSpec.BooleanValue autoAttack,
                          ForgeConfigSpec.BooleanValue autoFarm, ForgeConfigSpec.BooleanValue autoMine,
                          ForgeConfigSpec.BooleanValue useEpicFight, ForgeConfigSpec.BooleanValue usePunchy,
                          ForgeConfigSpec.DoubleValue attackDamage, ForgeConfigSpec.IntValue maxHealth,
                          ForgeConfigSpec.IntValue inventorySize, ForgeConfigSpec.BooleanValue canOpenContainers,
                          ForgeConfigSpec.BooleanValue shareXp) {
        this.followDistance = followDistance;
        this.maxFollowDistance = maxFollowDistance;
        this.autoFollow = autoFollow;
        this.autoAttack = autoAttack;
        this.autoFarm = autoFarm;
        this.autoMine = autoMine;
        this.useEpicFight = useEpicFight;
        this.usePunchy = usePunchy;
        this.attackDamage = attackDamage;
        this.maxHealth = maxHealth;
        this.inventorySize = inventorySize;
        this.canOpenContainers = canOpenContainers;
        this.shareXp = shareXp;
    }
}