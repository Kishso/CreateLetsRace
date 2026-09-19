package com.example.createletsrace.mixin;

import com.example.createletsrace.CreateLetsRace;
import com.example.createletsrace.render.SplitScreenManager;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientLevel.class)
public class ClientLevelMixin {

    @Inject(method = "removeEntity", at = @At("HEAD"), cancellable = true)
    private void protectSplitScreenEntity(int entityId, Entity.RemovalReason reason, CallbackInfo ci) {
        if (!SplitScreenManager.isActive()) {
            return;
        }

        for (Entity trackedEntity : SplitScreenManager.getTrackedEntities()) {
            if (trackedEntity.getId() == entityId) {
                // CreateLetsRace.LOGGER.info("Protecting entity: {}", trackedEntity);
                ci.cancel();
                return;
            }

            Entity target = ((ClientLevel) (Object) this).getEntity(entityId);
            if(target != null && target.distanceToSqr(trackedEntity) < 64 * 64) {
                // CreateLetsRace.LOGGER.info("Protecting nearby entity: {} (distance: {})", target, target.distanceToSqr(trackedEntity));
                ci.cancel();
                return;
            }
        }
    }
}