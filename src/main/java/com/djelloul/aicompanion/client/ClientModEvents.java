package com.djelloul.aicompanion.client;

import com.djelloul.aicompanion.AICompanionMod;
import com.djelloul.aicompanion.entity.AICompanionEntity;
import com.djelloul.aicompanion.client.renderer.AICompanionRenderer;
import com.djelloul.aicompanion.client.gui.CompanionCommandScreen;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.entity.EntityRenderers;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.settings.KeyConflictContext;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = AICompanionMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public class ClientModEvents {

    public static final KeyMapping OPEN_COMMAND_GUI = new KeyMapping(
            "key.aicompanion.open_command_gui",
            KeyConflictContext.IN_GAME,
            InputConstants.KEY_C,
            "key.categories.aicompanion"
    );

    @SubscribeEvent
    public static void registerKeyMappings(RegisterKeyMappingsEvent event) {
        event.register(OPEN_COMMAND_GUI);
    }

    @SubscribeEvent
    public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(com.djelloul.aicompanion.registry.ModEntities.AI_COMPANION.get(), AICompanionRenderer::new);
    }

    @SubscribeEvent
    public static void onKeyInput(InputEvent.Key event) {
        if (OPEN_COMMAND_GUI.consumeClick()) {
            Minecraft minecraft = Minecraft.getInstance();
            var hitResult = minecraft.hitResult;
            if (hitResult != null && hitResult.getType() == net.minecraft.world.phys.HitResult.Type.ENTITY) {
                var entity = ((net.minecraft.world.phys.EntityHitResult) hitResult).getEntity();
                if (entity instanceof AICompanionEntity companion) {
                    if (companion.getOwner() == minecraft.player) {
                        minecraft.setScreen(new CompanionCommandScreen(companion));
                    }
                }
            }
        }
    }
}