package com.example.createletsrace.tracks;

import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec2;

public class Checkpoint {

    private BlockPos pointOne;
    private BlockPos pointTwo;

    private Checkpoint nextCheckPoint;

    public Checkpoint(BlockPos pointOne, BlockPos pointTwo)
    {
        this.pointOne = pointOne;
        this.pointTwo = pointTwo;
    }

    public BlockPos getPointOne()
    {
        return pointOne;
    }

    public BlockPos getPointTwo()
    {
        return pointTwo;
    }

    public void setNextCheckpoint(Checkpoint checkpoint)
    {
        this.nextCheckPoint = checkpoint;
    }
}
