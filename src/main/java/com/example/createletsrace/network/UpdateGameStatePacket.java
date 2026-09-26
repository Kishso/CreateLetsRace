package com.example.createletsrace.network;

import java.util.ArrayList;
import java.util.List;

import com.example.createletsrace.CreateLetsRace;
import com.example.createletsrace.CreateLetsRaceClient;
import com.example.createletsrace.racing.GameInstance;
import com.example.createletsrace.render.RacingScreen;
import com.example.createletsrace.render.SplitScreenManager;

import io.netty.buffer.ByteBuf;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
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

    public static void handleClient(UpdateGameStatePacket payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            // Safe to use client data here
            CreateLetsRace.LOGGER.info("Received game state update from server: " + payload.state());
            if(CreateLetsRaceClient.CurrentClientGameInstance != null) {
                CreateLetsRaceClient.CurrentClientGameInstance.setCurrentStateFromServer(payload.state());
            }

            switch(payload.state())
            {
                case TRACK_SELECTION:
                    if(SplitScreenManager.isActive())
                    {
                        SplitScreenManager.stop();
                        Minecraft.getInstance().setScreen(null);
                    }
                    break;
                case RACING:
                    {
                        var mc = Minecraft.getInstance();
                        var level = mc.level;

                        List<Entity> entities = new ArrayList<>();
                        var racers = CreateLetsRaceClient.CurrentClientGameInstance.getPlayerRoster();
                        for(var racer : racers.getRacers())
                        {
                            var entity = level.getEntity(racer.getRiderEntityId());
                            if (entity != null) {
                                entities.add(entity);
                                CreateLetsRace.LOGGER.info("Added Entity to SplitScreenManager: {}", entity.toString());
                            }

                        }
                        Minecraft.getInstance().setScreen(new RacingScreen(Component.literal("My Custom Menu"), racers.getRacers()));

                        SplitScreenManager.setTrackedEntities(entities);
                        SplitScreenManager.start();

                        
                    }
                    break;
            }
        });
    }
    
}