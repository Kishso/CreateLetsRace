package com.example.createletsrace;

import java.util.ArrayList;
import java.util.List;

import org.lwjgl.glfw.GLFW;
import org.lwjgl.glfw.GLFWGamepadState;
import org.lwjgl.glfw.GLFWKeyCallback;

import com.google.common.eventbus.Subscribe;

import net.minecraft.client.Minecraft;
import net.neoforged.neoforge.network.PacketDistributor;


public class RacerClient {

    private static final GLFWGamepadState GAMEPAD_STATE = GLFWGamepadState.create();
    private static List<Integer> selectedJoystickIds = new ArrayList<>();

    private final String racerId;

    private int selectedJoystickId = -1; // No joystick selected initially

    private boolean isAccelrating = false;
    private boolean isBraking = false;
    private boolean isTurningLeft = false;
    private boolean isTurningRight = false;

    private boolean isRespawning = false;
    private boolean isStoppingRace = false;

    private RacerClient(String racerId, int selectedJoystickId) {
        this.racerId = racerId;
        this.selectedJoystickId = selectedJoystickId;
    }

    public String getRacerId() {
        return racerId;
    }

    public static RacerClient WaitForControllerSelection(String racerId) {
        // Wait for the player to Select 'A' on a controller to select it as the primary controller for this racer
        int selectedJoystickId = -1;
        while (selectedJoystickId == -1) {
            for (int i = GLFW.GLFW_JOYSTICK_1; i <= GLFW.GLFW_JOYSTICK_16; i++) {
                if (GLFW.glfwJoystickPresent(i)) {
                    if (GLFW.glfwGetGamepadState(i, GAMEPAD_STATE)) {
                        if (GAMEPAD_STATE.buttons(GLFW.GLFW_GAMEPAD_BUTTON_A) == GLFW.GLFW_PRESS) {
                            if(!selectedJoystickIds.contains(i)) {
                                selectedJoystickIds.add(i);
                                selectedJoystickId = i;
                                CreateLetsRace.LOGGER.info("Joystick " + i + " selected as primary controller for racerId: " + racerId);
                            }
                            break;
                        }
                    }
                }
            }

            // Or Use Keyboard Input
            GLFWwindow* currentWindow = glfwGetCurrentContext();
            
            if(GLFW.glfw)
        }
        return new RacerClient(racerId, selectedJoystickId);
    }

    void PollControllerInputs() {
        if (selectedJoystickId != -1) {
            if (GLFW.glfwGetGamepadState(selectedJoystickId, GAMEPAD_STATE)) {
                // Process gamepad inputs
                boolean buttonA = GAMEPAD_STATE.buttons(GLFW.GLFW_GAMEPAD_BUTTON_A) == GLFW.GLFW_PRESS;
                boolean buttonB = GAMEPAD_STATE.buttons(GLFW.GLFW_GAMEPAD_BUTTON_B) == GLFW.GLFW_PRESS;

                boolean joystickLeftX = GAMEPAD_STATE.axes(GLFW.GLFW_GAMEPAD_AXIS_LEFT_X) < -0.5f;
                boolean joystickRightX = GAMEPAD_STATE.axes(GLFW.GLFW_GAMEPAD_AXIS_LEFT_X) > 0.5f;

                boolean buttonPadUp = GAMEPAD_STATE.buttons(GLFW.GLFW_GAMEPAD_BUTTON_Y) == GLFW.GLFW_PRESS;
                boolean backButton = GAMEPAD_STATE.buttons(GLFW.GLFW_GAMEPAD_BUTTON_BACK) == GLFW.GLFW_PRESS;

                // Forward inputs to server
                if(buttonA != isAccelrating) {
                    isAccelrating = buttonA;
                    ForwardInput(RaceCartInputs.Accelerate, buttonA);
                }

                if(buttonB != isBraking) {
                    isBraking = buttonB;
                    ForwardInput(RaceCartInputs.Brake, buttonB);
                }

                if(joystickLeftX != isTurningLeft) {
                    isTurningLeft = joystickLeftX;
                    ForwardInput(RaceCartInputs.TurnLeft, joystickLeftX);
                }

                if(joystickRightX != isTurningRight) {
                    isTurningRight = joystickRightX;
                    ForwardInput(RaceCartInputs.TurnRight, joystickRightX);
                }

                if(buttonPadUp != isRespawning) {
                    isRespawning = buttonPadUp;
                    ForwardInput(RaceCartInputs.RespawnCart, buttonPadUp);
                }

                if(backButton != isStoppingRace) {
                    isStoppingRace = backButton;
                    ForwardInput(RaceCartInputs.StopRace, backButton);
                }
            }
        }
    }

    void ForwardInput(RaceCartInputs input, boolean isPressed) {
        // Get input devices from system
        if(Minecraft.getInstance().getConnection() != null) {
            PacketDistributor.sendToServer(new ControllerInputPacket(racerId, input, isPressed));
        }
    }
    

    
}
