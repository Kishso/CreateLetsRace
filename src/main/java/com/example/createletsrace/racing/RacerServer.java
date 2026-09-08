package com.example.createletsrace.racing;

import com.example.createletsrace.CreateLetsRace;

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

    public RaceCart GetRaceCart() {
        return raceCart;
    }

    public void SetRaceCart(RaceCart cart) {
        this.raceCart = cart;
    }

    public void StartRace(Level world) {
        raceCart.InitRedstoneLinks();
        CreateLetsRace.LOGGER.info("Race started for racer: " + racerId);
    }

    public void StopRace() {
        raceCart.RemoveRedstoneLinks();
        CreateLetsRace.LOGGER.info("Race stopped for racer: " + racerId);
    }

}
