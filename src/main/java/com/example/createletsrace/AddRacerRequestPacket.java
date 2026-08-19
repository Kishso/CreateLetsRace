package com.example.createletsrace;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record AddRacerRequestPacket(String racerId) implements CustomPacketPayload {

    public static final Type<AddRacerRequestPacket> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(CreateLetsRace.MODID, "incoming_racer_request_packet"));

        public static final StreamCodec<ByteBuf, AddRacerRequestPacket> STREAM_CODEC = StreamCodec.composite(
        ByteBufCodecs.STRING_UTF8, AddRacerRequestPacket::racerId,
        AddRacerRequestPacket::new
    );

    @Override
    public Type<? extends AddRacerRequestPacket> type() {
        return TYPE;
    }

    // Server-side execution logic
    public static void handle(AddRacerRequestPacket payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            // Safe to use server and player data here
            CreateLetsRace.LOGGER.info("Received IncomingRacerRequestPacket from player: " + context.player().getName().getString());
            // Handle the incoming racer request here
        });
    }

    // Client side execution logic
    public static void handleClient(AddRacerRequestPacket payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            // Safe to use client data here
            CreateLetsRace.LOGGER.info("Received AddRacerRequestPacket on client for racerId: " + payload.racerId());
            // Handle the response to the racer request here
            var clientRacer = RacerClient.WaitForControllerSelection(payload.racerId());
            CreateLetsRaceClient.GlobalClientSideRacerRoster.addClientRacer(clientRacer);
        });
    }
    
}
