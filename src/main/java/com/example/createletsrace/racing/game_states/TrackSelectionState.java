package com.example.createletsrace.racing.game_states;

import org.joml.Quaterniond;

import com.example.createletsrace.CreateLetsRace;
import com.example.createletsrace.controller.ControllerInput;
import com.example.createletsrace.network.ControllerInputPacket;
import com.example.createletsrace.racing.GameInstance;
import com.example.createletsrace.tracks.RaceTrack;

import dev.ryanhcode.sable.api.physics.PhysicsPipeline;
import dev.ryanhcode.sable.api.sublevel.ServerSubLevelContainer;
import dev.ryanhcode.sable.api.sublevel.SubLevelContainer;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public class TrackSelectionState implements StateInterface{

    private GameInstance gameInstance;

    private int trackIndex;

    public TrackSelectionState(GameInstance gameInstance)
    {
        this.gameInstance = gameInstance;

        trackIndex = 0;
        var trackRoster = CreateLetsRace.TRACK_ROSTERS.get(gameInstance.getWorld());
        teleportCarts(trackRoster.getRaceTrack(trackIndex));
    }

    private void teleportCarts(RaceTrack track)
    {
        var firstCheckpoint = track.getFirstCheckpoint();
        var centerPos = firstCheckpoint.getCenter();
        var yawRotation = firstCheckpoint.getRotation();

        int idx = 0;
        for(var raceCart : gameInstance.getSelectedRaceCarts())
        {
            var cartSublevel = raceCart.getSubLevel();

            if(cartSublevel instanceof ServerSubLevel serverSublevel)
            {
                ServerSubLevelContainer container =
                    SubLevelContainer.getContainer(serverSublevel.getLevel());

                if (container == null || serverSublevel.isRemoved()) {
                    CreateLetsRace.LOGGER.warn(
                        "Cannot respawn cart {}: physics container is unavailable.",
                        raceCart.getCartId()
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

    @Override
    public void handleInput(ControllerInputPacket payload, IPayloadContext context) {
        var trackRoster = CreateLetsRace.TRACK_ROSTERS.get(gameInstance.getWorld());
        switch (payload.input())
        {
            case ControllerInput.DpadRight:
                if(payload.value() == 1)
                {
                    trackIndex = (trackIndex + 1) % trackRoster.getTrackCount();
                    teleportCarts(trackRoster.getRaceTrack(trackIndex));
                }
                break;
            case ControllerInput.DpadLeft:
                if(payload.value() == 1)
                {
                    if(trackIndex == 0)
                    {
                        trackIndex = trackRoster.getTrackCount() - 1;
                    }
                    else
                    {
                        trackIndex = (trackIndex - 1) % trackRoster.getTrackCount();
                    }
                    teleportCarts(trackRoster.getRaceTrack(trackIndex));
                }
                break;
            case ControllerInput.Select:
                {
                    var racer = gameInstance.getPlayerRoster().getRacer(payload.racerId());
                    if(payload.value() == 1 && racer.isHost())
                    {
                        var raceTrack = trackRoster.getRaceTrack(trackIndex);
                        if(raceTrack != null && !raceTrack.isOccupied())
                        {
                            CreateLetsRace.LOGGER.info("Selected Track {}", raceTrack.getTrackName());
                            gameInstance.setCurrentTrack(raceTrack);
                            gameInstance.setCurrentState(GameInstance.State.RACING);

                            gameInstance.setStateImplmentation(new RacingState(gameInstance, raceTrack));

                            if(context.player() instanceof ServerPlayer serverPlayer)
                            {
                                // Display message
                                serverPlayer.connection.send(new ClientboundSetTitlesAnimationPacket(10, 70, 20));
                                // Send the main title component
                                serverPlayer.connection.send(new ClientboundSetTitleTextPacket(Component.literal("Track " + raceTrack.getTrackName() + " selected! Begin Race!")));
                            }
                        }
                    }
                }
                break;
            case ControllerInput.Back:
                {
                    var racer = gameInstance.getPlayerRoster().getRacer(payload.racerId());
                    if(payload.value() == 1 && racer.isHost())
                    {
                        gameInstance.setCurrentState(GameInstance.State.CART_SELECTION);
                        gameInstance.setStateImplmentation(new CartSelectionState(gameInstance));
                    }
                }
                break;
        }
    }

    @Override
    public void tick() {
        // TODO Auto-generated method stub
    }
    
}
