package com.example.createletsrace.racing;

import java.util.List;
import java.util.Set;

import org.joml.Quaterniond;
import org.joml.Quaternionf;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import com.example.createletsrace.CreateLetsRace;
import com.example.createletsrace.network.SelectedCartPacket;
import com.example.createletsrace.network.UpdateGameStatePacket;
import com.example.createletsrace.racing.game_states.StateInterface;
import com.example.createletsrace.tracks.RaceTrack;
import com.simibubi.create.Create;

import dev.ryanhcode.sable.api.physics.PhysicsPipeline;
import dev.ryanhcode.sable.api.sublevel.ServerSubLevelContainer;
import dev.ryanhcode.sable.api.sublevel.SubLevelContainer;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import io.netty.buffer.ByteBuf;
import it.unimi.dsi.fastutil.ints.IntList;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.game.ClientboundSetChunkCacheCenterPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.network.PacketDistributor;

public class GameInstance {

    public static final Integer MAX_PLAYERS = 8;

    public enum State {
        UNINITIALIZED(-1),
        WAITING_FOR_PLAYERS(0),
        CART_SELECTION(1),
        TRACK_SELECTION(2),
        RACING(3);

        private final int value;

        State(int value) {
            this.value = value;
        }

        public int getValue() {
            return value;
        }

        private static State fromValue(int value) {
            for (State state : values()) {
                if (state.getValue() == value) {
                    return state;
                }
            }
            throw new IllegalArgumentException("Invalid value for State: " + value);
        }

        public static final StreamCodec<ByteBuf, State> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.INT, State::getValue,
            State::fromValue
        );
    }

    private PlayerRoster players;
    private List<Player> involvedClients;

    private Level world;

    private int currentTrackIndex;
    private RaceTrack currentTrack;

    private State currentState = State.UNINITIALIZED;
    private StateInterface stateImpl;

    public GameInstance(Level world) {
        this.world = world;
        players = new PlayerRoster();
        involvedClients = new ArrayList<>();

        currentTrackIndex = 0;
        currentTrack = null;
    }

    public Level getWorld() {
        return world;
    }

    public void addClient(Player player) {
        involvedClients.add(player);
    }

    public List<Player> getInvolvedClients() {
        return involvedClients;
    }

    public PlayerRoster getPlayerRoster() {
        return players;
    }

    public void StartRace() {
        // players.getServerSideRacers().forEach(racer -> racer.StartRace(world));
    }

    public State getCurrentState() {
        return currentState;
    }

    public void setCurrentState(State newState) {
        this.currentState = newState;
        for (Player player : involvedClients) {
            if(player instanceof ServerPlayer serverPlayer) {
                PacketDistributor.sendToPlayer(serverPlayer, new UpdateGameStatePacket(newState));
            }
            
        }
    }

    public void setCurrentStateFromPlayer(State newState, Player originPlayer) {
        this.currentState = newState;
        for (Player player : involvedClients) {
            if(player != originPlayer && player instanceof ServerPlayer serverPlayer) {
                PacketDistributor.sendToPlayer(serverPlayer, new UpdateGameStatePacket(newState));
            }
        }
    }

    public StateInterface getStateImplementation()
    {
        return stateImpl;
    }

    public void setStateImplmentation(StateInterface state)
    {
        stateImpl = state;
    }

    public void initCartSelection()
    {
        var cartRoster = CreateLetsRace.CART_ROSTERS.get(world);

        for(var racer : players.getRacers())
        {
            if(cartRoster.getPlayerSelection(racer.getRacerId()) == null)
            {
                cartRoster.initPlayerSelection(racer.getRacerId());
                var selectedCart = cartRoster.getPlayerSelection(racer.getRacerId());
                var rider = selectedCart.getRider();

                if(racer.getInvolvedPlayer() instanceof ServerPlayer serverPlayer && rider != null)
                {
                    PacketDistributor.sendToPlayer(serverPlayer, new SelectedCartPacket(racer.getRacerId(), rider.getId()));
                }
            }
        }
    }

    public int getCurrentTrackIndex()
    {
        return currentTrackIndex;
    }

    public void setCurrentTrackIndex(int currentIndex)
    {
        this.currentTrackIndex = currentIndex;
    }

    public void setCurrentTrack(RaceTrack track)
    {
        this.currentTrack = track;
        track.setOccupied(true);
    }

    public RaceTrack getCurrenTrack()
    {
        return this.currentTrack;
    }

    public void SendUpdates()
    {
        LoadChunks();
        LoadEntities();
    }

    private Set<ChunkPos> trackedChunks = new HashSet<>();
    private Map<UUID, Set<ChunkPos>> streamedChunks = new HashMap<>();

    private void LoadChunks()
    {
        Set<ChunkPos> currentChunks = new HashSet<>();
        Set<ChunkPos> centerChunks = new HashSet<>();

        for(var player : players.getRacers())
        {
            var cart = player.getRaceCart();
            var subLevel = cart.getSubLevel();
            if(subLevel == null)
            {
                return;
            }

            var globalPos = subLevel.lastPose().position();

            var chunkPosX = SectionPos.blockToSectionCoord(globalPos.x());
            var chunkPosZ = SectionPos.blockToSectionCoord(globalPos.z());

            centerChunks.add(new ChunkPos(chunkPosX, chunkPosZ));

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
        }
             
        if(world instanceof ServerLevel serverLevel)
        {
            int requiredViewDistance = serverLevel.getServer().getPlayerList().getViewDistance();
            for(var player : CreateLetsRace.GAME_INSTANCES.keySet())
            {
                if(player instanceof ServerPlayer serverPlayer)
                {
                    ChunkPos playerChunk = new ChunkPos(SectionPos.blockToSectionCoord(serverPlayer.position().x()), SectionPos.blockToSectionCoord(serverPlayer.position().z()));
                    for(var center : centerChunks)
                    {
                        int distance = Math.max(
                            Math.abs(playerChunk.x - center.x),
                            Math.abs(playerChunk.z - center.z)
                        );
                        requiredViewDistance = Math.max(requiredViewDistance, distance + 13);
                    }
                }
            }
            if (serverLevel.getServer().getPlayerList().getViewDistance() < requiredViewDistance) {
                // serverLevel.getServer().getPlayerList().setViewDistance(requiredViewDistance);
            }

            var newChunks = new HashSet<>(currentChunks);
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

            for(var center : centerChunks)
            {
                serverLevel.getChunkSource().addRegionTicket(
                    TicketType.PLAYER,
                    center,
                    3,
                    center
                ); 

            }

            var involvedPlayers = CreateLetsRace.GAME_INSTANCES.keySet();
            for(var player : involvedPlayers)
            {
                if(player instanceof ServerPlayer serverPlayer)
                {
                    Set<ChunkPos> sentChunks = streamedChunks.computeIfAbsent(
                        serverPlayer.getUUID(), uuid -> new HashSet<>()
                    );
                    Set<ChunkPos> playerNewChunks = new HashSet<>(currentChunks);
                    playerNewChunks.removeAll(sentChunks);

                    ChunkPos chunk1 = null;
                    ChunkPos chunk2 = null;
                    for(var center : centerChunks)
                    {
                        serverPlayer.connection.send(new ClientboundSetChunkCacheCenterPacket(center.x, center.z));

                        if(chunk1 == null)
                        {
                            chunk1 = center;
                            continue;
                        }

                        if(chunk2 == null)
                        {
                            chunk2 = center;
                        }
                    }
                    
                    for(var chunk : playerNewChunks)
                    {
                        serverPlayer.connection.chunkSender.markChunkPendingToSend(serverLevel.getChunk(chunk.x, chunk.z));
                    }

                    sentChunks.addAll(playerNewChunks);
                    sentChunks.retainAll(currentChunks);
                }
            }
        }
        trackedChunks = currentChunks;
    }

    private Set<Entity> trackedEntities = new HashSet<>();

    private void LoadEntities()
    {

        var currentEntities = new HashSet<Entity>();

        for(var player : players.getRacers())
        {
            var cart = player.getRaceCart();
            var subLevel = cart.getSubLevel();
            if(subLevel == null)
            {
                return;
            }

            if(world instanceof ServerLevel serverLevel)
            {
                var boundingBox = subLevel.boundingBox().toMojang().inflate(16 * 6);

                serverLevel.getEntities((Entity) null, boundingBox, entity -> true).forEach(entity -> {
                    currentEntities.add(entity);
                });

            }
        }

        var newEntities = new HashSet<>(currentEntities);
        newEntities.removeAll(trackedEntities);

        var staleEntities = new HashSet<>(trackedEntities);
        staleEntities.removeAll(currentEntities);

        if(world instanceof ServerLevel serverLevel)
        {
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
                }
            }
        }
        trackedEntities = currentEntities;
    }

    public void TeleportCarts()
    {
        var firstCheckpoint = currentTrack.getFirstCheckpoint();
        var centerPos = firstCheckpoint.getCenter();
        var yawRotation = firstCheckpoint.getRotation();

        int idx = 0;
        for(var racer : players.getRacers())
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

    public void tick() {
        switch (currentState) {
            case UNINITIALIZED:
                break;
            case WAITING_FOR_PLAYERS:
                break;
            case CART_SELECTION:
                break;
            case TRACK_SELECTION:
                break;
            case RACING:
                SendUpdates();
                if(stateImpl != null)
                {
                    stateImpl.tick();
                }
                break;
        }
    }
    
}
