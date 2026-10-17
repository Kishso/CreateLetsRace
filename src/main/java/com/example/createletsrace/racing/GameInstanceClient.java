package com.example.createletsrace.racing;

import org.lwjgl.glfw.GLFW;

import com.example.createletsrace.CreateLetsRace;
import com.example.createletsrace.controller.ControllerListener;
import com.example.createletsrace.controller.PlayerController;
import com.example.createletsrace.network.NewPlayerRequestPacket;
import com.example.createletsrace.network.NewPlayerResponsePacket;
import com.example.createletsrace.network.UpdateGameStatePacket;

import net.neoforged.neoforge.network.PacketDistributor;

public class GameInstanceClient {

    GameInstance.State currentState = GameInstance.State.UNINITIALIZED;

    PlayerRosterClient players;

    public GameInstanceClient() {
        // Initialize client-side game instance
        this.players = new PlayerRosterClient();
    }

    public GameInstance.State getCurrentState() {
        return currentState;
    }

    public void setCurrentState(GameInstance.State newState) {
        this.currentState = newState;
        PacketDistributor.sendToServer(new UpdateGameStatePacket(newState));
    }
    
    public void setCurrentStateFromServer(GameInstance.State newState) {
        this.currentState = newState;
    }

    public PlayerRosterClient getPlayerRoster() {
        return players;
    }

    public void tick() {
        // Client-side tick logic for the game instance
        switch (currentState) {
            case UNINITIALIZED:
                // Handle uninitialized state
                break;
            case WAITING_FOR_PLAYERS:
                GLFW.glfwPollEvents();
                checkForNewPlayers();
                players.pollRacerInputs();
                break;
            case CART_SELECTION:
                // Handle cart selection state
                GLFW.glfwPollEvents();
                players.pollRacerInputs();
                break;
            case TRACK_SELECTION:
                // Handle track selection state
                GLFW.glfwPollEvents();
                players.pollRacerInputs();
                break;
            case RACING:
                // Handle racing state
                GLFW.glfwPollEvents();
                players.pollRacerInputs();
                break;
        }
    }

    private void checkForNewPlayers() {
        // Logic to check for new players joining the game instance
        var newControllers = ControllerListener.checkNewPlayerControllers();
        if(newControllers.isEmpty())
        {
            return;
        }

        if(com.example.createletsrace.Config.ENABLE_MULTIPLE_RACERS_PER_CLIENT.isTrue())
        {
            // Process the newly detected controllers
            for(var controller : newControllers) {
                // Handle new player controller
                players.addPendingRacerRequest(controller.getJoystickId(), controller);
                PacketDistributor.sendToServer(new NewPlayerRequestPacket(controller.getJoystickId()));
            }
        }
        else
        {
            if(players.getRacers().size() > 0)
            {
                return;
            }
            
            var controller = newControllers.get(0);

            players.addPendingRacerRequest(controller.getJoystickId(), controller);
            PacketDistributor.sendToServer(new NewPlayerRequestPacket(controller.getJoystickId()));
        }
        
    }
}
