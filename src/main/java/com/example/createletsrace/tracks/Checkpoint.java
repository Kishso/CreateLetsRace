package com.example.createletsrace.tracks;

import org.joml.Vector3d;

import com.example.createletsrace.CreateLetsRace;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.AABB;

public class Checkpoint {

    private BlockPos centerPos;
    private float rotation;
    private int width;

    private Checkpoint nextCheckPoint;

    // Autocalculate common values used for calculations
    private BlockPos leftPos;
    private BlockPos rightPos;

    private BlockPos leftExtendedPos;
    private BlockPos rightExtendedPos;

    public Checkpoint(BlockPos center, float rotation, int width)
    {
        CreateLetsRace.LOGGER.info("Created Checkpoint at {} facing {} of width {}", center, rotation, width);
        this.centerPos = center;
        this.rotation = rotation;
        this.width = width;

        leftPos = centerPos.relative(Direction.fromYRot(this.rotation + 90), width / 2);
        rightPos = centerPos.relative(Direction.fromYRot(this.rotation - 90), width / 2);

        leftExtendedPos = leftPos.relative(Direction.fromYRot(this.rotation), width / 2);
        rightExtendedPos = rightPos.relative(Direction.fromYRot(this.rotation), width / 2);

        CreateLetsRace.LOGGER.info("Create Bounds at {} {} {} {}", leftPos, rightPos, rightExtendedPos, leftExtendedPos);
    }

    public BlockPos getCenter()
    {
        return centerPos;
    }

    public float getRotation()
    {
        return rotation;
    }

    public int getWidth()
    {
        return width;
    }

    public void setNextCheckpoint(Checkpoint checkpoint)
    {
        this.nextCheckPoint = checkpoint;
    }

    public Checkpoint getNextCheckpoint()
    {
        return this.nextCheckPoint;
    }

    public boolean isWithinBounds(Vector3d pos)
    {
        // Project everything to a 2D plane (X and Z coordinates in Minecraft)
        double px = pos.x();
        double pz = pos.z();

        // Vector AB
        double abx = rightPos.getX() - leftPos.getX();
        double abz = rightPos.getZ() - leftPos.getZ();

        // Vector AM (M is the target point)
        double amx = px - leftPos.getX();
        double amz = pz - leftPos.getZ();

        // Vector BC
        double bcx = rightExtendedPos.getX() - rightPos.getX();
        double bcz = rightExtendedPos.getZ() - rightPos.getZ();

        // Vector BM
        double bmx = px - rightPos.getX();
        double bmz = pz - rightPos.getZ();

        // Calculate dot products
        double dotAM_AB = amx * abx + amz * abz;
        double dotAB_AB = abx * abx + abz * abz;
        double dotBM_BC = bmx * bcx + bmz * bcz;
        double dotBC_BC = bcx * bcx + bcz * bcz;

        // Check if the projections fall within the side lengths
        return 0 <= dotAM_AB && dotAM_AB <= dotAB_AB &&
               0 <= dotBM_BC && dotBM_BC <= dotBC_BC;
    }

    public double shortestDistanceToLine(Vector3d pos)
    {
        double x0 = pos.x;
        double z0 = pos.z;

        double x1 = leftPos.getX();
        double z1 = leftPos.getZ();

        double x2 = rightPos.getX();
        double z2 = rightPos.getZ();

        double l2 = Math.pow(x2 - x1, 2) + Math.pow(z2 - z1, 2);
        
        // If the line segment is just a single point
        if (l2 == 0) {
            return Math.sqrt(Math.pow(x0 - x1, 2) + Math.pow(z0 - z1, 2));
        }

        // Projection factor t, clamped between 0 and 1
        double t = ((x0 - x1) * (x2 - x1) + (z0 - z1) * (z2 - z1)) / l2;
        t = Math.max(0, Math.min(1, t));

        // Find the closest point on the segment
        double projectionX = x1 + t * (x2 - x1);
        double projectionZ = z1 + t * (z2 - z1);

        // Return the distance from the point to the projection
        return Math.sqrt(Math.pow(x0 - projectionX, 2) + Math.pow(z0 - projectionZ, 2));
    }
}
