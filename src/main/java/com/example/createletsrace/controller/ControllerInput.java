package com.example.createletsrace.controller;

import com.example.createletsrace.racing.RaceCartInputs;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

public enum ControllerInput {

    Select(0),
    Back(1),
    Use(2),
    Respawn(3),

    LeftJoystickX(4),
    LeftJoystickY(5),
    LeftJoystickPress(6),

    DpadUp(7),
    DpadDown(8),
    DpadLeft(9),
    DpadRight(10),

    RightJoystickX(11),
    RightJoystickY(12),
    RightJoystickPress(13),

    Menu(14);

    private final int value;
    
    ControllerInput(int value) {
        this.value = value;
    }

    public int getValue() {
        return value;
    }

    public static final StreamCodec<ByteBuf, ControllerInput> STREAM_CODEC = StreamCodec.composite(
        ByteBufCodecs.INT, ControllerInput::getValue,
        ControllerInput::fromValue
    );

    private static ControllerInput fromValue(int value) {
        for (ControllerInput input : values()) {
            if (input.getValue() == value) {
                return input;
            }
        }
        throw new IllegalArgumentException("Invalid value for ControllerInputs: " + value);
    }
    
}
