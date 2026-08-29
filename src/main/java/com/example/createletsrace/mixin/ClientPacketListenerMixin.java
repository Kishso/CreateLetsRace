package com.example.createletsrace.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.example.createletsrace.CreateLetsRace;
import com.example.createletsrace.render.SplitScreenManager;

import net.minecraft.client.multiplayer.ClientPacketListener;
import org.spongepowered.asm.mixin.injection.At;
import net.minecraft.network.protocol.game.ClientboundLevelChunkWithLightPacket;

@Mixin(ClientPacketListener.class)
public class ClientPacketListenerMixin {

    @Inject(method = "handleLevelChunkWithLight", at = @At("RETURN"))
    private void onHandleLevelChunkWithLight(ClientboundLevelChunkWithLightPacket packet, CallbackInfo ci) {
        int chunkX = packet.getX();
        int chunkZ = packet.getZ();

        if(SplitScreenManager.isActive())
        {
            // CreateLetsRace.LOGGER.info("Received chunk at: " + chunkX + ", " + chunkZ);
        }
        
        // Code executed when a chunk is received and loaded by the client
        // System.out.println();
    }
}
