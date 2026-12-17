package com.djelloul.aicompanion.network.packet;

import com.djelloul.aicompanion.entity.AICompanionEntity;
import com.djelloul.aicompanion.network.PacketHandler;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.network.NetworkEvent;
import net.minecraft.world.inventory.SimpleContainerMenuProvider;
import net.minecraft.world.inventory.AbstractContainerMenu;

import java.util.function.Supplier;

public class CompanionCommandPacket {
    private final int entityId;
    private final int commandId;
    private final BlockPos targetPos;
    private final String customName;

    public CompanionCommandPacket(int entityId, AICompanionEntity.Command command) {
        this.entityId = entityId;
        this.commandId = command.getId();
        this.targetPos = null;
        this.customName = "";
    }

    public CompanionCommandPacket(int entityId, AICompanionEntity.Command command, BlockPos targetPos) {
        this.entityId = entityId;
        this.commandId = command.getId();
        this.targetPos = targetPos;
        this.customName = "";
    }

    public CompanionCommandPacket(int entityId, String customName) {
        this.entityId = entityId;
        this.commandId = -1; // Special: rename
        this.targetPos = null;
        this.customName = customName;
    }

    // Special command for opening inventory
    public CompanionCommandPacket(int entityId, String customCommand) {
        this.entityId = entityId;
        this.commandId = -2; // Special: custom command
        this.targetPos = null;
        this.customName = customCommand;
    }

    public static void encode(CompanionCommandPacket packet, FriendlyByteBuf buf) {
        buf.writeInt(packet.entityId);
        buf.writeInt(packet.commandId);
        buf.writeBoolean(packet.targetPos != null);
        if (packet.targetPos != null) {
            buf.writeBlockPos(packet.targetPos);
        }
        buf.writeUtf(packet.customName);
    }

    public static CompanionCommandPacket decode(FriendlyByteBuf buf) {
        int entityId = buf.readInt();
        int commandId = buf.readInt();
        boolean hasTarget = buf.readBoolean();
        BlockPos targetPos = hasTarget ? buf.readBlockPos() : null;
        String customName = buf.readUtf();
        return new CompanionCommandPacket(entityId, commandId, targetPos, customName);
    }

    private CompanionCommandPacket(int entityId, int commandId, BlockPos targetPos, String customName) {
        this.entityId = entityId;
        this.commandId = commandId;
        this.targetPos = targetPos;
        this.customName = customName;
    }

    public static void handle(CompanionCommandPacket packet, Supplier<NetworkEvent.Context> contextSupplier) {
        NetworkEvent.Context context = contextSupplier.get();
        context.enqueueWork(() -> {
            ServerPlayer player = context.getSender();
            if (player == null) return;

            Entity entity = player.level().getEntity(packet.entityId);
            if (entity instanceof AICompanionEntity companion) {
                // Check ownership
                if (companion.getOwner() != player && !player.hasPermissions(2)) {
                    player.displayClientMessage(Component.translatable("chat.aicompanion.not_owner"), true);
                    return;
                }

                if (packet.commandId == -1) {
                    // Rename
                    companion.setCustomName(Component.literal(packet.customName));
                } else if (packet.commandId == -2) {
                    // Custom command (like open_inventory)
                    if ("open_inventory".equals(packet.customName)) {
                        player.openMenu(new SimpleContainerMenuProvider(
                                (id, inv, p) -> new AbstractContainerMenu(id, inv) {
                                    @Override
                                    public net.minecraft.world.item.ItemStack quickMoveStack(net.minecraft.world.entity.player.Player playerIn, int index) {
                                        return net.minecraft.world.item.ItemStack.EMPTY;
                                    }
                                },
                                companion.getDisplayName()));
                    }
                } else {
                    AICompanionEntity.Command command = AICompanionEntity.Command.fromId(packet.commandId);
                    companion.setCommand(command, player);

                    if (packet.targetPos != null) {
                        companion.setTargetBlockPos(packet.targetPos);
                    }
                }
            }
        });
        context.setPacketHandled(true);
    }
}