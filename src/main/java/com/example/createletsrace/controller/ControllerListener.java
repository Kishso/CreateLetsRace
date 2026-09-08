package com.example.createletsrace.controller;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;

import org.lwjgl.glfw.GLFW;
import org.lwjgl.glfw.GLFWGamepadState;

public class ControllerListener {

    public static final GLFWGamepadState GAMEPAD_STATE = GLFWGamepadState.create();

    private static HashMap<Integer, PlayerController> selectedJoystickIds = new HashMap<>();
    
    public static List<PlayerController> checkNewPlayerControllers() {
        // Logic to check for controller input
        var newControllers = new ArrayList<PlayerController>();
        for (int i = GLFW.GLFW_JOYSTICK_1; i <= GLFW.GLFW_JOYSTICK_16; i++) {
            if (GLFW.glfwJoystickPresent(i)) {
                if (GLFW.glfwGetGamepadState(i, GAMEPAD_STATE)) {
                    if (GAMEPAD_STATE.buttons(GLFW.GLFW_GAMEPAD_BUTTON_A) == GLFW.GLFW_PRESS) {
                        if(!selectedJoystickIds.containsKey(i)) {
                            selectedJoystickIds.put(i, new PlayerController(i));
                            newControllers.add(selectedJoystickIds.get(i));
                        }
                        break;
                    }
                }
            }
        }
        return newControllers;
    }

}
