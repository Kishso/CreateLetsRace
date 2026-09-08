package com.example.createletsrace.network;

import com.example.createletsrace.CreateLetsRace;
import com.example.createletsrace.CreateLetsRaceClient;
import com.example.createletsrace.racing.GameInstanceClient;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record CreateGamePacket() implements CustomPacketPayload {

    public static final Type<CreateGamePacket> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(CreateLetsRace.MODID, "create_game_packet"));

        public static final StreamCodec<ByteBuf, CreateGamePacket> STREAM_CODEC = StreamCodec.unit(
        new CreateGamePacket()
    );

    @Override
    public Type<CreateGamePacket> type() {
        return TYPE;
    }

    // Server-side execution logic
    public static void handle(CreateGamePacket payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            // Safe to use server and player data here
        });
    }

    // Client side execution logic
    public static void handleClient(CreateGamePacket payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            // Safe to use client data here
            CreateLetsRaceClient.CurrentClientGameInstance = new GameInstanceClient();
        });
    }
    
}
