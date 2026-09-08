package com.example.createletsrace.racing;

import net.minecraft.world.entity.player.Player;

public class Racer {

    private String racerId;
    private Player involvedPlayer;

    private RaceCart selectedRaceCart;

    private boolean isHost;

    public Racer(String racerId, Player involvedPlayer) {
        this.racerId = racerId;
        this.involvedPlayer = involvedPlayer;
        isHost = false;
        selectedRaceCart = null;
    }

    public String getRacerId() {
        return racerId;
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
    }

    public void deselectRaceCart()
    {
        selectedRaceCart = null;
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
