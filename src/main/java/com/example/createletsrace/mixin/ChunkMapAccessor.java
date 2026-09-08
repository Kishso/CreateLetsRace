package com.example.createletsrace.mixin;

import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
import net.minecraft.server.level.ChunkMap;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(ChunkMap.class)
public interface ChunkMapAccessor {
    
    // In Mojmap, the map field is named "entityMap"
    @Accessor("entityMap")
    Int2ObjectMap<Object> getEntityMap();
}
