package com.evilmittens.network;

import com.evilmittens.EvilMittensMod;
import com.evilmittens.client.ClientEvents;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;

import java.util.function.Supplier;

public class ModNetwork {
    private static final String PROTOCOL = "1";
    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(EvilMittensMod.MODID, "main"),
            () -> PROTOCOL, PROTOCOL::equals, PROTOCOL::equals
    );

    public static void register(FMLCommonSetupEvent event) {
        int id = 0;
        CHANNEL.registerMessage(id++, ScreenTextPacket.class,
                ScreenTextPacket::encode, ScreenTextPacket::decode, ScreenTextPacket::handle);
        CHANNEL.registerMessage(id++, ClawOverlayPacket.class,
                ClawOverlayPacket::encode, ClawOverlayPacket::decode, ClawOverlayPacket::handle);
    }

    public static void sendScreenText(ServerPlayer player, String text, int color, int ticks) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new ScreenTextPacket(text, color, ticks));
    }

    public static void sendClawOverlay(ServerPlayer player, int ticks) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new ClawOverlayPacket(ticks));
    }

    public record ScreenTextPacket(String text, int color, int ticks) {
        public static void encode(ScreenTextPacket p, FriendlyByteBuf buf) {
            buf.writeUtf(p.text); buf.writeInt(p.color); buf.writeInt(p.ticks);
        }
        public static ScreenTextPacket decode(FriendlyByteBuf buf) {
            return new ScreenTextPacket(buf.readUtf(), buf.readInt(), buf.readInt());
        }
        public static void handle(ScreenTextPacket p, Supplier<NetworkEvent.Context> ctx) {
            ctx.get().enqueueWork(() -> {
                if (ctx.get().getDirection() == NetworkDirection.PLAY_TO_CLIENT) {
                    ClientEvents.screenText = p.text;
                    ClientEvents.screenTextColor = p.color;
                    ClientEvents.screenTextTicks = p.ticks;
                }
            });
            ctx.get().setPacketHandled(true);
        }
    }

    public record ClawOverlayPacket(int ticks) {
        public static void encode(ClawOverlayPacket p, FriendlyByteBuf buf) { buf.writeInt(p.ticks); }
        public static ClawOverlayPacket decode(FriendlyByteBuf buf) { return new ClawOverlayPacket(buf.readInt()); }
        public static void handle(ClawOverlayPacket p, Supplier<NetworkEvent.Context> ctx) {
            ctx.get().enqueueWork(() -> {
                if (ctx.get().getDirection() == NetworkDirection.PLAY_TO_CLIENT) {
                    ClientEvents.clawOverlayTicks = p.ticks;
                }
            });
            ctx.get().setPacketHandled(true);
        }
    }
}
