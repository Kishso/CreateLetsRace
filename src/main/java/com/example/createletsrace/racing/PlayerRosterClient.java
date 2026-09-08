package com.example.createletsrace.racing;

import com.example.createletsrace.CreateLetsRace;
import com.example.createletsrace.controller.PlayerController;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;

public class PlayerRosterClient {

    private List<RacerClient> racers;
    private HashMap<Integer, PlayerController> pendingPlayerRequests;

    public PlayerRosterClient() {
        this.racers = new ArrayList<>();
        this.pendingPlayerRequests = new HashMap<>();
    }

    public RacerClient getRacer(String racerId)
    {
        for(var racer : racers)
        {
            if(racerId.equals(racer.getRacerId()))
            {
                return racer;
            }
        }
        return null;
    }

    public Collection<RacerClient> getRacers()
    {
        return racers;
    }

    public void addPendingRacerRequest(int joystickId, PlayerController controller) {
        CreateLetsRace.LOGGER.info("Adding pending racer request for joystick ID: " + joystickId);
        pendingPlayerRequests.put(joystickId, controller);
    }

    public void removePendingRacerRequest(int joystickId) {
        CreateLetsRace.LOGGER.info("Removing pending racer request for joystick ID: " + joystickId);
        pendingPlayerRequests.remove(joystickId);
    }

    public void acceptPendingRacerRequest(int joystickId, String racerId) {
        CreateLetsRace.LOGGER.info("Accepting pending racer request for joystick ID: " + joystickId);
        PlayerController controller = pendingPlayerRequests.get(joystickId);
        if (controller != null) {
            racers.add(new RacerClient(racerId, controller));
            pendingPlayerRequests.remove(joystickId);
        }
    }

    public void pollRacerInputs() {
        for (RacerClient racer : racers) {
            racer.pollController();
        }
    }
    
}
