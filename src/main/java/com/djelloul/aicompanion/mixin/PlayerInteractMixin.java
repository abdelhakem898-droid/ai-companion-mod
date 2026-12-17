package com.djelloul.aicompanion.mixin;

import com.djelloul.aicompanion.compat.PlayerActionReplicator;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Player.class)
public class PlayerInteractMixin {
    @Inject(method = "gameMode.useItemOn", at = @At("HEAD"))
    private void onUseItemOn(UseOnContext context, CallbackInfoReturnable<InteractionResult> cir) {
        Player player = (Player) (Object) this;
        if (player.level().isClientSide() || !(player instanceof net.minecraft.server.level.ServerPlayer serverPlayer)) {
            return;
        }

        BlockPos pos = context.getClickedPos();
        PlayerActionReplicator.queueBlockInteract(serverPlayer, pos.getCenter());
    }

    @Inject(method = "useItem", at = @At("HEAD"))
    private void onUseItem(InteractionHand hand, CallbackInfoReturnable<InteractionResult> cir) {
        Player player = (Player) (Object) this;
        if (player.level().isClientSide() || !(player instanceof net.minecraft.server.level.ServerPlayer serverPlayer)) {
            return;
        }

        ItemStack stack = player.getItemInHand(hand);
        if (!stack.isEmpty()) {
            PlayerActionReplicator.queueItemUse(serverPlayer, stack);
        }
    }
}