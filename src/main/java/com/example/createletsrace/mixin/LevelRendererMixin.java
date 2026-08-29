package com.example.createletsrace.mixin;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.chunk.SectionRenderDispatcher;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.core.SectionPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.example.createletsrace.CreateLetsRace;
import com.example.createletsrace.render.SplitScreenManager;

import dev.ryanhcode.sable.companion.SableCompanion;

import java.util.HashSet;
import java.util.Set;

@Mixin(LevelRenderer.class)
public class LevelRendererMixin {

    // Tracks chunk section positions that have already drawn their initial frame to prevent log spamming
    @Unique
    private final Set<SectionPos> trackedSections = new HashSet<>();

    @Inject(
        method = "renderSectionLayer", 
        at = @At("HEAD")
    )
    private void onInitialSectionDraw(RenderType renderType, double x, double y, double z, Matrix4f frustrumMatrix, Matrix4f projectionMatrix, CallbackInfo ci) {
            
        // Convert to a formal SectionPos to extract accurate Chunk and Section coordinates
        SectionPos sectionPos = SectionPos.of(SectionPos.blockToSectionCoord(x), SectionPos.blockToSectionCoord(y), SectionPos.blockToSectionCoord(z));
        
        // Check if this is the initial frame draw for this specific chunk section
        if (!trackedSections.contains(sectionPos)) {
            trackedSections.add(sectionPos);
            
            int chunkX = sectionPos.x();
            int chunkY = sectionPos.y(); // The 16-block vertical section height index
            int chunkZ = sectionPos.z();
            
            CreateLetsRace.LOGGER.info("New chunk section at: [Chunk X: {}, Chunk Y: {}, Chunk Z: {}]", 
                chunkX, chunkY, chunkZ);

            // 2. Initialize vanilla Frustum using the method parameters
            if(SplitScreenManager.getTrackedEntities().isEmpty())
            {
                return;
            }

            // Entity targtEntity = SplitScreenManager.getTrackedEntities().get(0);
            Frustum frustum = new Frustum(frustrumMatrix, projectionMatrix);
            
            // 3. Define the 16x16x16 Axis-Aligned Bounding Box (AABB) for this chunk section 
            // Note: Use block offsets directly to get accurate world position edges
            double minWorldX = chunkX * 16;
            double minWorldY = chunkY * 16;
            double minWorldZ = chunkZ * 16;
            AABB chunkBox = new AABB(minWorldX, minWorldY, minWorldZ, minWorldX + 16.0, minWorldY + 16.0, minWorldZ + 16.0);

            // 4. Test the AABB against the view matrix 
            boolean isVisible = frustum.isVisible(chunkBox);

            if (isVisible) {
                // If it is in the frustum, track it and log the initial draw frame
                trackedSections.add(sectionPos);
                CreateLetsRace.LOGGER.info("Initial frame draw for chunk section at: [Chunk X: {}, Chunk Y: {}, Chunk Z: {}]", 
                    sectionPos.x(), sectionPos.y(), sectionPos.z());
            } else {
                // If it is NOT in the frustum, add it to the tracked set to mark it as processed, bypassing log spam
                trackedSections.add(sectionPos);
                CreateLetsRace.LOGGER.info("Skipped (Celled Outside Frustum): [Chunk X: {}, Chunk Y: {}, Chunk Z: {}]", 
                    sectionPos.x(), sectionPos.y(), sectionPos.z());
            }
        }
    }

    @Unique
    private Frustum calculateEntityFrustum(Entity entity) {
        Minecraft mc = Minecraft.getInstance();
        float partialTick = mc.getTimer().getGameTimeDeltaPartialTick(true);

        var globalPose = SableCompanion.INSTANCE.getContaining(entity).logicalPose();

        // Get the absolute world position of the entity's eyes
        Vec3 eyePos = new Vec3(globalPose.position().x(), globalPose.position().y(), globalPose.position().z());

        
        float pitch = Mth.lerp(partialTick, entity.xRotO, (float)globalPose.orientation().x());
        float yaw = Mth.lerp(partialTick, entity.yRotO, (float)globalPose.orientation().y());

        // 1. Build the Custom ModelView Matrix
        Matrix4f customModelView = new Matrix4f();
        customModelView.identity();
        
        // Rotate to match the entity's head orientation
        customModelView.rotate((float) Math.toRadians(pitch), 1.0F, 0.0F, 0.0F);
        customModelView.rotate((float) Math.toRadians(yaw + 180.0F), 0.0F, 1.0F, 0.0F);
        
        // CRITICAL: Translate relative to the game's actual rendering camera origin
        Vec3 mainCameraPos = mc.gameRenderer.getMainCamera().getPosition();
        CreateLetsRace.LOGGER.info("Creating Frustrum of [{}] looking at [{}]. Main Camera Pos [{}]", mc.gameRenderer.getMainCamera().getEntity().toString(), eyePos.toString(), mainCameraPos);
        double offsetX = eyePos.x - mainCameraPos.x;
        double offsetY = eyePos.y - mainCameraPos.y;
        double offsetZ = eyePos.z - mainCameraPos.z;
        customModelView.translate((float) -offsetX, (float) -offsetY, (float) -offsetZ);

        // 2. Build the Custom Projection Matrix
        float fov = 70.0F; 
        float aspectRatio = (float) mc.getWindow().getWidth() / (float) mc.getWindow().getHeight();
        float nearClip = 0.05F;
        float farClip = (float) (mc.options.getBackgroundColor(1) * 16);

        Matrix4f customProjection = new Matrix4f();
        customProjection.identity();
        customProjection.perspective((float) Math.toRadians(fov), aspectRatio, nearClip, farClip);

        // 3. Combine matrices into the Frustum object
        Frustum customFrustum = new Frustum(customModelView, customProjection);
        
        // =========================================================================
        // FIX CODE: Align the testing planes with absolute world coordinates
        // =========================================================================
        customFrustum.prepare(eyePos.x, eyePos.y, eyePos.z);
        
        return customFrustum;
    }
}

