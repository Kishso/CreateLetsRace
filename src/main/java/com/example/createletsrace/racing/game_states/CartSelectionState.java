package com.example.createletsrace.racing.game_states;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;

import org.joml.Vector3d;
import org.joml.Vector3f;

import com.example.createletsrace.CreateLetsRace;
import com.example.createletsrace.controller.ControllerInput;
import com.example.createletsrace.network.ControllerInputPacket;
import com.example.createletsrace.racing.GameInstance;
import com.example.createletsrace.racing.RaceCart;
import com.example.createletsrace.racing.Racer;

import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public class CartSelectionState implements StateInterface{

    private GameInstance gameInstance;

    private HashMap<Racer, RaceCart> currentSelections;
    private ArrayList<RaceCart> raceCarts;

    public CartSelectionState(GameInstance gameInstance)
    {
        this.gameInstance = gameInstance;

        currentSelections = new HashMap<>();
        raceCarts = new ArrayList<RaceCart>(CreateLetsRace.CART_ROSTERS.get(gameInstance.getWorld()).getAllCarts());

        initCartSelections();
    }

    private void initCartSelections()
    {
        var racers = gameInstance.getPlayerRoster().getRacers();

        for(var racer : racers)
        {
            for(var currentCart : raceCarts)
            {
                if(!currentCart.isOccupied())
                {
                    currentCart.setRider(racer);
                    currentSelections.put(racer, currentCart);
                    break;
                }
            }
        }
    }

    private void incrementSelection(Racer racer)
    {
        var currentSelection = currentSelections.get(racer);
        var currentIndex = raceCarts.indexOf(currentSelection);
        do
        {
            currentIndex = (currentIndex + 1) % raceCarts.size();
            if(!raceCarts.get(currentIndex).isOccupied())
            {
                currentSelection.clearRider();
                raceCarts.get(currentIndex).setRider(racer);
                currentSelections.put(racer, raceCarts.get(currentIndex));
                break;
            }

        } while (currentIndex != raceCarts.indexOf(currentSelection));

    }

    private void decrementSelection(Racer racer)
    {
        var currentSelection = currentSelections.get(racer);
        var currentIndex = raceCarts.indexOf(currentSelection);
        do
        {
            currentIndex = (currentIndex - 1);
            if(currentIndex < 0)
            {
                currentIndex = raceCarts.size() - 1;
            }

            if(!raceCarts.get(currentIndex).isOccupied())
            {
                currentSelection.clearRider();
                raceCarts.get(currentIndex).setRider(racer);
                currentSelections.put(racer, raceCarts.get(currentIndex));
                break;
            }

        } while (currentIndex != raceCarts.indexOf(currentSelection));
    }

    @Override
    public void handleInput(ControllerInputPacket payload, IPayloadContext context) {
        var racer = gameInstance.getPlayerRoster().getRacer(payload.racerId());
        if(racer != null) {
            switch (payload.input())
            {
                case ControllerInput.DpadRight:
                {
                    if(payload.value() == 1 && !racer.hasSelectedRaceCart())
                    {
                        incrementSelection(racer);
                    }
                    break;
                }
                case ControllerInput.DpadLeft:
                {
                    if(payload.value() == 1 && !racer.hasSelectedRaceCart())
                    {
                        decrementSelection(racer);
                    }
                    break;
                }
                case ControllerInput.Select:
                {
                    if(payload.value() == 1)
                    {
                        if(!racer.hasSelectedRaceCart())
                        {
                            racer.selectRaceCart(currentSelections.get(racer));
                            return;
                        }

                        if(racer.isHost())
                        {
                            boolean everybodyReady = true;
                            for(var otherRacer : currentSelections.keySet())
                            {
                                everybodyReady = everybodyReady && otherRacer.hasSelectedRaceCart();
                            }

                            if(!everybodyReady)
                            {
                                return;
                            }

                            for(var raceCart : currentSelections.values())
                            {
                                raceCart.InitRedstoneLinks();
                            }

                            gameInstance.setRaceCartSelections(currentSelections.values());

                            gameInstance.setCurrentState(GameInstance.State.TRACK_SELECTION);
                            gameInstance.setStateImplmentation(new TrackSelectionState(gameInstance));

                            if(context.player() instanceof ServerPlayer serverPlayer)
                            {
                                // Display message
                                serverPlayer.connection.send(new ClientboundSetTitlesAnimationPacket(10, 70, 20));
                                // Send the main title component
                                serverPlayer.connection.send(new ClientboundSetTitleTextPacket(Component.literal("Select Track!")));
                            }
                        }
                    }
                    break;
                }
                case ControllerInput.Back:
                {
                    if(payload.value() == 1)
                    {
                        if(racer.hasSelectedRaceCart())
                        {
                            racer.deselectRaceCart();
                            return;
                        }

                        if(racer.isHost())
                        {
                            gameInstance.setCurrentState(GameInstance.State.WAITING_FOR_PLAYERS);
                            gameInstance.setStateImplmentation(new WaitingForPlayersState(gameInstance));
                        }
                    }
                    break;
                }
                case ControllerInput.RightJoystickPress:
                {
                    if(payload.value() == 1)
                    {
                        // Align rider rotation with cart rotation
                        var entity = racer.getRiderEntity();
                        var cartQuaterniond = currentSelections.get(racer).getSubLevel().logicalPose().orientation();

                        Vector3d euler = cartQuaterniond.getEulerAnglesXYZ(new Vector3d());

                        // Convert radians to degrees
                        float pitch = (float) Math.toDegrees(euler.x);
                        float yaw = (float) Math.toDegrees(euler.y);

                        // 2. Force teleport packet to override client-side prediction and lock orientation
                        if(entity instanceof ServerPlayer player)
                        {
                            player.connection.teleport(
                                    player.getX(), player.getY(), player.getZ(),
                                    Mth.wrapDegrees(yaw), 0
                            );
                        }
                    }
                    break;
                }
                case ControllerInput.RightJoystickX:
                {
                    var rotationIntensity = payload.value() / 20;

                    // Align rider rotation with cart rotation
                    var cam = racer.getCameraUtil();
                    cam.setYawRate(rotationIntensity);
                    
                    break;
                }
                case ControllerInput.RightJoystickY:
                {
                    var rotationIntensity = payload.value() / 20;

                    // Align rider rotation with cart rotation
                    var cam = racer.getCameraUtil();
                    cam.setPitchRate(rotationIntensity);

                    break;
                }

            }
        } else {
            CreateLetsRace.LOGGER.warn("Racer with ID " + payload.racerId() + " not found in PlayerRoster.");
        }
        return;
    }

    @Override
    public void tick() {
        for(var racer : gameInstance.getPlayerRoster().getRacers())
        {
            racer.getCameraUtil().tick();
        }
        return;
    }
    
}
