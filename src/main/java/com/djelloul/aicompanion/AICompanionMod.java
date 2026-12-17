package com.djelloul.aicompanion;

import com.djelloul.aicompanion.compat.EpicFightCompat;
import com.djelloul.aicompanion.compat.PlayerActionReplicator;
import com.djelloul.aicompanion.compat.PunchyCompat;
import com.djelloul.aicompanion.entity.AICompanionEntity;
import com.djelloul.aicompanion.registry.ModEntities;
import com.djelloul.aicompanion.registry.ModItems;
import com.djelloul.aicompanion.network.PacketHandler;
import com.djelloul.aicompanion.ai.CompanionBrain;
import com.djelloul.aicompanion.config.CompanionConfig;
import com.mojang.logging.LogUtils;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.event.server.ServerStartingEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import org.slf4j.Logger;

@Mod(AICompanionMod.MOD_ID)
public class AICompanionMod {
    public static final String MOD_ID = "aicompanion";
    private static final Logger LOGGER = LogUtils.getLogger();

    public AICompanionMod() {
        IEventBus modEventBus = FMLJavaModLoadingContext.get().getModEventBus();

        // Register deferred registries
        ModEntities.ENTITIES.register(modEventBus);
        ModItems.ITEMS.register(modEventBus);

        // Register common setup
        modEventBus.addListener(this::commonSetup);
        modEventBus.addListener(this::clientSetup);
        modEventBus.addListener(this::addCreative);

        // Register config
        ModLoadingContext.get().registerConfig(ModConfig.Type.COMMON, CompanionConfig.SPEC);

        // Register forge events
        MinecraftForge.EVENT_BUS.register(this);

        // Initialize network
        PacketHandler.init();

        // Initialize compatibility layers
        initCompatibility();
    }

    private void initCompatibility() {
        // Initialize Epic Fight compatibility
        EpicFightCompat.init();
        if (EpicFightCompat.isAvailable()) {
            LOGGER.info("Epic Fight compatibility enabled");
        }

        // Initialize Punchy compatibility
        PunchyCompat.init();
        if (PunchyCompat.isAvailable()) {
            LOGGER.info("Punchy compatibility enabled" + (PunchyCompat.isPunchyMovesAvailable() ? " with Punchy Moves" : ""));
        }

        // Register PlayerActionReplicator event handler
        MinecraftForge.EVENT_BUS.register(PlayerActionReplicator.class);
    }

    private void commonSetup(final FMLCommonSetupEvent event) {
        event.enqueueWork(() -> {
            // Register entity attributes
            CompanionBrain.init();
        });
    }

    private void clientSetup(final FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            // Client-side setup (renderers, keybindings, etc.)
        });
    }

    private void addCreative(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == net.minecraft.world.item.CreativeModeTabs.SPAWN_EGGS) {
            event.accept(ModItems.COMPANION_SPAWN_EGG);
        }
    }

    @SubscribeEvent
    public void onServerStarting(ServerStartingEvent event) {
        LOGGER.info("AI Companion Mod - Server starting");
    }
}