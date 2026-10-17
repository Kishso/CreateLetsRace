package com.example.createletsrace.racing.game_states;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map.Entry;

import org.joml.Vector3d;

import com.example.createletsrace.controller.ControllerInput;
import com.example.createletsrace.network.ControllerInputPacket;
import com.example.createletsrace.network.NotifyPacket;
import com.example.createletsrace.network.UpdatedDriverLapPacket;
import com.example.createletsrace.network.UpdatedDriverRankingPacket;
import com.example.createletsrace.racing.GameInstance;
import com.example.createletsrace.racing.Racer;
import com.example.createletsrace.tracks.Checkpoint;
import com.example.createletsrace.tracks.RaceTrack;

import net.minecraft.client.resources.sounds.Sound;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.network.protocol.game.ClientboundSoundEntityPacket;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.Music;
import net.minecraft.sounds.Musics;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public class RacingState implements StateInterface{

    private GameInstance gameInstance;
    private RaceTrack raceTrack;

    private HashMap<Racer,Integer> rankings;
    private HashMap<Racer,PlayerPosition> currentPositions;

    private HashMap<Racer,Checkpoint> previousCheckpoints;

    private HashSet<Racer> finishedRacers;

    private int tickCountdown = 60;

    private record PlayerPosition(RaceTrack track, int currentLap, Checkpoint nextCheckpoint, Vector3d currentPosition) implements Comparable<PlayerPosition>
    {
        // Return 1 if greater, -1 if lesser, 0 if equal
        @Override
        public int compareTo(PlayerPosition other) {

            if(currentLap != other.currentLap)
            {
                return currentLap > other.currentLap? 1 : -1;
            }

            if(nextCheckpoint != other.nextCheckpoint)
            {
                return track.getCheckpointOrderIndex(nextCheckpoint) > 
                    track.getCheckpointOrderIndex(other.nextCheckpoint)? 1 : -1;
            }

            // Result to calculating distane
            return nextCheckpoint.shortestDistanceToLine(currentPosition) < 
                other.nextCheckpoint.shortestDistanceToLine(other.currentPosition)? 1 : -1;
        }
    }

    public RacingState(GameInstance currentGame, RaceTrack currentTrack)
    {
        this.gameInstance = currentGame;
        this.raceTrack = currentTrack;

        currentPositions = new HashMap<>();
        rankings = new HashMap<>();

        previousCheckpoints = new HashMap<>();

        finishedRacers = new HashSet<>();

        teleportCartsToStartingLine();
        initPlayerPositions();

    }

    private void teleportCartsToStartingLine()
    {
        var firstCheckpoint = raceTrack.getFirstCheckpoint();
        var centerPos = firstCheckpoint.getCenter();
        var yawRotation = firstCheckpoint.getRotation();

        int idx = 0;
        int distanceFromLineOffset = -5;
        for(var cart : gameInstance.getSelectedRaceCarts())
        {
            var newBlockPos = centerPos.relative(Direction.fromYRot(yawRotation), distanceFromLineOffset);
            distanceFromLineOffset -= 2;

            int sidewaysOffset = (((idx) / 2) * 5) + 5;

            if(idx % 2 == 0)
            {
                sidewaysOffset *= -1;
            }

            newBlockPos = newBlockPos.relative(Direction.fromYRot(yawRotation - 90), sidewaysOffset);
            newBlockPos = newBlockPos.offset(0, 2, 0);

            cart.teleportSubLevel(new Vector3d(newBlockPos.getX(), newBlockPos.getY(), newBlockPos.getZ()), yawRotation);

            idx++;
        }
    }

    private void initPlayerPositions()
    {
        for(var racer : gameInstance.getPlayerRoster().getRacers())
        {
            currentPositions.put(racer, new PlayerPosition(raceTrack, 0, raceTrack.getFirstCheckpoint(), racer.getRaceCart().getSubLevel().logicalPose().position()));
        }
    }

    public void tick()
    {
        if(tickCountdown > 0)
        {
            if(tickCountdown % 20 == 0)
            {
                for(var player : gameInstance.getInvolvedClients())
                {
                    if(player instanceof ServerPlayer serverPlayer)
                    {
                        // Display message
                        serverPlayer.connection.send(new ClientboundSetTitlesAnimationPacket(0, 20, 0));
                        // Send the main title component
                        Integer secondsLeft = tickCountdown / 20;
                        serverPlayer.connection.send(new ClientboundSetTitleTextPacket(Component.literal(secondsLeft.toString()+"!")));
                        serverPlayer.playNotifySound(SoundEvents.BAMBOO_BREAK, SoundSource.MUSIC, 1.0f, 1.0f);
                    }
                }
            }
            tickCountdown--;

            if(tickCountdown == 0)
            {
                for(var player : gameInstance.getInvolvedClients())
                {
                    if(player instanceof ServerPlayer serverPlayer)
                    {
                        // Display message
                        serverPlayer.connection.send(new ClientboundSetTitlesAnimationPacket(0, 20, 0));
                        // Send the main title component
                        serverPlayer.connection.send(new ClientboundSetTitleTextPacket(Component.literal("Go!")));
                        serverPlayer.playNotifySound(SoundEvents.BELL_BLOCK, SoundSource.MUSIC, 1.0f, 1.0f);
                        
                        ClientboundSoundEntityPacket packet = new ClientboundSoundEntityPacket(
                            this.raceTrack.getTrackMusic(), 
                            SoundSource.RECORDS, 
                            serverPlayer, 
                            1.0F, // Volume
                            1.0F, // Pitch
                            serverPlayer.getRandom().nextLong() // Seed
                        );
                        
                        // Send directly to the target player's connection
                        serverPlayer.connection.send(packet);
                    }
                }
            }
            return;
        }

        // Update Checkpoints
        for(var cart : gameInstance.getSelectedRaceCarts())
        {
            var racer = cart.getRider();
            if(finishedRacers.contains(racer))
            {
                continue;
            }

            var currentPosition = currentPositions.get(racer);
            var newCartPosition = cart.getSubLevel().logicalPose().position();
            if(currentPosition.nextCheckpoint.isWithinBounds(newCartPosition))
            {
                previousCheckpoints.put(racer, currentPosition.nextCheckpoint);
                if(currentPosition.nextCheckpoint == raceTrack.getFirstCheckpoint())
                {
                    if(currentPosition.currentLap == raceTrack.getNumLaps())
                    {
                        currentPositions.remove(racer);
                        finishedRacers.add(racer);
                        if(racer.getInvolvedPlayer() instanceof ServerPlayer serverPlayer)
                            PacketDistributor.sendToPlayer(serverPlayer, new NotifyPacket("Race Finished!",
                                "Finished in " + (gameInstance.getPlayerRoster().getPlayerCount() - currentPositions.size())));
                    }
                    else
                    {
                        currentPositions.put(racer, new PlayerPosition(raceTrack, currentPosition.currentLap + 1, currentPosition.nextCheckpoint.getNextCheckpoint(), newCartPosition));
                        if(racer.getInvolvedPlayer() instanceof ServerPlayer serverPlayer)
                        {
                            PacketDistributor.sendToPlayer(serverPlayer, new UpdatedDriverLapPacket(racer.getRacerId(), currentPosition.currentLap + 1));
                        }
                    }
                }
                else
                {
                    currentPositions.put(racer, new PlayerPosition(raceTrack, currentPosition.currentLap, currentPosition.nextCheckpoint.getNextCheckpoint(), newCartPosition));
                }
            }
        }

        // Update Rankings
        List<Entry<Racer,PlayerPosition>> list = new ArrayList<>(currentPositions.entrySet());
        list.sort(Entry.comparingByValue());

        int currentRanking = gameInstance.getPlayerRoster().getPlayerCount();
        for(var entry : list)
        {
            var racer = entry.getKey();
            if(!rankings.containsKey(racer) || rankings.get(racer) != currentRanking)
            {
                rankings.put(racer, currentRanking);
                if(racer.getInvolvedPlayer() instanceof ServerPlayer serverPlayer)
                {
                    PacketDistributor.sendToPlayer(serverPlayer, new UpdatedDriverRankingPacket(racer.getRacerId(), currentRanking));
                }
            }
            currentRanking--;
        }

        // Check if all players finished
        if(finishedRacers.size() == gameInstance.getPlayerRoster().getPlayerCount())
        {
            gameInstance.setCurrentState(GameInstance.State.TRACK_SELECTION);
            gameInstance.setStateImplmentation(new TrackSelectionState(gameInstance));
            raceTrack.setOccupied(false);
        }
    }

    public void handleInput(ControllerInputPacket payload, IPayloadContext context) {
        var racer = gameInstance.getPlayerRoster().getRacer(payload.racerId());

        if(tickCountdown > 0)
        {
            return;
        }

        switch(payload.input())
        {
            case ControllerInput.Menu:
                if(payload.value() == 1 && racer.isHost())
                {
                    gameInstance.setCurrentState(GameInstance.State.TRACK_SELECTION);
                    raceTrack.setOccupied(false);
                }
                break;
            case ControllerInput.Respawn:
                if(payload.value() == 1)
                {
                    var cart = racer.getRaceCart();
                    if(previousCheckpoints.containsKey(racer))
                    {
                        var checkpoint = previousCheckpoints.get(racer);
                        var pos = checkpoint.getCenter();
                        cart.teleportSubLevel(new Vector3d(pos.getX(), pos.getY() + 5, pos.getZ()), checkpoint.getRotation());
                    }
                }
                break;
            default:
                racer.getRaceCart().MapInput(payload.input(), payload.value());
                break;
        }
    }
    
}
