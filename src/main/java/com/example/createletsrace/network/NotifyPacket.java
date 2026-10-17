package com.example.createletsrace.network;

import com.example.createletsrace.CreateLetsRace;
import com.example.createletsrace.render.RacingScreen;
import com.example.createletsrace.render.SplitScreenManager;

import io.netty.buffer.ByteBuf;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.toasts.SystemToast;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.vehicle.Minecart;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record NotifyPacket(String title, String description) implements CustomPacketPayload {

    public static final Type<NotifyPacket> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(CreateLetsRace.MODID, "notify_packet"));

    public static final StreamCodec<ByteBuf, NotifyPacket> STREAM_CODEC = StreamCodec.composite(
        ByteBufCodecs.STRING_UTF8, NotifyPacket::title,
        ByteBufCodecs.STRING_UTF8, NotifyPacket::description,
        NotifyPacket::new
    );

    @Override
    public Type<? extends NotifyPacket> type() {
        return TYPE;
    }

    // Server-side execution logic
    public static void handle(NotifyPacket payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            // Safe to use server and player data here
        });
    }

    // Client side execution logic
    public static void handleClient(NotifyPacket payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            Minecraft.getInstance().execute(() -> {
                SystemToast.add(
                    Minecraft.getInstance().getToasts(),
                    SystemToast.SystemToastId.PERIODIC_NOTIFICATION, // The type/ID of the toast layout
                    Component.literal(payload.title),
                    Component.literal(payload.description)
                );
            });

        });
    }
}
