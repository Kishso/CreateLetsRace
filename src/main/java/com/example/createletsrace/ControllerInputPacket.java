package com.example.createletsrace;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record ControllerInputPacket(String racerId, RaceCartInputs input, boolean isPressed ) implements CustomPacketPayload {

    public static final Type<ControllerInputPacket> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(CreateLetsRace.MODID, "controller_input_packet"));

    public static final StreamCodec<ByteBuf, ControllerInputPacket> STREAM_CODEC = StreamCodec.composite(
        ByteBufCodecs.STRING_UTF8, ControllerInputPacket::racerId,
        RaceCartInputs.STREAM_CODEC, ControllerInputPacket::input,
        ByteBufCodecs.BOOL, ControllerInputPacket::isPressed,
        ControllerInputPacket::new
    );

    @Override
    public Type<? extends ControllerInputPacket> type() {
        return TYPE;
    }

    // Server-side execution logic
    public static void handle(ControllerInputPacket payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            // Safe to use server and player data here
            CreateLetsRace.LOGGER.info("Received ControllerInputPacket from racerId: " + payload.racerId() + ", input: " + payload.input() + ", isPressed: " + payload.isPressed());
            var racer = CreateLetsRace.GlobalRacerRoster.getServerRacerById(payload.racerId());
            if(racer == null) {
                CreateLetsRace.LOGGER.warn("Racer with ID " + payload.racerId() + " not found in GlobalRacerRoster.");
                return;
            }
            var cart = racer.GetRaceCart();
            if(cart == null) {
                CreateLetsRace.LOGGER.warn("Racer with ID " + payload.racerId() + " has no associated race cart.");
                return;
            }

            cart.MapInput(payload.input(), payload.isPressed());
        });
    }
    
}
