package com.example.createletsrace.network;

import com.example.createletsrace.CreateLetsRace;
import com.example.createletsrace.controller.ControllerInput;
import com.example.createletsrace.racing.GameInstance;
import com.example.createletsrace.racing.game_states.RacingState;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record ControllerInputPacket(String racerId, ControllerInput input, byte value) implements CustomPacketPayload {

    public static final Type<ControllerInputPacket> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(CreateLetsRace.MODID, "controller_input_packet"));

    public static final StreamCodec<ByteBuf, ControllerInputPacket> STREAM_CODEC = StreamCodec.composite(
        ByteBufCodecs.STRING_UTF8, ControllerInputPacket::racerId,
        ControllerInput.STREAM_CODEC, ControllerInputPacket::input,
        ByteBufCodecs.BYTE, ControllerInputPacket::value,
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
            var gameInstance = CreateLetsRace.GAME_INSTANCES.get(context.player());
            if (gameInstance != null) {
                var state = gameInstance.getStateImplementation();
                if(state != null)
                {
                    state.handleInput(payload, context);
                }
            }
        });
    }
    
}
