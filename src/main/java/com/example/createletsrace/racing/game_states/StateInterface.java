package com.example.createletsrace.racing.game_states;

import com.example.createletsrace.network.ControllerInputPacket;

import net.neoforged.neoforge.network.handling.IPayloadContext;

public interface StateInterface {

    public void handleInput(ControllerInputPacket payload, IPayloadContext context);

    public void tick();
    
}
