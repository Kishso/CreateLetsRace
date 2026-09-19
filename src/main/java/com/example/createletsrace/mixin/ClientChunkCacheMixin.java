package com.example.createletsrace.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.Redirect;

import com.example.createletsrace.render.SplitScreenManager;
import net.minecraft.world.level.ChunkPos;

@Mixin(targets = "net.minecraft.client.multiplayer.ClientChunkCache")
public class ClientChunkCacheMixin {
    @Redirect(
        method = {"<init>", "updateViewRadius"},
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/client/multiplayer/ClientChunkCache;calculateStorageRange(I)I"
        )
    )
    private static int enlargeMultiViewStorage(int viewDistance) {
        int radius = Math.max(2, viewDistance) + 3;
        if(SplitScreenManager.isActive())
        {
            return Math.max(radius, SplitScreenManager.getRequiredClientCacheRadius());
        }
        return radius;
    }

    @ModifyVariable(method = "updateViewCenter", at = @At("HEAD"), argsOnly = true, ordinal = 0)
    private int useMultiViewCenterX(int value) {
        ChunkPos center = SplitScreenManager.getMultiViewChunkCenter();
        return SplitScreenManager.isActive() && center != null ? center.x : value;
    }

    @ModifyVariable(method = "updateViewCenter", at = @At("HEAD"), argsOnly = true, ordinal = 1)
    private int useMultiViewCenterZ(int value) {
        ChunkPos center = SplitScreenManager.getMultiViewChunkCenter();
        return SplitScreenManager.isActive() && center != null ? center.z : value;
    }
    
}
