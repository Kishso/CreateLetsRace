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

    JoystickX(4),
    JoystickY(5),

    DpadUp(6),
    DpadDown(7),
    DpadLeft(8),
    DpadRight(9),

    Menu(10);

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
