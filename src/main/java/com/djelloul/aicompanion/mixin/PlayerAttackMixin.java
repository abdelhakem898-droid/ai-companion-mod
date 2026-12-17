package com.djelloul.aicompanion.mixin;

import com.djelloul.aicompanion.compat.EpicFightCompat;
import com.djelloul.aicompanion.compat.PlayerActionReplicator;
import com.djelloul.aicompanion.compat.PunchyCompat;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Player.class)
public class PlayerAttackMixin {
    @Inject(method = "attack", at = @At("HEAD"))
    private void onAttack(LivingEntity target, CallbackInfo ci) {
        Player player = (Player) (Object) this;
        if (player.level().isClientSide() || !(player instanceof net.minecraft.server.level.ServerPlayer serverPlayer)) {
            return;
        }

        // Replicate attack to companions
        PlayerActionReplicator.queueAttack(serverPlayer, target, null);
    }

    @Inject(method = "actuallyHurt", at = @At("HEAD"))
    private void onActuallyHurt(LivingEntity target, CallbackInfo ci) {
        Player player = (Player) (Object) this;
        if (player.level().isClientSide() || !(player instanceof net.minecraft.server.level.ServerPlayer serverPlayer)) {
            return;
        }

        // Check if using Epic Fight skill
        if (EpicFightCompat.isAvailable() && EpicFightCompat.hasCapabilities(player)) {
            String currentAnim = EpicFightCompat.getCurrentAnimation(player);
            if (currentAnim != null && (currentAnim.contains("skill") || currentAnim.contains("dash") || currentAnim.contains("uppercut"))) {
                PlayerActionReplicator.queueSkill(serverPlayer, currentAnim);
            }
        }

        // Check if using Punchy move
        if (PunchyCompat.isAvailable() && PunchyCompat.hasCapabilities(player)) {
            Object currentMove = PunchyCompat.getCurrentMove(player);
            if (currentMove != null) {
                PlayerActionReplicator.queuePunchyMove(serverPlayer, currentMove);
            }
        }
    }
}