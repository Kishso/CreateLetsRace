package com.example.createletsrace.render;

import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.neoforge.client.event.ViewportEvent;

import org.joml.Vector3d;
import org.joml.Vector3f;

import com.example.createletsrace.CreateLetsRace;

import dev.ryanhcode.sable.companion.SableCompanion;
import net.minecraft.client.Camera;

@EventBusSubscriber(modid = CreateLetsRace.MODID, value = Dist.CLIENT)
public class CameraModifier {

    @SubscribeEvent
    public static void onComputeCameraAngles(ViewportEvent.ComputeCameraAngles event) {
        Camera camera = event.getCamera();

        if(SplitScreenManager.isActive())
        {
            // Example: Shift camera 5 blocks backward, 2 blocks upward, 0 blocks left/right
            // This modifies the camera's position internal fields for the current frame
            var rider = event.getCamera().getEntity();

            var sublevel = SableCompanion.INSTANCE.getContaining(rider);

            if(sublevel != null)
            {
                event.setPitch(event.getPitch() + 20.0f);
                event.setYaw(event.getYaw());
                event.setRoll(event.getRoll());
            }
        }
    }
}

