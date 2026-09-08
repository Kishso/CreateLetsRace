package com.example.createletsrace.mixin;

import net.minecraft.server.level.ServerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

// Target the compiled inner class name explicitly using string targets
@Mixin(targets = "net.minecraft.server.level.ChunkMap$TrackedEntity")
public interface TrackedEntityAccessor {
    @Accessor("serverEntity")
    ServerEntity getServerEntity();
    
    @Accessor("seenBy")
    java.util.Set<net.minecraft.server.network.ServerPlayerConnection> getSeenBy();
}
