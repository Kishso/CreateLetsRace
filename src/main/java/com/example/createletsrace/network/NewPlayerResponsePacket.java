package com.example.createletsrace.network;

import com.example.createletsrace.CreateLetsRace;
import com.example.createletsrace.CreateLetsRaceClient;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record NewPlayerResponsePacket(int joystickId, boolean success, String racerId) implements CustomPacketPayload {

    public static final Type<NewPlayerResponsePacket> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(CreateLetsRace.MODID, "new_player_packet"));

        public static final StreamCodec<ByteBuf, NewPlayerResponsePacket> STREAM_CODEC = StreamCodec.composite(
        ByteBufCodecs.INT, NewPlayerResponsePacket::joystickId,
        ByteBufCodecs.BOOL, NewPlayerResponsePacket::success,
        ByteBufCodecs.STRING_UTF8, NewPlayerResponsePacket::racerId,
        NewPlayerResponsePacket::new
    );

    @Override
    public Type<NewPlayerResponsePacket> type() {
        return TYPE;
    } 

    // Server-side execution logic
    public static void handle(NewPlayerResponsePacket payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            // Safe to use server and player data here
        });
    }

    // Client side execution logic
    public static void handleClient(NewPlayerResponsePacket payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            // Safe to use client data here
            if(CreateLetsRaceClient.CurrentClientGameInstance != null) {
                if(payload.success()) {
                    // Successfully added new player
                    CreateLetsRaceClient.CurrentClientGameInstance.getPlayerRoster().acceptPendingRacerRequest(payload.joystickId(), payload.racerId());
                    // You can add logic here to update the client-side game instance with the new racer ID
                } else {
                    // Failed to add new player (e.g., max players reached)
                    CreateLetsRaceClient.CurrentClientGameInstance.getPlayerRoster().removePendingRacerRequest(payload.joystickId());
                }
            } else {
                CreateLetsRace.LOGGER.warn("Client game instance is null. Cannot process NewPlayerResponsePacket.");
            }
        });
    }
    
}