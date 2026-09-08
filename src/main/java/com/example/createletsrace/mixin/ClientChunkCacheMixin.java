package com.example.createletsrace.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.example.createletsrace.CreateLetsRaceClient;
import com.example.createletsrace.racing.GameInstance;


@Mixin(targets = "net.minecraft.client.multiplayer.ClientChunkCache$Storage")
public class ClientChunkCacheMixin {

    @Inject(method = "inRange", at = @At("HEAD"), cancellable = true)
    private void isRangeOverride(int x, int z, CallbackInfoReturnable<Boolean> cir)
    {
        // if(CreateLetsRaceClient.CurrentClientGameInstance != null &&
        //     CreateLetsRaceClient.CurrentClientGameInstance.getCurrentState() == GameInstance.State.RACING
        // )
        // {
        //     cir.setReturnValue(true);
        // }
    }
    
}
