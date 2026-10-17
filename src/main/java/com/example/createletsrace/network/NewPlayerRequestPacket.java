package com.example.createletsrace.network;

import com.example.createletsrace.CreateLetsRace;
import com.example.createletsrace.racing.GameInstance;
import com.example.createletsrace.racing.Racer;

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

public record NewPlayerRequestPacket(int joystickId) implements CustomPacketPayload {

    public static final Type<NewPlayerRequestPacket> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(CreateLetsRace.MODID, "new_player_request_packet"));

        public static final StreamCodec<ByteBuf, NewPlayerRequestPacket> STREAM_CODEC = StreamCodec.composite(
        ByteBufCodecs.INT, NewPlayerRequestPacket::joystickId,
        NewPlayerRequestPacket::new
    );

    @Override
    public Type<NewPlayerRequestPacket> type() {
        return TYPE;
    }

    // Server-side execution logic
    public static void handle(NewPlayerRequestPacket payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            // Safe to use server and player data here
            var gameInstance = CreateLetsRace.GAME_INSTANCES.get(context.player());
            if(gameInstance == null) {
                CreateLetsRace.LOGGER.warn("No game instance found for player: " + context.player().getName().getString());
                return;
            }
            // Handle the new player request here
            var playerRoster = gameInstance.getPlayerRoster();
            if (context.player() instanceof ServerPlayer serverPlayer) {
                var playerCount = playerRoster.getPlayerCount();
                if(playerCount < GameInstance.MAX_PLAYERS && 
                    playerCount < CreateLetsRace.CART_ROSTERS.get(gameInstance.getWorld()).getCartCount())
                {
                    String newRacerId = context.player().getName().getString();
                    if(com.example.createletsrace.Config.ENABLE_MULTIPLE_RACERS_PER_CLIENT.isTrue())
                    {
                        newRacerId = "racer_" + (playerCount + 1);
                    }
                    // Add the new player to the game
                    var newRacer = new Racer(newRacerId, serverPlayer);
                    if(playerRoster.getPlayerCount() == 0) {
                        newRacer.markAsHost();
                    }
                    playerRoster.addRacer(newRacer);
                    // Send a response back to the client indicating success
                    PacketDistributor.sendToPlayer(serverPlayer, new NewPlayerResponsePacket(payload.joystickId(), true, newRacerId));
                    
                    for(var player : gameInstance.getInvolvedClients())
                    {
                        if(player instanceof ServerPlayer splayer)
                        {
                            PacketDistributor.sendToPlayer(splayer, 
                                new NotifyPacket("New Player", "Player "+ newRacerId +" joined the race!"));
                        }
                    }
                }
                else
                {
                    // Send a response back to the client indicating failure (e.g., max players reached)
                    PacketDistributor.sendToPlayer(serverPlayer, new NewPlayerResponsePacket(payload.joystickId(), false, ""));
                }
            }
        });
    }

    // Client side execution logic
    public static void handleClient(NewPlayerRequestPacket payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            // Safe to use client data here
        });
    }
    
}
