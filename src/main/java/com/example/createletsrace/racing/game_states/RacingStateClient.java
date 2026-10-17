package com.example.createletsrace.racing.game_states;

import com.example.createletsrace.racing.GameInstanceClient;
import com.example.createletsrace.render.RacingScreen;

import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

public class RacingStateClient implements StateInterfaceClient{

    private GameInstanceClient gameInstanceClient;

    public RacingStateClient(GameInstanceClient gameinstance)
    {
        this.gameInstanceClient = gameinstance;
    }

    @Override
    public void tick() {
        return;
    }
    
}
