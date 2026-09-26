package com.example.createletsrace.network;

import com.example.createletsrace.CreateLetsRace;
import com.example.createletsrace.render.RacingScreen;
import com.example.createletsrace.render.SplitScreenManager;

import io.netty.buffer.ByteBuf;
import net.minecraft.client.Minecraft;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.vehicle.Minecart;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record UpdatedDriverLapPacket(String racerId, int lap) implements CustomPacketPayload {

    public static final Type<UpdatedDriverLapPacket> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(CreateLetsRace.MODID, "updated_driver_lap_packet"));

    public static final StreamCodec<ByteBuf, UpdatedDriverLapPacket> STREAM_CODEC = StreamCodec.composite(
        ByteBufCodecs.STRING_UTF8, UpdatedDriverLapPacket::racerId,
        ByteBufCodecs.INT, UpdatedDriverLapPacket::lap,
        UpdatedDriverLapPacket::new
    );

    @Override
    public Type<? extends UpdatedDriverLapPacket> type() {
        return TYPE;
    }

    // Server-side execution logic
    public static void handle(UpdatedDriverLapPacket payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            // Safe to use server and player data here
        });
    }

    // Client side execution logic
    public static void handleClient(UpdatedDriverLapPacket payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if(Minecraft.getInstance().screen != null &&
                Minecraft.getInstance().screen instanceof RacingScreen racingScreen)
            {
                racingScreen.updateLap(payload.racerId(), payload.lap());
            }

        });
    }
}
