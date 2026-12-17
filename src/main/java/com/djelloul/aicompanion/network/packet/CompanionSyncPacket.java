package com.djelloul.aicompanion.network.packet;

import com.djelloul.aicompanion.entity.AICompanionEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public class CompanionSyncPacket {
    private final int entityId;
    private final int commandId;
    private final int health;
    private final int maxHealth;
    private final int flags;
    private final BlockPos targetPos;
    private final BlockPos homePos;
    private final String customName;
    private final int epicFightCombo;
    private final boolean epicFightActive;
    private final boolean punchyActive;

    public CompanionSyncPacket(AICompanionEntity companion) {
        this.entityId = companion.getId();
        this.commandId = companion.getCurrentCommand().getId();
        this.health = (int) companion.getHealth();
        this.maxHealth = (int) companion.getMaxHealth();
        this.flags = companion.getDataFlags();
        this.targetPos = companion.getTargetBlockPos();
        this.homePos = companion.getHomePos();
        this.customName = companion.getCustomName() != null ? companion.getCustomName().getString() : "";
        this.epicFightCombo = companion.getEpicFightCombo();
        this.epicFightActive = companion.isEpicFightActive();
        this.punchyActive = companion.isPunchyActive();
    }

    public static void encode(CompanionSyncPacket packet, FriendlyByteBuf buf) {
        buf.writeInt(packet.entityId);
        buf.writeInt(packet.commandId);
        buf.writeInt(packet.health);
        buf.writeInt(packet.maxHealth);
        buf.writeInt(packet.flags);
        buf.writeBoolean(packet.targetPos != null);
        if (packet.targetPos != null) buf.writeBlockPos(packet.targetPos);
        buf.writeBoolean(packet.homePos != null);
        if (packet.homePos != null) buf.writeBlockPos(packet.homePos);
        buf.writeUtf(packet.customName);
        buf.writeInt(packet.epicFightCombo);
        buf.writeBoolean(packet.epicFightActive);
        buf.writeBoolean(packet.punchyActive);
    }

    public static CompanionSyncPacket decode(FriendlyByteBuf buf) {
        int entityId = buf.readInt();
        int commandId = buf.readInt();
        int health = buf.readInt();
        int maxHealth = buf.readInt();
        int flags = buf.readInt();
        BlockPos targetPos = buf.readBoolean() ? buf.readBlockPos() : null;
        BlockPos homePos = buf.readBoolean() ? buf.readBlockPos() : null;
        String customName = buf.readUtf();
        int epicFightCombo = buf.readInt();
        boolean epicFightActive = buf.readBoolean();
        boolean punchyActive = buf.readBoolean();
        return new CompanionSyncPacket(entityId, commandId, health, maxHealth, flags,
                targetPos, homePos, customName, epicFightCombo, epicFightActive, punchyActive);
    }

    private CompanionSyncPacket(int entityId, int commandId, int health, int maxHealth, int flags,
                                BlockPos targetPos, BlockPos homePos, String customName,
                                int epicFightCombo, boolean epicFightActive, boolean punchyActive) {
        this.entityId = entityId;
        this.commandId = commandId;
        this.health = health;
        this.maxHealth = maxHealth;
        this.flags = flags;
        this.targetPos = targetPos;
        this.homePos = homePos;
        this.customName = customName;
        this.epicFightCombo = epicFightCombo;
        this.epicFightActive = epicFightActive;
        this.punchyActive = punchyActive;
    }

    public static void handle(CompanionSyncPacket packet, Supplier<NetworkEvent.Context> contextSupplier) {
        NetworkEvent.Context context = contextSupplier.get();
        context.enqueueWork(() -> {
            Entity entity = context.getSender() != null ?
                    context.getSender().level().getEntity(packet.entityId) :
                    net.minecraft.client.Minecraft.getInstance().level.getEntity(packet.entityId);

            if (entity instanceof AICompanionEntity companion) {
                // Update client-side data using the setters
                companion.setCommand(com.djelloul.aicompanion.entity.AICompanionEntity.Command.fromId(packet.commandId), null);
                // Flags are handled automatically by setCommand

                if (packet.targetPos != null) {
                    companion.setTargetBlockPos(packet.targetPos);
                }

                if (!packet.customName.isEmpty()) {
                    companion.setCustomName(Component.literal(packet.customName));
                }

                // Update Epic Fight / Punchy state for rendering
                companion.setEpicFightCombo(packet.epicFightCombo);
            }
        });
        context.setPacketHandled(true);
    }

    // Getters for client-side access
    public int getEntityId() { return entityId; }
    public int getCommandId() { return commandId; }
    public int getHealth() { return health; }
    public int getMaxHealth() { return maxHealth; }
    public int getFlags() { return flags; }
    public BlockPos getTargetPos() { return targetPos; }
    public BlockPos getHomePos() { return homePos; }
    public String getCustomName() { return customName; }
    public int getEpicFightCombo() { return epicFightCombo; }
    public boolean isEpicFightActive() { return epicFightActive; }
    public boolean isPunchyActive() { return punchyActive; }
}