package com.example.createletsrace;

import java.util.HashSet;
import java.util.Set;

import org.joml.Vector3d;

import com.example.createletsrace.network.StopRacePacket;
import com.mojang.datafixers.util.Unit;
import com.simibubi.create.Create;

import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.api.physics.PhysicsPipeline;
import dev.ryanhcode.sable.api.sublevel.ServerSubLevelContainer;
import dev.ryanhcode.sable.api.sublevel.SubLevelContainer;
import dev.ryanhcode.sable.companion.SableCompanion;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import dev.ryanhcode.sable.sublevel.SubLevel;
import net.minecraft.core.SectionPos;
import net.minecraft.core.HolderLookup.Provider;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundSetChunkCacheCenterPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ChunkTrackingView;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

public class RaceCart{

    private Level currentLevel;
    private String cartId;
    private SubLevel cartSublevel;

    private Item primaryFrequencyItem = Items.REDSTONE;

    private RaceCartRedstoneLink redstoneLinkAccelerate = new RaceCartRedstoneLink();
    private RaceCartRedstoneLink redstoneLinkBrake = new RaceCartRedstoneLink();
    private RaceCartRedstoneLink redstoneLinkTurnLeft = new RaceCartRedstoneLink();
    private RaceCartRedstoneLink redstoneLinkTurnRight = new RaceCartRedstoneLink();

    public RaceCart(String cartId, SubLevel subLevel, Item primaryFrequency) {
        this.cartId = cartId;
        this.cartSublevel = subLevel;
        this.primaryFrequencyItem = primaryFrequency;
    }

    public String getCartId() {
        return cartId;
    }

    public SubLevel getSubLevel(){
        return cartSublevel;
    }

    public void InitRedstoneLinks(Level world) {

        CreateLetsRace.LOGGER.info("Initializing redstone links for RaceCart in world: " + world);

        this.currentLevel = world;

        redstoneLinkAccelerate.SetFrequencyItems(primaryFrequencyItem, Items.GREEN_DYE);
        redstoneLinkBrake.SetFrequencyItems(primaryFrequencyItem, Items.RED_DYE);
        redstoneLinkTurnLeft.SetFrequencyItems(primaryFrequencyItem, Items.BLUE_DYE);
        redstoneLinkTurnRight.SetFrequencyItems(primaryFrequencyItem, Items.YELLOW_DYE);
        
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

            currentLevel = null;
        }
    }

    public void RespawnCart()
    {
        if (cartSublevel == null) {
            CreateLetsRace.LOGGER.warn("Cannot respawn cart {}: sublevel is null.", cartId);
            return;
        }

        if(cartSublevel instanceof ServerSubLevel serverSublevel)
        {
            ServerSubLevelContainer container =
                SubLevelContainer.getContainer(serverSublevel.getLevel());

            if (container == null || serverSublevel.isRemoved()) {
                CreateLetsRace.LOGGER.warn(
                    "Cannot respawn cart {}: physics container is unavailable.",
                    cartId
                );
                return;
            }

            var pose = serverSublevel.logicalPose();
            pose.position().y += 4.0;
            pose.orientation().identity();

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

        }

        CreateLetsRace.LOGGER.info("Respawned cart {}.", cartId);

    }

    public Item getPrimaryFrequencyItem()
    {
        return this.primaryFrequencyItem;
    }


    public void MapInput(RaceCartInputs input, boolean isPressed) {
        // Map inputs to actions
        CreateLetsRace.LOGGER.info("Mapping input: " + input + " | Pressed: " + isPressed);
        if(currentLevel == null) {
            CreateLetsRace.LOGGER.warn("Current level is null. Cannot map input.");
            return;
        }

        switch (input) {
            case Accelerate:
                redstoneLinkAccelerate.setReceivedStrength(isPressed ? 15 : 0);
                Create.REDSTONE_LINK_NETWORK_HANDLER.updateNetworkOf(currentLevel, redstoneLinkAccelerate);
                break;
            case Brake:
                redstoneLinkBrake.setReceivedStrength(isPressed ? 15 : 0);
                Create.REDSTONE_LINK_NETWORK_HANDLER.updateNetworkOf(currentLevel, redstoneLinkBrake);
                break;
            case TurnLeft:
                redstoneLinkTurnLeft.setReceivedStrength(isPressed ? 15 : 0);
                Create.REDSTONE_LINK_NETWORK_HANDLER.updateNetworkOf(currentLevel, redstoneLinkTurnLeft);
                break;
            case TurnRight:
                redstoneLinkTurnRight.setReceivedStrength(isPressed ? 15 : 0);
                Create.REDSTONE_LINK_NETWORK_HANDLER.updateNetworkOf(currentLevel, redstoneLinkTurnRight);
                break;
            case RespawnCart:
                if(isPressed)
                {
                    RespawnCart();
                }
                break;
            case StopRace:
                if(isPressed)
                {
                    CreateLetsRace.GlobalRacerRoster.StopRace(); 
                    PacketDistributor.sendToAllPlayers(new StopRacePacket());
                }
                break;
        }
    }

    private Set<ChunkPos> trackedChunks = new HashSet<>();

    public void LoadSurroundings()
    {
        if(cartSublevel == null)
        {
            return;
        }

        var globalPos = cartSublevel.lastPose().position();

        var chunkPosX = SectionPos.blockToSectionCoord(globalPos.x());
        var chunkPosZ = SectionPos.blockToSectionCoord(globalPos.z());

        if(currentLevel instanceof ServerLevel serverLevel)
        {
            Set<ChunkPos> currentChunks = new HashSet<>();
            for(int x = -3; x <= 3; x++)
            {
                for(int z = -3; z <= 3; z++)
                {
                    currentChunks.add(new ChunkPos(chunkPosX + x, chunkPosZ + z));
                }
            }
            
            var newChunks = currentChunks;
            newChunks.removeAll(trackedChunks);

            var staleChunks = trackedChunks;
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

            var involvedPlayers = CreateLetsRace.GlobalRacerRoster.getInvolvedPlayers();
            for(var player : involvedPlayers)
            {

                if(player instanceof ServerPlayer serverPlayer)
                {
                    serverPlayer.connection.send(new ClientboundSetChunkCacheCenterPacket(chunkPosX, chunkPosZ));
                    // serverPlayer.connection.chunkSender.markChunkPendingToSend(serverLevel.getChunk(chunkPosX, chunkPosZ));
                    for(var chunk : newChunks)
                    {
                        serverPlayer.connection.chunkSender.markChunkPendingToSend(serverLevel.getChunk(chunk.x, chunk.z));
                    }

                }
            }

            trackedChunks = currentChunks;
        }

        
    }

}
