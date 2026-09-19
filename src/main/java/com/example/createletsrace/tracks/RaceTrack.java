package com.example.createletsrace.tracks;

import java.util.Collection;
import java.util.LinkedHashSet;

public class RaceTrack {

    private String trackName;

    private LinkedHashSet<Checkpoint> checkpoints;

    boolean isOccupied;

    public RaceTrack(String name)
    {
        this.trackName = name;
        checkpoints = new LinkedHashSet<>();
        isOccupied = false;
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

    public Collection<Checkpoint> getCheckpoints()
    {
        return checkpoints;
    }

    public Checkpoint getFirstCheckpoint()
    {
        return checkpoints.getFirst();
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
