package com.example.createletsrace.tracks;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashSet;

import net.minecraft.core.Holder;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;

public class RaceTrack {

    private String trackName;

    private ArrayList<Checkpoint> checkpoints;
    private int numLaps;

    boolean isOccupied;

    Holder.Reference<SoundEvent> trackMusic;

    public RaceTrack(String name)
    {
        this.trackName = name;
        checkpoints = new ArrayList<>();
        isOccupied = false;

        trackMusic = SoundEvents.MUSIC_DISC_CAT;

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

    public Holder.Reference<SoundEvent> getTrackMusic()
    {
        return trackMusic;
    }

    public void setTrackMusic(Holder.Reference<SoundEvent> sound)
    {
        trackMusic = sound;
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
