package com.example.createletsrace.racing;

import com.example.createletsrace.controller.PlayerController;


public class RacerClient {

    private final String racerId;
    private PlayerController controller;
    private int riderEntityId;

    public RacerClient(String racerId, PlayerController controller) {
        this.racerId = racerId;
        this.controller = controller;
        riderEntityId = -1;
    }

    public String getRacerId() {
        return racerId;
    }

    public int getRiderEntityId()
    {
        return riderEntityId;
    }

    public void setRiderEntityId(int entityId)
    {
        this.riderEntityId = entityId;
    }

    public void pollController() {
        if (controller != null) {
            controller.pollInputs(racerId);
        }
    }
}
