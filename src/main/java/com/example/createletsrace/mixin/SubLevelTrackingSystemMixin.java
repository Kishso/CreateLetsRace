package com.example.createletsrace.mixin;

import com.example.createletsrace.CreateLetsRace;
import dev.ryanhcode.sable.sublevel.system.SubLevelTrackingSystem;
import net.minecraft.world.entity.player.Player;
import org.joml.Vector3dc;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(SubLevelTrackingSystem.class)
public class SubLevelTrackingSystemMixin {

    @Inject(method = "shouldLoad", at = @At("HEAD"), cancellable = true)
    private void keepRacePlayersTracking(Player player, Vector3dc subLevelPosition, CallbackInfoReturnable<Boolean> cir) {
        if (CreateLetsRace.isInvolvedRacePlayer(player)) {
            cir.setReturnValue(true);
        }
    }
}