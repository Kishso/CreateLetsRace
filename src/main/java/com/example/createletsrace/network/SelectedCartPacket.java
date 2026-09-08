package com.example.createletsrace.network;

import java.util.ArrayList;

import com.example.createletsrace.CreateLetsRace;
import com.example.createletsrace.CreateLetsRaceClient;
import com.example.createletsrace.render.SplitScreenManager;

import io.netty.buffer.ByteBuf;
import net.minecraft.client.Minecraft;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record SelectedCartPacket(String racerId, int riderEntityId) implements CustomPacketPayload {

    public static final Type<SelectedCartPacket> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(CreateLetsRace.MODID, "selected_cart_packet"));

    public static final StreamCodec<ByteBuf, SelectedCartPacket> STREAM_CODEC = StreamCodec.composite(
        ByteBufCodecs.STRING_UTF8, SelectedCartPacket::racerId,
        ByteBufCodecs.INT, SelectedCartPacket::riderEntityId,
        SelectedCartPacket::new
    );

    @Override
    public Type<? extends SelectedCartPacket> type() {
        return TYPE;
    }

    // Server-side execution logic
    public static void handle(SelectedCartPacket payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            // Safe to use server and player data here
        });
    }

    // Client side execution logic
    public static void handleClient(SelectedCartPacket payload, IPayloadContext context) {
        context.enqueueWork(() -> {

            if(CreateLetsRaceClient.CurrentClientGameInstance != null)
            {
                var clientRoster = CreateLetsRaceClient.CurrentClientGameInstance.getPlayerRoster();
                var racer = clientRoster.getRacer(payload.racerId());
                if(racer != null)
                {
                    CreateLetsRace.LOGGER.info("Racer {} recieved Rider Entity Id of {}", payload.racerId(), payload.riderEntityId());
                    racer.setRiderEntityId(payload.riderEntityId());
                }
            }
        });
    }
    
}
