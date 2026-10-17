package com.example.createletsrace.racing;

import com.example.createletsrace.network.NotifyPacket;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.network.PacketDistributor;

public class Racer {

    public class CameraUtils
    {
        int yawRate = 0;
        int pitchRate = 0;
        Racer racer;

        CameraUtils(Racer racer)
        {
            this.racer = racer;
        }

        public void setYawRate(int increment)
        {
            yawRate = increment;
        }

        public void setPitchRate(int increment)
        {
            pitchRate = increment;
        }

        public void tick()
        {
            // Align rider rotation with cart rotation
            var entity = racer.getRiderEntity();
            var newYaw = entity.getYRot() + yawRate;
            var newPitch = entity.getXRot() + pitchRate;

            // 2. Force teleport packet to override client-side prediction and lock orientation
            if(entity instanceof ServerPlayer player)
            {
                player.connection.teleport(
                        player.getX(), player.getY(), player.getZ(),
                        Mth.wrapDegrees(newYaw), Mth.wrapDegrees(newPitch)
                );
            }
        }

    }

    private String racerId;

    private Player involvedPlayer;
    private Entity riderEntity;

    private RaceCart selectedRaceCart;
    private CameraUtils cameraUtils;

    private boolean isHost;

    public Racer(String racerId, Player involvedPlayer) {
        this.racerId = racerId;
        this.involvedPlayer = involvedPlayer;
        isHost = false;
        selectedRaceCart = null;

        riderEntity = involvedPlayer;
        
        cameraUtils = new CameraUtils(this);
    }

    public CameraUtils getCameraUtil()
    {
        return cameraUtils;
    }

    public String getRacerId() {
        return racerId;
    }

    public Entity getRiderEntity()
    {
        return riderEntity;
    }

    public void setRiderEntity(Entity entity)
    {
        riderEntity = entity;
    }

    public boolean isHost() {
        return isHost;
    }

    public void markAsHost() {
        isHost = true;
    }

    public void selectRaceCart(RaceCart cart)
    {
        selectedRaceCart = cart;
        if(involvedPlayer instanceof ServerPlayer serverPlayer)
        {
            PacketDistributor.sendToPlayer(serverPlayer, 
                new NotifyPacket("Cart Selection",
                racerId + " has selected vehicle " + cart.getCartId()));
        }
    }

    public void deselectRaceCart()
    {
        selectedRaceCart = null;
        if(involvedPlayer instanceof ServerPlayer serverPlayer)
        {
            PacketDistributor.sendToPlayer(serverPlayer, 
                new NotifyPacket("Cart Selection",
                racerId + " has unselected vehicle"));
        }
    }

    public boolean hasSelectedRaceCart()
    {
        return (selectedRaceCart != null);
    }

    public RaceCart getRaceCart()
    {
        return selectedRaceCart;
    }

    public Player getInvolvedPlayer()
    {
        return involvedPlayer;
    }
    
}
