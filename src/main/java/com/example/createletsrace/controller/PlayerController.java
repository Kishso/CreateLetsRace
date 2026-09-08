package com.example.createletsrace.controller;

import java.util.HashMap;

import org.lwjgl.glfw.GLFW;

import com.example.createletsrace.network.ControllerInputPacket;
import com.example.createletsrace.racing.RaceCartInputs;

import net.neoforged.neoforge.network.PacketDistributor;

public class PlayerController {

    private int joystickId;

    private HashMap<ControllerInput, Byte> inputStates;

    PlayerController(int joystickId) {
        // Default constructor
        this.joystickId = joystickId;
        this.inputStates = new HashMap<>();

        if(ControllerListener.GAMEPAD_STATE.buttons(GLFW.GLFW_GAMEPAD_BUTTON_A) != inputStates.getOrDefault(ControllerInput.Select, (byte)0)) {
                inputStates.put(ControllerInput.Select, (byte)ControllerListener.GAMEPAD_STATE.buttons(GLFW.GLFW_GAMEPAD_BUTTON_A));
        }
    }

    public int getJoystickId() {
        return joystickId;
    }

    public void pollInputs(String racerId) {
        // Logic to poll input from the controller
        if (GLFW.glfwGetGamepadState(joystickId, ControllerListener.GAMEPAD_STATE)) {
            
            if(ControllerListener.GAMEPAD_STATE.buttons(GLFW.GLFW_GAMEPAD_BUTTON_A) != inputStates.getOrDefault(ControllerInput.Select, (byte)0)) {
                inputStates.put(ControllerInput.Select, (byte)ControllerListener.GAMEPAD_STATE.buttons(GLFW.GLFW_GAMEPAD_BUTTON_A));
                PacketDistributor.sendToServer(new ControllerInputPacket(racerId, ControllerInput.Select, ControllerListener.GAMEPAD_STATE.buttons(GLFW.GLFW_GAMEPAD_BUTTON_A)));
            }

            if(ControllerListener.GAMEPAD_STATE.buttons(GLFW.GLFW_GAMEPAD_BUTTON_B) != inputStates.getOrDefault(ControllerInput.Back, (byte)0)) {
                inputStates.put(ControllerInput.Back, (byte)ControllerListener.GAMEPAD_STATE.buttons(GLFW.GLFW_GAMEPAD_BUTTON_B));
                PacketDistributor.sendToServer(new ControllerInputPacket(racerId, ControllerInput.Back, ControllerListener.GAMEPAD_STATE.buttons(GLFW.GLFW_GAMEPAD_BUTTON_B)));
            }

            if(ControllerListener.GAMEPAD_STATE.buttons(GLFW.GLFW_GAMEPAD_BUTTON_X) != inputStates.getOrDefault(ControllerInput.Use, (byte)0)) {
                inputStates.put(ControllerInput.Use, (byte)ControllerListener.GAMEPAD_STATE.buttons(GLFW.GLFW_GAMEPAD_BUTTON_X));
                PacketDistributor.sendToServer(new ControllerInputPacket(racerId, ControllerInput.Use, ControllerListener.GAMEPAD_STATE.buttons(GLFW.GLFW_GAMEPAD_BUTTON_X)));
            }

            if(ControllerListener.GAMEPAD_STATE.buttons(GLFW.GLFW_GAMEPAD_BUTTON_Y) != inputStates.getOrDefault(ControllerInput.Respawn, (byte)0)) {
                inputStates.put(ControllerInput.Respawn, (byte)ControllerListener.GAMEPAD_STATE.buttons(GLFW.GLFW_GAMEPAD_BUTTON_Y));
                PacketDistributor.sendToServer(new ControllerInputPacket(racerId, ControllerInput.Respawn, ControllerListener.GAMEPAD_STATE.buttons(GLFW.GLFW_GAMEPAD_BUTTON_Y)));
            }

            if(ControllerListener.GAMEPAD_STATE.buttons(GLFW.GLFW_GAMEPAD_BUTTON_DPAD_UP) != inputStates.getOrDefault(ControllerInput.DpadUp, (byte)0)) {
                inputStates.put(ControllerInput.DpadUp, (byte)ControllerListener.GAMEPAD_STATE.buttons(GLFW.GLFW_GAMEPAD_BUTTON_DPAD_UP));
                PacketDistributor.sendToServer(new ControllerInputPacket(racerId, ControllerInput.DpadUp, ControllerListener.GAMEPAD_STATE.buttons(GLFW.GLFW_GAMEPAD_BUTTON_DPAD_UP)));
            }

            if(ControllerListener.GAMEPAD_STATE.buttons(GLFW.GLFW_GAMEPAD_BUTTON_DPAD_DOWN) != inputStates.getOrDefault(ControllerInput.DpadDown, (byte)0)) {
                inputStates.put(ControllerInput.DpadDown, (byte)ControllerListener.GAMEPAD_STATE.buttons(GLFW.GLFW_GAMEPAD_BUTTON_DPAD_DOWN));
                PacketDistributor.sendToServer(new ControllerInputPacket(racerId, ControllerInput.DpadDown, ControllerListener.GAMEPAD_STATE.buttons(GLFW.GLFW_GAMEPAD_BUTTON_DPAD_DOWN)));
            }

            if(ControllerListener.GAMEPAD_STATE.buttons(GLFW.GLFW_GAMEPAD_BUTTON_DPAD_LEFT) != inputStates.getOrDefault(ControllerInput.DpadLeft, (byte)0)) {
                inputStates.put(ControllerInput.DpadLeft, (byte)ControllerListener.GAMEPAD_STATE.buttons(GLFW.GLFW_GAMEPAD_BUTTON_DPAD_LEFT));
                PacketDistributor.sendToServer(new ControllerInputPacket(racerId, ControllerInput.DpadLeft, ControllerListener.GAMEPAD_STATE.buttons(GLFW.GLFW_GAMEPAD_BUTTON_DPAD_LEFT)));
            }

            if(ControllerListener.GAMEPAD_STATE.buttons(GLFW.GLFW_GAMEPAD_BUTTON_DPAD_RIGHT) != inputStates.getOrDefault(ControllerInput.DpadRight, (byte)0)) {
                inputStates.put(ControllerInput.DpadRight, (byte)ControllerListener.GAMEPAD_STATE.buttons(GLFW.GLFW_GAMEPAD_BUTTON_DPAD_RIGHT));
                PacketDistributor.sendToServer(new ControllerInputPacket(racerId, ControllerInput.DpadRight, ControllerListener.GAMEPAD_STATE.buttons(GLFW.GLFW_GAMEPAD_BUTTON_DPAD_RIGHT)));
            }

            var joystickX = (byte)(ControllerListener.GAMEPAD_STATE.axes(GLFW.GLFW_GAMEPAD_AXIS_LEFT_X) * 100);
            if(joystickX != inputStates.getOrDefault(ControllerInput.JoystickX, (byte)0)) {
                inputStates.put(ControllerInput.JoystickX, joystickX);
                PacketDistributor.sendToServer(new ControllerInputPacket(racerId, ControllerInput.JoystickX, joystickX));
            }

            var joystickY = (byte)(ControllerListener.GAMEPAD_STATE.axes(GLFW.GLFW_GAMEPAD_AXIS_LEFT_Y) * 100);
            if(joystickY != inputStates.getOrDefault(ControllerInput.JoystickY, (byte)0)) {
                inputStates.put(ControllerInput.JoystickY, joystickY);
                PacketDistributor.sendToServer(new ControllerInputPacket(racerId, ControllerInput.JoystickY, joystickY));
            }

            if(ControllerListener.GAMEPAD_STATE.buttons(GLFW.GLFW_GAMEPAD_BUTTON_START) != inputStates.getOrDefault(ControllerInput.Menu, (byte)0)) {
                inputStates.put(ControllerInput.Menu, (byte)ControllerListener.GAMEPAD_STATE.buttons(GLFW.GLFW_GAMEPAD_BUTTON_START));
                PacketDistributor.sendToServer(new ControllerInputPacket(racerId, ControllerInput.Menu, ControllerListener.GAMEPAD_STATE.buttons(GLFW.GLFW_GAMEPAD_BUTTON_START)));
            }
        }
    }
    
}
