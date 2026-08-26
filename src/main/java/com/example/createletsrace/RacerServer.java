package com.example.createletsrace;

import com.simibubi.create.Create;

import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;

public class RacerServer {
    private String racerId;
    private RaceCart raceCart;

    public RacerServer(String racerId) {
        this.racerId = racerId;
    }

    public String getRacerId() {
        return racerId;
    }

    RaceCart GetRaceCart() {
        return raceCart;
    }

    void SetRaceCart(RaceCart cart) {
        this.raceCart = cart;
    }

    public void StartRace(Level world) {
        raceCart.InitRedstoneLinks(world);
        CreateLetsRace.LOGGER.info("Race started for racer: " + racerId);
    }

    public void StopRace() {
        raceCart.RemoveRedstoneLinks();
        CreateLetsRace.LOGGER.info("Race stopped for racer: " + racerId);
    }

}
