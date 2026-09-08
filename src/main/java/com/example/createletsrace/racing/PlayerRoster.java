package com.example.createletsrace.racing;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import com.example.createletsrace.CreateLetsRace;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

public class PlayerRoster {

    private HashMap<String, Racer> racers;

    private boolean isRaceActive = false;

    public PlayerRoster() {
        this.racers = new HashMap<>();
    }

    public int getPlayerCount() {
        return racers.size();
    }

    public void addRacer(Racer racer) {
        CreateLetsRace.LOGGER.info("Adding {} to player roster", racer.getRacerId());
        racers.put(racer.getRacerId(), racer);
    }

    public Racer getRacer(String racerId) {
        return racers.get(racerId);
    }

    public Collection<Racer> getRacers()
    {
        return racers.values();
    }

    public void StartRace(Level world) {
        for (Racer racer : racers.values()) {
            // racer.StartRace(world);
        }

        isRaceActive = true;
    }

    public void StopRace() {
        for (Racer racer : racers.values()) {
            // racer.StopRace();
        }

        isRaceActive = false;
    }

    public boolean isRaceActive()
    {
        return isRaceActive;
    }
}