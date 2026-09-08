package com.example.createletsrace.network;

import com.example.createletsrace.CreateLetsRace;
import com.example.createletsrace.controller.ControllerInput;
import com.example.createletsrace.racing.GameInstance;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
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
            CreateLetsRace.LOGGER.info("Received ControllerInputPacket from player: " + context.player().getName().getString() + " for racerId: " + payload.racerId() + " input: " + payload.input() + " value: " + payload.value());

            var gameInstance = CreateLetsRace.GAME_INSTANCES.get(context.player());
            if (gameInstance != null) {
                switch (gameInstance.getCurrentState()) {
                    case WAITING_FOR_PLAYERS -> {
                        var racer = gameInstance.getPlayerRoster().getRacer(payload.racerId());
                        if(racer != null && racer.isHost() && payload.input() == ControllerInput.Select && payload.value() == 1) {
                            gameInstance.initCartSelection();
                            gameInstance.setCurrentState(GameInstance.State.CART_SELECTION);
                        }
                    }
                    case CART_SELECTION -> 
                    {
                        var racer = gameInstance.getPlayerRoster().getRacer(payload.racerId());
                        if(racer != null) {
                            switch (payload.input())
                            {
                                case ControllerInput.DpadRight:
                                {
                                    if(payload.value == 1 && !racer.hasSelectedRaceCart())
                                    {
                                        var cartRoster = CreateLetsRace.CART_ROSTERS.get(gameInstance.getWorld());
                                        cartRoster.incrementSelection(payload.racerId());

                                        var selectedCart = cartRoster.getPlayerSelection(payload.racerId());
                                        var rider = selectedCart.getRider();
                                        if(context.player() instanceof ServerPlayer serverPlayer && rider != null)
                                        {
                                            PacketDistributor.sendToPlayer(serverPlayer, new SelectedCartPacket(payload.racerId(), rider.getId()));
                                        }
                                    }
                                    break;
                                }
                                case ControllerInput.DpadLeft:
                                {
                                    if(payload.value() == 1 && !racer.hasSelectedRaceCart())
                                    {
                                        var cartRoster = CreateLetsRace.CART_ROSTERS.get(gameInstance.getWorld());
                                        cartRoster.decrementSelection(payload.racerId());

                                        var selectedCart = cartRoster.getPlayerSelection(payload.racerId());
                                        var rider = selectedCart.getRider();
                                        if(context.player() instanceof ServerPlayer serverPlayer && rider != null)
                                        {
                                            PacketDistributor.sendToPlayer(serverPlayer, new SelectedCartPacket(payload.racerId(), rider.getId()));
                                        }
                                    }
                                    break;
                                }
                                case ControllerInput.Select:
                                {
                                    if(payload.value() == 1)
                                    {
                                        if(!racer.hasSelectedRaceCart())
                                        {
                                            var cartRoster = CreateLetsRace.CART_ROSTERS.get(gameInstance.getWorld());
                                            racer.selectRaceCart(cartRoster.getPlayerSelection(payload.racerId()));
                                        }
                                        else if(racer.isHost())
                                        {
                                            boolean everybodyReady = true;
                                            for(var player : gameInstance.getPlayerRoster().getRacers())
                                            {
                                                everybodyReady = everybodyReady && player.hasSelectedRaceCart();
                                            }

                                            if(everybodyReady)
                                            {
                                                for(var player : gameInstance.getPlayerRoster().getRacers())
                                                {
                                                    player.getRaceCart().InitRedstoneLinks();
                                                }
                                                gameInstance.setCurrentState(GameInstance.State.TRACK_SELECTION);
                                            }
                                        }
                                    }
                                    break;
                                }
                                case ControllerInput.Back:
                                {
                                    if(payload.value() == 1 && racer.hasSelectedRaceCart())
                                    {
                                        racer.deselectRaceCart();
                                    }
                                    break;
                                }
                            }
                        } else {
                            CreateLetsRace.LOGGER.warn("Racer with ID " + payload.racerId() + " not found in PlayerRoster.");
                        }
                    }
                    case TRACK_SELECTION -> 
                    {
                        var trackRoster = CreateLetsRace.TRACK_ROSTERS.get(gameInstance.getWorld());
                        switch (payload.input())
                        {
                            case ControllerInput.DpadRight:
                                if(payload.value() == 1)
                                {
                                    var currentIndex = gameInstance.getCurrentTrackIndex();
                                    currentIndex = (currentIndex + 1) % trackRoster.getTrackCount();
                                }
                                break;
                            case ControllerInput.DpadLeft:
                                if(payload.value() == 1)
                                {
                                    var currentIndex = gameInstance.getCurrentTrackIndex();
                                    if(currentIndex == 0)
                                    {
                                        currentIndex = trackRoster.getTrackCount() - 1;
                                    }
                                    else
                                    {
                                        currentIndex = (currentIndex - 1) % trackRoster.getTrackCount();
                                    }
                                }
                                break;
                            case ControllerInput.Select:
                                var racer = gameInstance.getPlayerRoster().getRacer(payload.racerId());
                                if(payload.value() == 1 && racer.isHost())
                                {
                                    var raceTrack = trackRoster.getRaceTrack(gameInstance.getCurrentTrackIndex());
                                    if(raceTrack != null && !raceTrack.isOccupied())
                                    {
                                        CreateLetsRace.LOGGER.info("Selected Track {}", raceTrack.getTrackName());
                                        gameInstance.setCurrentTrack(raceTrack);
                                        gameInstance.setCurrentState(GameInstance.State.RACING);
                                    }
                                }
                                break;
                        }
                    }
                    case RACING -> {
                        var racer = gameInstance.getPlayerRoster().getRacer(payload.racerId());
                        racer.getRaceCart().MapInput(payload.input(), payload.value());
                        break;
                    }
                    default -> {
                        CreateLetsRace.LOGGER.warn("Received ControllerInputPacket while not in RACING state. Current state: " + gameInstance.getCurrentState());
                    }
                }
            }

        });
    }
    
}
