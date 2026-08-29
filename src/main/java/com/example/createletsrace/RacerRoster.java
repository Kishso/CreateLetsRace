package com.example.createletsrace;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

class RacerRoster {
    private List<RacerClient> clientSideRacers;
    private List<RacerServer> serverSideRacers;

    private List<Player> involvedPlayers;

    public RacerRoster() {
        this.clientSideRacers = new ArrayList<>();
        this.serverSideRacers = new ArrayList<>();
        this.involvedPlayers = new ArrayList<>();
    }

    public void addClientRacer(RacerClient racer) {
        clientSideRacers.add(racer);
    }

    public void addServerRacer(RacerServer racer) {
        serverSideRacers.add(racer);
    }

    public void addInvolvedPlayer(Player player)
    {
        involvedPlayers.add(player);
    }

    public List<RacerClient> getClientSideRacers() {
        return clientSideRacers;
    }

    public RacerClient getClientRacerById(String racerId) {
        for (RacerClient racer : clientSideRacers) {
            if (racer.getRacerId().equals(racerId)) {
                return racer;
            }
        }
        return null; // Return null if no racer with the given ID is found
    }

    public List<RacerServer> getServerSideRacers() {
        return serverSideRacers;
    }

    public RacerServer getServerRacerById(String racerId) {
        for (RacerServer racer : serverSideRacers) {
            if (racer.getRacerId().equals(racerId)) {
                return racer;
            }
        }
        return null; // Return null if no racer with the given ID is found
    }

    public List<Player> getInvolvedPlayers()
    {
        return involvedPlayers;
    }

    public void StartRace(Level world) {
        for (RacerServer racer : serverSideRacers) {
            racer.StartRace(world);
        }
    }

    public void StopRace() {
        for (RacerServer racer : serverSideRacers) {
            racer.StopRace();
        }
    }

    public void PollRacerInputs() {
        for (RacerClient racer : clientSideRacers) {
            racer.PollControllerInputs();
        }
    }
}