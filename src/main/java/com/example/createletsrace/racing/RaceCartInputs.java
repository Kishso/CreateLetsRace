package com.example.createletsrace.racing;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

public enum RaceCartInputs {
    Accelerate(0),
    Brake(1),
    TurnLeft(2),
    TurnRight(3),
    RespawnCart(4),
    StopRace(5);

    private final int value;
    
    RaceCartInputs(int value) {
        this.value = value;
    }

    public int getValue() {
        return value;
    }

    public static final StreamCodec<ByteBuf, RaceCartInputs> STREAM_CODEC = StreamCodec.composite(
        ByteBufCodecs.INT, RaceCartInputs::getValue,
        RaceCartInputs::fromValue
    );

    private static RaceCartInputs fromValue(int value) {
        for (RaceCartInputs input : values()) {
            if (input.getValue() == value) {
                return input;
            }
        }
        throw new IllegalArgumentException("Invalid value for RaceCartInputs: " + value);
    }
}
