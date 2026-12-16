package com.casino.casinomod;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;

import java.util.Optional;
import java.util.function.Supplier;

public class CasinoNetwork {
    private static final String PROTOCOL = "1";
    // Сетевой канал мода
    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(CasinoMod.MODID, "main"),
            () -> PROTOCOL, PROTOCOL::equals, PROTOCOL::equals
    );

    public static void register() {
        int id = 0;
        // Пакет обновления выбранного приза и его количества
        CHANNEL.registerMessage(id++, UpdateTargetPacket.class, UpdateTargetPacket::encode, UpdateTargetPacket::decode, UpdateTargetPacket::handle, Optional.of(NetworkDirection.PLAY_TO_SERVER));
        // Пакет запуска прокрутки рулетки
        CHANNEL.registerMessage(id++, SpinPacket.class, SpinPacket::encode, SpinPacket::decode, SpinPacket::handle, Optional.of(NetworkDirection.PLAY_TO_SERVER));
    }

    public record UpdateTargetPacket(ResourceLocation itemId, int count) {
        public static void encode(UpdateTargetPacket msg, FriendlyByteBuf buf) {
            buf.writeResourceLocation(msg.itemId);
            buf.writeInt(msg.count);
        }
        public static UpdateTargetPacket decode(FriendlyByteBuf buf) {
            return new UpdateTargetPacket(buf.readResourceLocation(), buf.readInt());
        }
        public static void handle(UpdateTargetPacket msg, Supplier<NetworkEvent.Context> ctx) {
            ctx.get().enqueueWork(() -> {
                ServerPlayer player = ctx.get().getSender();
                if (player != null && player.containerMenu instanceof CasinoMenu menu) {
                    menu.updateTarget(msg.itemId, msg.count);
                }
            });
            ctx.get().setPacketHandled(true);
        }
    }

    public record SpinPacket() {
        public static void encode(SpinPacket msg, FriendlyByteBuf buf) {}
        public static SpinPacket decode(FriendlyByteBuf buf) { return new SpinPacket(); }
        public static void handle(SpinPacket msg, Supplier<NetworkEvent.Context> ctx) {
            ctx.get().enqueueWork(() -> {
                ServerPlayer player = ctx.get().getSender();
                if (player != null && player.containerMenu instanceof CasinoMenu menu) {
                    menu.spin(player);
                }
            });
            ctx.get().setPacketHandled(true);
        }
    }
}