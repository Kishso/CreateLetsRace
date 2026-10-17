package com.example.createletsrace.racing.game_states;

import com.example.createletsrace.controller.ControllerInput;
import com.example.createletsrace.network.ControllerInputPacket;
import com.example.createletsrace.racing.GameInstance;

import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public class WaitingForPlayersState implements StateInterface {

    private GameInstance gameInstance;

    public WaitingForPlayersState(GameInstance gameInstance)
    {
        this.gameInstance = gameInstance;
    }

    @Override
    public void handleInput(ControllerInputPacket payload, IPayloadContext context) {
        var racer = gameInstance.getPlayerRoster().getRacer(payload.racerId());
        if(racer != null && racer.isHost() && payload.input() == ControllerInput.Select && payload.value() == 1) {
            
            gameInstance.setCurrentState(GameInstance.State.CART_SELECTION);
            gameInstance.setStateImplmentation(new CartSelectionState(gameInstance));

            if(context.player() instanceof ServerPlayer serverPlayer)
            {
                // Display message
                serverPlayer.connection.send(new ClientboundSetTitlesAnimationPacket(10, 70, 20));
                // Send the main title component
                serverPlayer.connection.send(new ClientboundSetTitleTextPacket(Component.literal("Select Carts!")));
            }
        }
    }

    @Override
    public void tick() {
        // TODO Auto-generated method stub
    }
    
}
