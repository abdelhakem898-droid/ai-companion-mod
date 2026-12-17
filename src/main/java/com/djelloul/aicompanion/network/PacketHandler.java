package com.djelloul.aicompanion.network;

import com.djelloul.aicompanion.network.packet.CompanionCommandPacket;
import com.djelloul.aicompanion.network.packet.CompanionSyncPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;

public class PacketHandler {
    private static final String PROTOCOL_VERSION = "1";
    public static SimpleChannel CHANNEL;

    public static void init() {
        CHANNEL = NetworkRegistry.newSimpleChannel(
                new ResourceLocation("aicompanion", "main"),
                () -> PROTOCOL_VERSION,
                PROTOCOL_VERSION::equals,
                PROTOCOL_VERSION::equals
        );

        int index = 0;
        CHANNEL.registerMessage(index++, CompanionCommandPacket.class,
                CompanionCommandPacket::encode, CompanionCommandPacket::decode, CompanionCommandPacket::handle);
        CHANNEL.registerMessage(index++, CompanionSyncPacket.class,
                CompanionSyncPacket::encode, CompanionSyncPacket::decode, CompanionSyncPacket::handle);
    }

    public static <MSG> void sendToServer(MSG message) {
        CHANNEL.sendToServer(message);
    }

    public static <MSG> void sendToPlayer(MSG message, net.minecraft.server.level.ServerPlayer player) {
        CHANNEL.send(net.minecraftforge.network.PacketDistributor.PLAYER.with(() -> player), message);
    }

    public static <MSG> void sendToTracking(MSG message, net.minecraft.world.entity.Entity entity) {
        CHANNEL.send(net.minecraftforge.network.PacketDistributor.TRACKING_ENTITY.with(() -> entity), message);
    }

    public static <MSG> void sendToAll(MSG message) {
        CHANNEL.send(net.minecraftforge.network.PacketDistributor.ALL.noArg(), message);
    }
}