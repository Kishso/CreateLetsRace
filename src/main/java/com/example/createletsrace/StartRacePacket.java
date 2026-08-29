package com.example.createletsrace;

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

import com.example.createletsrace.render.SplitScreenManager;

import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.mixinhelpers.camera.new_camera_types.SableCameraTypes;


public record StartRacePacket(List<Integer> localRacersIds) implements CustomPacketPayload {
    
    public static final Type<StartRacePacket> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(CreateLetsRace.MODID, "start_race_packet"));

    public static final StreamCodec<ByteBuf, StartRacePacket> STREAM_CODEC = StreamCodec.composite(
        ByteBufCodecs.VAR_INT.apply(ByteBufCodecs.list()), StartRacePacket::localRacersIds,
        StartRacePacket::new
    );

    @Override
    public Type<? extends StartRacePacket> type() {
        return TYPE;
    }

    // Server-side execution logic
    public static void handle(StartRacePacket payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            // Safe to use server and player data here
            CreateLetsRace.LOGGER.info("Received StartRacePacket from player: " + context.player().getName().getString());
            // Handle the incoming racer request here
        });
    }

    // Client side execution logic
    public static void handleClient(StartRacePacket payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            var mc = Minecraft.getInstance();
            var level = mc.level;

            var entities = new ArrayList<Entity>();
            if (level != null && payload.localRacersIds != null) {
                for (var entityId : payload.localRacersIds) {
                    var entity = level.getEntity(entityId);
                    if (entity != null) {
                        entities.add(entity);

                        var vehicle = entity.getVehicle();
                        if(vehicle != null)
                        {
                            // var clientSublevel = Sable.HELPER.getContainingClient(vehicle);
                            // clientSublevel.logicalPose().scale().set(0.5, 0.5, 0.5);
                            
                        }
                    }
                }
            }

            SplitScreenManager.setTrackedEntities(entities);
            SplitScreenManager.start();
        });
    }

}