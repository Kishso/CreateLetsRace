package com.example.createletsrace.network;


import com.example.createletsrace.CreateLetsRace;
import com.example.createletsrace.racing.GameInstance;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record UpdateGameStatePacket(GameInstance.State state) implements CustomPacketPayload {

    public static final Type<UpdateGameStatePacket> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(CreateLetsRace.MODID, "update_game_state_packet"));

    public static final StreamCodec<ByteBuf, UpdateGameStatePacket> STREAM_CODEC = StreamCodec.composite(
        GameInstance.State.STREAM_CODEC, UpdateGameStatePacket::state,
        UpdateGameStatePacket::new
    );

    @Override
    public Type<? extends UpdateGameStatePacket> type() {
        return TYPE;
    }

    // Server-side execution logic
    public static void handle(UpdateGameStatePacket payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            // Safe to use server and player data here
            CreateLetsRace.LOGGER.info("Received game state update from client: " + payload.state());
            var playerSource = context.player();
            var gameInstance = CreateLetsRace.GAME_INSTANCES.get(playerSource.getUUID());
            if(gameInstance != null) {
                gameInstance.setCurrentStateFromPlayer(payload.state(), playerSource);
            }
        });
    }
    
}