package com.djelloul.aicompanion.client.renderer;

import com.djelloul.aicompanion.entity.AICompanionEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.client.renderer.entity.layers.ItemInHandLayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

@OnlyIn(Dist.CLIENT)
public class AICompanionRenderer extends HumanoidMobRenderer<AICompanionEntity, HumanoidModel<AICompanionEntity>> {
    private static final ResourceLocation TEXTURE = new ResourceLocation("aicompanion", "textures/entity/ai_companion.png");

    public AICompanionRenderer(EntityRendererProvider.Context context) {
        super(context, new HumanoidModel<>(context.bakeLayer(ModelLayers.PLAYER)), 0.5f);
        this.addLayer(new HumanoidArmorLayer<>(this,
                context.getModelManager(),
                context.getEquipmentRenderer()));
        this.addLayer(new ItemInHandLayer<>(this, context.getEquipmentRenderer()));
    }

    @Override
    public ResourceLocation getTextureLocation(AICompanionEntity entity) {
        // Could use custom texture per companion
        return TEXTURE;
    }

    @Override
    protected void scale(AICompanionEntity entity, PoseStack poseStack, float partialTick) {
        // Scale to match player size
        poseStack.scale(0.9375f, 0.9375f, 0.9375f);
    }

    @Override
    public void render(AICompanionEntity entity, float entityYaw, float partialTick, PoseStack poseStack,
                       MultiBufferSource buffer, int packedLight) {
        // Handle Epic Fight / Punchy animations
        if (entity.isEpicFightActive() || entity.isPunchyActive()) {
            // Custom animation handling would go here
            // For now, use default humanoid rendering
        }

        super.render(entity, entityYaw, partialTick, poseStack, buffer, packedLight);
    }

    @Override
    protected boolean isBodyVisible(AICompanionEntity entity) {
        return true;
    }
}