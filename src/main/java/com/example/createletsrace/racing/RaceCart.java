package com.example.createletsrace.racing;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import org.joml.Quaterniond;
import org.joml.Vector3d;

import com.example.createletsrace.CreateLetsRace;
import com.example.createletsrace.RaceCartRedstoneLink;
import com.example.createletsrace.controller.ControllerInput;
import com.example.createletsrace.network.StartRacePacket;
import com.example.createletsrace.network.StopRacePacket;
import com.simibubi.create.Create;
import com.simibubi.create.content.contraptions.actors.seat.SeatBlock;
import com.simibubi.create.content.contraptions.actors.seat.SeatEntity;

import dev.ryanhcode.sable.api.physics.PhysicsPipeline;
import dev.ryanhcode.sable.api.sublevel.ServerSubLevelContainer;
import dev.ryanhcode.sable.api.sublevel.SubLevelContainer;
import dev.ryanhcode.sable.api.sublevel.ticket.SubLevelLoadingTicketType;
import dev.ryanhcode.sable.companion.SableCompanion;
import dev.ryanhcode.sable.neoforge.mixin.compatibility.create.entity_falls_on_block.SeatBlockMixin;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import dev.ryanhcode.sable.sublevel.SubLevel;
import it.unimi.dsi.fastutil.ints.IntList;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.network.protocol.game.ClientboundSetChunkCacheCenterPacket;
import net.minecraft.server.level.ServerEntity;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.util.Unit;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.network.PacketDistributor;

public class RaceCart{

    private Level currentLevel;
    private String cartId;
    private UUID sublevelId;

    private Item primaryFrequencyItem = Items.REDSTONE;

    private Racer rider;

    private RaceCartRedstoneLink redstoneLinkAccelerate = new RaceCartRedstoneLink();
    private RaceCartRedstoneLink redstoneLinkBrake = new RaceCartRedstoneLink();
    private RaceCartRedstoneLink redstoneLinkTurnLeft = new RaceCartRedstoneLink();
    private RaceCartRedstoneLink redstoneLinkTurnRight = new RaceCartRedstoneLink();

    public RaceCart(String cartId, Level world, UUID sublevelId, Item primaryFrequency) {
        this.cartId = cartId;
        this.currentLevel = world;
        this.sublevelId = sublevelId;
        this.primaryFrequencyItem = primaryFrequency;
        
        rider = null;

        redstoneLinkAccelerate.SetFrequencyItems(primaryFrequencyItem, Items.GREEN_DYE);
        redstoneLinkBrake.SetFrequencyItems(primaryFrequencyItem, Items.RED_DYE);
        redstoneLinkTurnLeft.SetFrequencyItems(primaryFrequencyItem, Items.BLUE_DYE);
        redstoneLinkTurnRight.SetFrequencyItems(primaryFrequencyItem, Items.YELLOW_DYE);

        EnsureSublevelForceLoaded();
    }

    public String getCartId() {
        return cartId;
    }

    public SubLevel getSubLevel(){
        var container = SubLevelContainer.getContainer(currentLevel);
        return container.getSubLevel(sublevelId);
    }

    public static boolean protectsSublevel(SubLevel subLevel) {
        for (CartRoster roster : CreateLetsRace.CART_ROSTERS.values()) {
            for (RaceCart cart : roster.getAllCarts()) {
                if (cart.getSubLevel() == subLevel && CreateLetsRace.GlobalRacerRoster.isRaceActive()) {
                    return true;
                }
            }
        }
        return false;
    }

    public Racer getRider()
    {
        return rider;
    }

    public void setRider(Racer racer)
    {
        rider = racer;

        var riderEntity = racer.getRiderEntity();
        if(riderEntity == null)
        {
            return;
        }

        var sublevel = getSubLevel();
        if(sublevel != null)
        {
            if(sublevel.getLevel() instanceof ServerLevel serverLevel)
            {
                var centerPos = sublevel.getPlot().getCenterBlock();
                BlockPos seatBlock = centerPos;

                for(int x = -16 ; x < 16; x++)
                {
                    for(int y = -16; y < 16; y++)
                    {
                        for(int z = -16 ; z < 16; z++)
                        {
                            if(com.simibubi.create.AllBlocks.SEATS.contains(serverLevel.getBlockState((centerPos.offset(x, y, z))).getBlock()))
                            {
                                if(riderEntity.getVehicle() != null)
                                {
                                    riderEntity.stopRiding();
                                }

                                SeatBlock.sitDown(serverLevel, (centerPos.offset(x, y, z)), riderEntity);
                                return;
                            }
                        }
                    }
                }
            }
        }
    }

    public void clearRider()
    {
        if(rider != null && rider.hasSelectedRaceCart())
        {
            rider.deselectRaceCart();
        }
        rider = null;
    }

    public boolean isOccupied()
    {
        return (rider != null);
    }

    public void InitRedstoneLinks() {        
        Create.REDSTONE_LINK_NETWORK_HANDLER.addToNetwork(currentLevel, redstoneLinkAccelerate);
        Create.REDSTONE_LINK_NETWORK_HANDLER.addToNetwork(currentLevel, redstoneLinkBrake);
        Create.REDSTONE_LINK_NETWORK_HANDLER.addToNetwork(currentLevel, redstoneLinkTurnLeft);
        Create.REDSTONE_LINK_NETWORK_HANDLER.addToNetwork(currentLevel, redstoneLinkTurnRight);
    }

    public void RemoveRedstoneLinks() {
        if (currentLevel != null) {
            Create.REDSTONE_LINK_NETWORK_HANDLER.removeFromNetwork(currentLevel, redstoneLinkAccelerate);
            Create.REDSTONE_LINK_NETWORK_HANDLER.removeFromNetwork(currentLevel, redstoneLinkBrake);
            Create.REDSTONE_LINK_NETWORK_HANDLER.removeFromNetwork(currentLevel, redstoneLinkTurnLeft);
            Create.REDSTONE_LINK_NETWORK_HANDLER.removeFromNetwork(currentLevel, redstoneLinkTurnRight);
        }
    }

    public void teleportSubLevel(Vector3d position, double yawRotation)
    {
        if(getSubLevel() instanceof ServerSubLevel serverSublevel)
        {
            ServerSubLevelContainer container =
                SubLevelContainer.getContainer(serverSublevel.getLevel());

            if (container == null || serverSublevel.isRemoved()) {
                return;
            }

            var pose = serverSublevel.logicalPose();
            pose.position().x = position.x();
            pose.position().y = position.y();
            pose.position().z = position.z();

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
                .position();

        }
    }

    private void EnsureSublevelForceLoaded() {
        var subLevel = getSubLevel();
        if (!(subLevel instanceof ServerSubLevel serverSubLevel)) {
            return;
        }

        ServerSubLevelContainer container = SubLevelContainer.getContainer(serverSubLevel.getLevel());
        if (container == null) {
            CreateLetsRace.LOGGER.warn("Cannot force-load cart {}: Sable container is unavailable.", cartId);
            return;
        }

        if (serverSubLevel.isRemoved()) {
            CreateLetsRace.LOGGER.warn("Cannot force-load cart {}: sublevel is already removed.", cartId);
            return;
        }

        boolean added = container.addForceLoadTicket(
            serverSubLevel,
            SubLevelLoadingTicketType.COMMAND_FORCED,
            Unit.INSTANCE
        );

        if(added)
        {
            CreateLetsRace.LOGGER.info(
                "Force-load ticket for cart {} sublevel {}: added={}, force-loaded={}",
                cartId,
                serverSubLevel.getUniqueId(),
                added,
                container.collectForceLoadedSubLevels().contains(serverSubLevel)
            );
        }
    }

    public Item getPrimaryFrequencyItem()
    {
        return this.primaryFrequencyItem;
    }


    public void MapInput(ControllerInput input, byte value) {
        // Map inputs to actions
        if(currentLevel == null) {
            CreateLetsRace.LOGGER.warn("Current level is null. Cannot map input.");
            return;
        }

        switch (input) {
            case ControllerInput.Select:
                redstoneLinkAccelerate.setReceivedStrength((value == 1) ? 15 : 0);
                Create.REDSTONE_LINK_NETWORK_HANDLER.updateNetworkOf(currentLevel, redstoneLinkAccelerate);
                break;
            case ControllerInput.Back:
                redstoneLinkBrake.setReceivedStrength((value == 1) ? 15 : 0);
                Create.REDSTONE_LINK_NETWORK_HANDLER.updateNetworkOf(currentLevel, redstoneLinkBrake);
                break;
            case ControllerInput.LeftJoystickX:
                var redstoneStrength = Math.abs(Math.round((value / 100.0f) * 15));
                redstoneLinkTurnLeft.setReceivedStrength((value < 0) ? redstoneStrength : 0);
                Create.REDSTONE_LINK_NETWORK_HANDLER.updateNetworkOf(currentLevel, redstoneLinkTurnLeft);
                redstoneLinkTurnRight.setReceivedStrength((value >= 0)? redstoneStrength : 0);
                Create.REDSTONE_LINK_NETWORK_HANDLER.updateNetworkOf(currentLevel, redstoneLinkTurnRight);
                break;
            case ControllerInput.Menu:
                boolean isPressed = (value == 1);
                if(isPressed && CreateLetsRace.GlobalRacerRoster.isRaceActive())
                {
                    CreateLetsRace.GlobalRacerRoster.StopRace(); 
                    PacketDistributor.sendToAllPlayers(new StopRacePacket());
                }
                break;
        }
    }

    @Deprecated 
    public void SetRider(Entity serverEntity)
    {
        var sublevel = getSubLevel();
        if(sublevel != null)
        {
            
            if(sublevel.getLevel() instanceof ServerLevel serverLevel)
            {
                var centerPos = sublevel.getPlot().getCenterBlock();
                BlockPos seatBlock = centerPos;

                for(int x = -16 ; x < 16; x++)
                {
                    for(int y = -16; y < 16; y++)
                    {
                        for(int z = -16 ; z < 16; z++)
                        {
                            if(serverLevel.getBlockState((centerPos.offset(x, y, z))).is(com.simibubi.create.AllBlocks.SEATS.get(DyeColor.RED)))
                            {
                                SeatBlock.sitDown(serverLevel, (centerPos.offset(x, y, z)), serverEntity);
                                return;
                            }
                        }
                    }
                }
                
                
            }
        }
        return;
    }


    private Set<ChunkPos> trackedChunks = new HashSet<>();

    private void LoadChunks()
    {
        var subLevel = getSubLevel();
        if(subLevel == null)
        {
            return;
        }

        var globalPos = subLevel.lastPose().position();

        var chunkPosX = SectionPos.blockToSectionCoord(globalPos.x());
        var chunkPosZ = SectionPos.blockToSectionCoord(globalPos.z());

        if(currentLevel instanceof ServerLevel serverLevel)
        {
            Set<ChunkPos> currentChunks = new HashSet<>();
            int radius = 12;
            for(int x = -radius; x <= radius; x++)
            {
                for(int z = -radius; z <= radius; z++)
                {
                    if(x * x + z * z <= radius * radius)
                    {
                        currentChunks.add(new ChunkPos(chunkPosX + x, chunkPosZ + z));
                    }
                }
            }
            
            var newChunks = currentChunks;
            newChunks.removeAll(trackedChunks);

            var staleChunks = new HashSet<>(trackedChunks);
            staleChunks.removeAll(currentChunks);

            for(var chunk : newChunks)
            {
                serverLevel.setChunkForced(chunk.x, chunk.z, true);
            }

            for(var chunk: staleChunks)
            {
                serverLevel.setChunkForced(chunk.x, chunk.z, false);
            }

            ChunkPos center = new ChunkPos(chunkPosX, chunkPosZ);

            serverLevel.getChunkSource().addRegionTicket(
                TicketType.PLAYER,
                center,
                3,
                center
            ); 

            var involvedPlayers = CreateLetsRace.GAME_INSTANCES.keySet();
            for(var player : involvedPlayers)
            {
                if(player instanceof ServerPlayer serverPlayer)
                {
                    serverPlayer.connection.send(new ClientboundSetChunkCacheCenterPacket(chunkPosX, chunkPosZ));
                    
                    for(var chunk : newChunks)
                    {
                        serverPlayer.connection.chunkSender.markChunkPendingToSend(serverLevel.getChunk(chunk.x, chunk.z));
                    }
                }
            }

            trackedChunks = currentChunks;
        }
    }

    private Set<Entity> trackedEntities = new HashSet<>();

    private void LoadEntities()
    {

        var subLevel = getSubLevel();
        if(subLevel == null)
        {
            return;
        }

        var globalPos = subLevel.lastPose().position();

        if(currentLevel instanceof ServerLevel serverLevel)
        {
            var currentEntities = new HashSet<Entity>();

            var boundingBox = subLevel.boundingBox().toMojang().inflate(16 * 6);

            serverLevel.getEntities((Entity) null, boundingBox, entity -> true).forEach(entity -> {
                currentEntities.add(entity);
            });

            var newEntities = currentEntities;
            newEntities.removeAll(trackedEntities);

            var staleEntities = new HashSet<>(trackedEntities);
            staleEntities.removeAll(currentEntities);

            // Grab the map using our generic object accessor
            com.example.createletsrace.mixin.ChunkMapAccessor chunkMapAccessor = 
                (com.example.createletsrace.mixin.ChunkMapAccessor) serverLevel.getChunkSource().chunkMap;
            var entityTrackingMap = chunkMapAccessor.getEntityMap();

            var involvedPlayers = CreateLetsRace.GAME_INSTANCES.keySet();
            for(var player : involvedPlayers)
            {
                if(player instanceof ServerPlayer serverPlayer)
                {
                    // 1. SAFE ENTITY STREAMING PERIMETER PASS
                    for (var entity : newEntities) {

                        if (entity == serverPlayer) return;

                        Object rawTracked = entityTrackingMap.get(entity.getId());
                        if (rawTracked instanceof com.example.createletsrace.mixin.TrackedEntityAccessor tracker) {
                            
                            // Check if the player is not currently synced with this entity
                            if (!tracker.getSeenBy().contains(serverPlayer.connection)) {
                                tracker.getSeenBy().add(serverPlayer.connection);
                                
                                net.minecraft.server.level.ServerEntity serverEntity = tracker.getServerEntity();
                                
                                serverPlayer.connection.send(entity.getAddEntityPacket(serverEntity));
                                
                                serverEntity.sendPairingData(
                                    serverPlayer,                     
                                    new net.neoforged.neoforge.network.bundle.PacketAndPayloadAcceptor<net.minecraft.network.protocol.game.ClientGamePacketListener>(
                                        serverPlayer.connection::send
                                    )
                                );
                            }
                        }
                    }

                    // 2. SAFE ENTITY PURGE PASS
                    IntList staleEntityIds = IntList.of(staleEntities.stream().mapToInt(Entity::getId).toArray());
                    serverPlayer.connection.send(new net.minecraft.network.protocol.game.ClientboundRemoveEntitiesPacket(staleEntityIds));
                    // for (var entity : staleEntities) {
                    //     Object rawTracked = entityTrackingMap.get(entity.getId());
                    //     if (rawTracked instanceof com.example.createletsrace.mixin.TrackedEntityAccessor tracker) {
                    //         if (tracker.getSeenBy().contains(serverPlayer.connection)) {
                    //             tracker.getSeenBy().remove(serverPlayer.connection);
                    //             serverPlayer.connection.send(new net.minecraft.network.protocol.game.ClientboundRemoveEntitiesPacket(entity.getId()));
                    //         }
                    //     }
                    // }

                    // for(var entity : currentEntities) {
                    //   Object rawTracked = entityTrackingMap.get(entity.getId());
                    //     if (rawTracked instanceof com.example.createletsrace.mixin.TrackedEntityAccessor tracker) {
                    //         if (tracker.getSeenBy().contains(serverPlayer.connection)) {
                    //             tracker.getSeenBy().remove(serverPlayer.connection);
                    //             serverPlayer.connection.send(new net.minecraft.network.protocol.game.ClientboundSetEntityDataPacket(entity.getId(), entity.getEntityData(), true));
                    //         }
                    //     }
                    // }

                }
            }

            trackedEntities = currentEntities;
        }
    }

    public void LoadSurroundings()
    {
        LoadChunks();
        LoadEntities();
    }

}
