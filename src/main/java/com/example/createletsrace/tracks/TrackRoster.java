package com.example.createletsrace.tracks;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.core.HolderLookup;
import net.minecraft.core.HolderLookup.Provider;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

public class TrackRoster extends SavedData{

    private List<RaceTrack> tracks;

    public static TrackRoster create()
    {
        return new TrackRoster();
    }

    public TrackRoster()
    {
        this.tracks = new ArrayList<>();
    }

    public void addTrack(RaceTrack track)
    {
        tracks.add(track);
        this.setDirty();
    }

    public void markDirty()
    {
        this.setDirty();
    }

    public int getTrackCount()
    {
        return tracks.size();
    }

    public RaceTrack getRaceTrack(int idx)
    {
        return tracks.get(idx);
    }

    public RaceTrack getRaceTrack(String trackName)
    {
        for(var track : tracks)
        {
            if(track.getTrackName().equals(trackName))
            {
                return track;
            }
        }
        return null;
    }

    @Override
    public CompoundTag save(CompoundTag tag, Provider provider) {
        
        ListTag trackList = new ListTag();
        for(RaceTrack track : tracks)
        {
            var trackTag = new CompoundTag();
            trackTag.putString("track_name", track.getTrackName());
            trackTag.putString("track_music", track.getTrackMusic().getRegisteredName());

            ListTag checkpointList = new ListTag();
            for(var checkpoint : track.getCheckpoints())
            {
                var checkpointTag = new CompoundTag();

                checkpointTag.put("center_pos", NbtUtils.writeBlockPos(checkpoint.getCenter()));
                checkpointTag.putFloat("facing_rotation", checkpoint.getRotation());
                checkpointTag.putInt("width", checkpoint.getWidth());

                checkpointList.add(checkpointTag);
            }

            trackTag.put("checkpoints", checkpointList);

            trackList.add(trackTag);
        }
        
        tag.put("track_roster", trackList);

        return tag;
    }

    // Load existing instance of saved data
    public static TrackRoster load(CompoundTag tag, HolderLookup.Provider lookupProvider, ServerLevel level) {
        
        TrackRoster data = new TrackRoster();

        var trackListTag = tag.getList("track_roster", Tag.TAG_COMPOUND);
        
        for(int idx = 0; idx < trackListTag.size(); idx++)
        {
            CompoundTag trackTag = trackListTag.getCompound(idx);
            var newTrack = new RaceTrack(trackTag.getString("track_name"));

            var soundLocation = trackTag.getString("track_music");
            var soundHolder = BuiltInRegistries.SOUND_EVENT.getHolder(ResourceLocation.parse(soundLocation)).orElse(null);
            if(soundHolder != null)
            {
                newTrack.setTrackMusic(soundHolder);
            }

            ListTag checkpointsListTag = trackTag.getList("checkpoints", Tag.TAG_COMPOUND);
            for(int checkpointIdx = 0; checkpointIdx < checkpointsListTag.size(); checkpointIdx++)
            {
                CompoundTag checkpointTag = checkpointsListTag.getCompound(checkpointIdx);
                var centerPos = NbtUtils.readBlockPos(checkpointTag, "center_pos");
                var rotation = checkpointTag.getFloat( "facing_rotation");
                var width = checkpointTag.getInt("width");

                if(centerPos.isPresent())
                {
                    newTrack.addCheckPoint(new Checkpoint(centerPos.get(), rotation, width));
                }
            }
            data.addTrack(newTrack);
        }
        // Load saved data
        return data;
    }
    
}
