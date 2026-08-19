package com.example.createletsrace.network;

import io.netty.buffer.ByteBuf;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.ArrayList;
import java.util.List;

import com.example.createletsrace.CreateLetsRace;
import com.example.createletsrace.render.SplitScreenManager;

import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.mixinhelpers.camera.new_camera_types.SableCameraTypes;


public record StopRacePacket() implements CustomPacketPayload {
    
    public static final Type<StopRacePacket> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(CreateLetsRace.MODID, "stop_race_packet"));

    public static final StreamCodec<ByteBuf, StopRacePacket> STREAM_CODEC = StreamCodec.unit(new StopRacePacket());

    @Override
    public Type<? extends StopRacePacket> type() {
        return TYPE;
    }

    // Server-side execution logic
    public static void handle(StopRacePacket payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            // Safe to use server and player data here
            CreateLetsRace.LOGGER.info("Received StopRacePacket from player: " + context.player().getName().getString());
            // Handle the incoming racer request here
        });
    }

    // Client side execution logic
    public static void handleClient(StopRacePacket payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            SplitScreenManager.stop();
        });
    }

}