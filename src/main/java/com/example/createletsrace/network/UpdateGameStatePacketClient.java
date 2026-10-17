package com.example.createletsrace.network;

import java.util.ArrayList;
import java.util.List;

import com.example.createletsrace.CreateLetsRace;
import com.example.createletsrace.CreateLetsRaceClient;
import com.example.createletsrace.render.RacingScreen;
import com.example.createletsrace.render.SplitScreenManager;

import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import net.neoforged.api.distmarker.Dist;

@Mod(value = CreateLetsRace.MODID, dist = Dist.CLIENT)
    public class UpdateGameStatePacketClient
    {
        public static void handleClient(UpdateGameStatePacket payload, IPayloadContext context) {
            context.enqueueWork(() -> {
                // Safe to use client data here
                CreateLetsRace.LOGGER.info("Received game state update from server: " + payload.state());
                if(CreateLetsRaceClient.CurrentClientGameInstance != null) {
                    CreateLetsRaceClient.CurrentClientGameInstance.setCurrentStateFromServer(payload.state());
                }

                switch(payload.state())
                {
                    case CART_SELECTION:
                        break;
                    case TRACK_SELECTION:
                        if(SplitScreenManager.isActive())
                        {
                            SplitScreenManager.stop();
                            net.minecraft.client.Minecraft.getInstance().setScreen(null);
                        }
                        break;
                    case RACING:
                        {
                            var mc = net.minecraft.client.Minecraft.getInstance();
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

                            if(com.example.createletsrace.Config.ENABLE_MULTIPLE_RACERS_PER_CLIENT.isTrue())
                            {
                                SplitScreenManager.setTrackedEntities(entities);
                                SplitScreenManager.start();
                            }

                            
                        }
                        break;
                }
            });
        }
    }