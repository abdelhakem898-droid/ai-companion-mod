package com.djelloul.aicompanion.mixin;

import com.djelloul.aicompanion.compat.EpicFightCompat;
import com.djelloul.aicompanion.compat.PunchyCompat;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.common.capabilities.Capability;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntity.class)
public class LivingEntityMixin {
    @Inject(method = "setDeltaMovement", at = @At("HEAD"))
    private void onSetDeltaMovement(double x, double y, double z, CallbackInfo ci) {
        LivingEntity entity = (LivingEntity) (Object) this;
        // Track movement changes for dash/blink skills
    }

    @Inject(method = "getAttributeValue", at = @At("RETURN"), cancellable = true)
    private void onGetAttributeValue(Attributes attribute, CallbackInfoReturnable<Double> cir) {
        // Could modify attributes for companions
    }
}