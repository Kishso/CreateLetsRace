package com.example.createletsrace.controller;

import java.util.HashMap;

import org.lwjgl.glfw.GLFW;

import com.example.createletsrace.network.ControllerInputPacket;

import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.neoforged.neoforge.network.PacketDistributor;

import dev.ryanhcode.sable.mixinhelpers.camera.new_camera_types.SableCameraTypes;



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

            var leftJoystickX = (byte)(ControllerListener.GAMEPAD_STATE.axes(GLFW.GLFW_GAMEPAD_AXIS_LEFT_X) * 100);
            if(leftJoystickX != inputStates.getOrDefault(ControllerInput.LeftJoystickX, (byte)0)) {
                inputStates.put(ControllerInput.LeftJoystickX, leftJoystickX);
                PacketDistributor.sendToServer(new ControllerInputPacket(racerId, ControllerInput.LeftJoystickX, leftJoystickX));
            }

            var leftJoystickY = (byte)(ControllerListener.GAMEPAD_STATE.axes(GLFW.GLFW_GAMEPAD_AXIS_LEFT_Y) * 100);
            if(leftJoystickY != inputStates.getOrDefault(ControllerInput.LeftJoystickY, (byte)0)) {
                inputStates.put(ControllerInput.LeftJoystickY, leftJoystickY);
                PacketDistributor.sendToServer(new ControllerInputPacket(racerId, ControllerInput.LeftJoystickY, leftJoystickY));
            }

            if(ControllerListener.GAMEPAD_STATE.buttons(GLFW.GLFW_GAMEPAD_BUTTON_LEFT_THUMB) != inputStates.getOrDefault(ControllerInput.LeftJoystickPress, (byte)0)) {
                inputStates.put(ControllerInput.LeftJoystickPress, (byte)ControllerListener.GAMEPAD_STATE.buttons(GLFW.GLFW_GAMEPAD_BUTTON_LEFT_THUMB));
                PacketDistributor.sendToServer(new ControllerInputPacket(racerId, ControllerInput.LeftJoystickPress, ControllerListener.GAMEPAD_STATE.buttons(GLFW.GLFW_GAMEPAD_BUTTON_LEFT_THUMB)));
            }

            var rightJoystickX = (byte)(ControllerListener.GAMEPAD_STATE.axes(GLFW.GLFW_GAMEPAD_AXIS_RIGHT_X) * 100);
            if(rightJoystickX != inputStates.getOrDefault(ControllerInput.RightJoystickX, (byte)0)) {
                inputStates.put(ControllerInput.RightJoystickX, rightJoystickX);
                PacketDistributor.sendToServer(new ControllerInputPacket(racerId, ControllerInput.RightJoystickX, rightJoystickX));
            }

            var rightJoystickY = (byte)(ControllerListener.GAMEPAD_STATE.axes(GLFW.GLFW_GAMEPAD_AXIS_RIGHT_Y) * 100);
            if(rightJoystickY != inputStates.getOrDefault(ControllerInput.RightJoystickY, (byte)0)) {
                inputStates.put(ControllerInput.RightJoystickY, rightJoystickY);
                PacketDistributor.sendToServer(new ControllerInputPacket(racerId, ControllerInput.RightJoystickY, rightJoystickY));
            }

            if(ControllerListener.GAMEPAD_STATE.buttons(GLFW.GLFW_GAMEPAD_BUTTON_RIGHT_THUMB) != inputStates.getOrDefault(ControllerInput.RightJoystickPress, (byte)0)) {
                inputStates.put(ControllerInput.RightJoystickPress, (byte)ControllerListener.GAMEPAD_STATE.buttons(GLFW.GLFW_GAMEPAD_BUTTON_RIGHT_THUMB));
                
                if(inputStates.get(ControllerInput.RightJoystickPress) == 1)
                {
                    var cameraType = Minecraft.getInstance().options.getCameraType();
                    if(cameraType == CameraType.FIRST_PERSON)
                        Minecraft.getInstance().options.setCameraType(CameraType.THIRD_PERSON_BACK);
                    else if(cameraType == CameraType.THIRD_PERSON_BACK)
                        Minecraft.getInstance().options.setCameraType(SableCameraTypes.SUB_LEVEL_VIEW);
                    else if(cameraType == SableCameraTypes.SUB_LEVEL_VIEW)
                        Minecraft.getInstance().options.setCameraType(CameraType.FIRST_PERSON);
                    else
                        Minecraft.getInstance().options.setCameraType(SableCameraTypes.SUB_LEVEL_VIEW);
                }
            }

            if(ControllerListener.GAMEPAD_STATE.buttons(GLFW.GLFW_GAMEPAD_BUTTON_START) != inputStates.getOrDefault(ControllerInput.Menu, (byte)0)) {
                inputStates.put(ControllerInput.Menu, (byte)ControllerListener.GAMEPAD_STATE.buttons(GLFW.GLFW_GAMEPAD_BUTTON_START));
                PacketDistributor.sendToServer(new ControllerInputPacket(racerId, ControllerInput.Menu, ControllerListener.GAMEPAD_STATE.buttons(GLFW.GLFW_GAMEPAD_BUTTON_START)));
            }
        }
    }
    
}
