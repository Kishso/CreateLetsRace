package com.example.createletsrace.tracks;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashSet;

public class RaceTrack {

    private String trackName;

    private ArrayList<Checkpoint> checkpoints;
    private int numLaps;

    boolean isOccupied;

    public RaceTrack(String name)
    {
        this.trackName = name;
        checkpoints = new ArrayList<>();
        isOccupied = false;

        numLaps = 3;
    }

    public String getTrackName()
    {
        return trackName;
    }

    public void addCheckPoint(Checkpoint checkpoint)
    {

        var lastCheckpoint  = checkpoints.isEmpty()? null : checkpoints.getLast();

        checkpoints.add(checkpoint);

        if(lastCheckpoint != null)
        {
            lastCheckpoint.setNextCheckpoint(checkpoint);
        }

        if(checkpoints.size() != 1)
        {
            checkpoint.setNextCheckpoint(checkpoints.getFirst());
        }

    }

    public int getCheckpointOrderIndex(Checkpoint checkpoint)
    {
        return checkpoints.indexOf(checkpoint);
    }

    public Collection<Checkpoint> getCheckpoints()
    {
        return checkpoints;
    }

    public Checkpoint getFirstCheckpoint()
    {
        return checkpoints.getFirst();
    }

    public int getNumLaps()
    {
        return numLaps;
    }

    public boolean isOccupied()
    {
        return isOccupied;
    }

    public void setOccupied(boolean occupied)
    {
        isOccupied = occupied;
    }
    
}
