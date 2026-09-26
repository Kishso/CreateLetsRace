package com.example.createletsrace.racing.game_states;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map.Entry;
import java.util.TreeMap;

import org.checkerframework.checker.units.qual.K;
import org.joml.Quaterniond;
import org.joml.Vector3d;

import com.example.createletsrace.CreateLetsRace;
import com.example.createletsrace.controller.ControllerInput;
import com.example.createletsrace.network.ControllerInputPacket;
import com.example.createletsrace.network.UpdatedDriverLapPacket;
import com.example.createletsrace.network.UpdatedDriverRankingPacket;
import com.example.createletsrace.racing.GameInstance;
import com.example.createletsrace.racing.Racer;
import com.example.createletsrace.tracks.Checkpoint;
import com.example.createletsrace.tracks.RaceTrack;

import dev.ryanhcode.sable.api.physics.PhysicsPipeline;
import dev.ryanhcode.sable.api.sublevel.ServerSubLevelContainer;
import dev.ryanhcode.sable.api.sublevel.SubLevelContainer;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public class RacingState implements StateInterface{

    private GameInstance gameInstance;
    private RaceTrack raceTrack;

    private HashMap<Racer,Integer> rankings;
    private HashMap<Racer,PlayerPosition> currentPositions;

    private HashMap<Racer,Checkpoint> previousCheckpoints;

    private HashSet<Racer> finishedRacers;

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
        for(var racer : gameInstance.getPlayerRoster().getRacers())
        {
            var cart = racer.getRaceCart();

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
        // Update Checkpoints
        for(var racer : gameInstance.getPlayerRoster().getRacers())
        {
            if(finishedRacers.contains(racer))
            {
                continue;
            }

            var currentPosition = currentPositions.get(racer);
            var newCartPosition = racer.getRaceCart().getSubLevel().logicalPose().position();
            if(currentPosition.nextCheckpoint.isWithinBounds(newCartPosition))
            {
                previousCheckpoints.put(racer, currentPosition.nextCheckpoint);
                if(currentPosition.nextCheckpoint == raceTrack.getFirstCheckpoint())
                {
                    if(currentPosition.currentLap == raceTrack.getNumLaps())
                    {
                        currentPositions.remove(racer);
                        finishedRacers.add(racer);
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
            raceTrack.setOccupied(false);
        }
    }

    public void handleInput(ControllerInputPacket payload, IPayloadContext context) {
        var racer = gameInstance.getPlayerRoster().getRacer(payload.racerId());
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
