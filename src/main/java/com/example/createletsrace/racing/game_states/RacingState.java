package com.example.createletsrace.racing.game_states;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.TreeMap;

import org.joml.Quaterniond;

import com.example.createletsrace.CreateLetsRace;
import com.example.createletsrace.controller.ControllerInput;
import com.example.createletsrace.network.ControllerInputPacket;
import com.example.createletsrace.racing.GameInstance;
import com.example.createletsrace.racing.Racer;
import com.example.createletsrace.tracks.Checkpoint;
import com.example.createletsrace.tracks.RaceTrack;

import dev.ryanhcode.sable.api.physics.PhysicsPipeline;
import dev.ryanhcode.sable.api.sublevel.ServerSubLevelContainer;
import dev.ryanhcode.sable.api.sublevel.SubLevelContainer;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import net.minecraft.core.Direction;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public class RacingState implements StateInterface{

    private GameInstance gameInstance;
    private RaceTrack raceTrack;

    private HashMap<Racer,Checkpoint> playersLastCheckpoint;
    private LinkedHashMap<Checkpoint,Collection<Racer>> nextCheckpointBuckets;
    private HashMap<Racer,Integer> rankings;

    public RacingState(GameInstance currentGame, RaceTrack currentTrack)
    {
        this.gameInstance = currentGame;
        this.raceTrack = currentTrack;

        playersLastCheckpoint = new HashMap<>();
        nextCheckpointBuckets = new LinkedHashMap<>();
        rankings = new HashMap<>();

        initCheckpointBuckets();
        initPlayerPositions();

    }

    private void initPlayerPositions()
    {
        var firstCheckpoint = raceTrack.getFirstCheckpoint();
        var centerPos = firstCheckpoint.getCenter();
        var yawRotation = firstCheckpoint.getRotation();

        int idx = 0;
        for(var racer : gameInstance.getPlayerRoster().getRacers())
        {
            var cartSublevel = racer.getRaceCart().getSubLevel();

            if(cartSublevel instanceof ServerSubLevel serverSublevel)
            {
                ServerSubLevelContainer container =
                    SubLevelContainer.getContainer(serverSublevel.getLevel());

                if (container == null || serverSublevel.isRemoved()) {
                    CreateLetsRace.LOGGER.warn(
                        "Cannot respawn cart {}: physics container is unavailable.",
                        racer.getRaceCart().getCartId()
                    );
                    return;
                }

                var newBlockPos = centerPos.relative(Direction.fromYRot(yawRotation), ((idx / 4) * -5) - 5);

                int sidewaysOffset = (((idx) / 2) * 5) + 5;

                if(idx % 2 == 0)
                {
                    sidewaysOffset *= -1;
                }

                newBlockPos = newBlockPos.relative(Direction.fromYRot(yawRotation - 90), sidewaysOffset);

                var pose = serverSublevel.logicalPose();
                pose.position().x = newBlockPos.getX();
                pose.position().y = newBlockPos.getY() + 1;
                pose.position().z = newBlockPos.getZ();

                float yawRad = (float) Math.toRadians(yawRotation + 180);
                float pitchRad = (float) Math.toRadians(0);

                // Create the quaternion and apply YXZ rotation order (Yaw then Pitch)
                Quaterniond quaternion = new Quaterniond();
                quaternion.rotationYXZ(yawRad, pitchRad, 0.0f);

                pose.orientation().w = quaternion.w;
                pose.orientation().x = quaternion.x;
                pose.orientation().y = quaternion.y;
                pose.orientation().z = quaternion.z;

                PhysicsPipeline pipeline = container.physicsSystem().getPipeline();

                // Move the actual physics body, not only the logical pose.
                pipeline.teleport(
                    serverSublevel,
                    pose.position(),
                    pose.orientation()
                );
                pipeline.resetVelocity(serverSublevel);
                pipeline.wakeUp(serverSublevel);

                serverSublevel.updateBoundingBox();

                // Force a fresh pose update to tracking clients.
                serverSublevel.lastNetworkedPose()
                    .position()
                    .add(0.0, 1.0E7, 0.0);

                idx++;

            }
        }
    }

    private void initCheckpointBuckets()
    {
        var checkpoint = raceTrack.getFirstCheckpoint();
        do
        {
            nextCheckpointBuckets.put(checkpoint, new HashSet<Racer>());
            checkpoint = checkpoint.getNextCheckpoint();
        }
        while(checkpoint != raceTrack.getFirstCheckpoint());

        var firstBucket = nextCheckpointBuckets.get(raceTrack.getFirstCheckpoint());
        firstBucket.addAll(gameInstance.getPlayerRoster().getRacers());
    }

    public void tick()
    {
        // Update Checkpoints
        for(var racer : gameInstance.getPlayerRoster().getRacers())
        {
            var nextCheckpoint = raceTrack.getFirstCheckpoint();
            if(playersLastCheckpoint.containsKey(racer))
            {
                nextCheckpoint = playersLastCheckpoint.get(racer).getNextCheckpoint();
            }

            if(nextCheckpoint.isWithinBounds(racer.getRaceCart().getSubLevel().logicalPose().position()))
            {
                nextCheckpointBuckets.get(nextCheckpoint).remove(racer);
                playersLastCheckpoint.put(racer, nextCheckpoint);
                nextCheckpointBuckets.get(nextCheckpoint.getNextCheckpoint()).add(racer);
                CreateLetsRace.LOGGER.info("Racer {} crossed checkpoint at pos {}!", racer.getRacerId(), racer.getRaceCart().getSubLevel().logicalPose().position());
            }
        }

        // Update Positions
        for(var checkpointBucket : nextCheckpointBuckets.sequencedEntrySet())
        {
            // Start with last place
            var currentRanking = gameInstance.getPlayerRoster().getPlayerCount();
            var racersInBucket = checkpointBucket.getValue();
            if(racersInBucket.isEmpty())
            {
                continue;
            }

            if(racersInBucket.size() == 1)
            {
                var onlyRacer = racersInBucket.iterator().next();
                if(rankings.containsKey(onlyRacer) && rankings.get(onlyRacer) != currentRanking)
                {
                    CreateLetsRace.LOGGER.info("Racer {} is now in {}", onlyRacer.getRacerId(), currentRanking);
                    rankings.put(onlyRacer, currentRanking);
                }
                currentRanking--;
                continue;
            }

            var playerDistances = new TreeMap<Double,Racer>();
            for(var racer : racersInBucket)
            {
                playerDistances.put(checkpointBucket.getKey().shortestDistanceToLine(racer.getRaceCart().getSubLevel().logicalPose().position()), racer);
            }

            for(var distance : playerDistances.descendingKeySet())
            {
                var racer = playerDistances.get(distance);
                if(!rankings.containsKey(racer) || rankings.get(racer) != currentRanking)
                {
                    CreateLetsRace.LOGGER.info("Racer {} is now in {}", racer.getRacerId(), currentRanking);
                    rankings.put(racer, currentRanking);
                }
                currentRanking--;
            }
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
                    gameInstance.getCurrenTrack().setOccupied(false);
                }
                break;
            default:
                racer.getRaceCart().MapInput(payload.input(), payload.value());
                break;
        }
    }
    
}
