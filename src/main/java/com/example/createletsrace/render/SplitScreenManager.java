package com.example.createletsrace.render;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat.Mode;

import dev.ryanhcode.sable.companion.SableCompanion;
import dev.ryanhcode.sable.mixinhelpers.camera.new_camera_types.SableCameraTypes;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.client.DeltaTracker;
import net.minecraft.world.entity.Entity;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import com.example.createletsrace.CreateLetsRaceClient;
import com.example.createletsrace.mixin.*;

public class SplitScreenManager {
    private static boolean active = false;
    private static final List<Entity> trackedEntities = new ArrayList<>();
    private static final List<RenderTarget> viewports = new ArrayList<>();

    private static Entity originalEntity = null;
    private static int originalWidth = 0;
    private static int originalHeight = 0;

    public static boolean isActive() {
        return active;
    }

    public static void start()
    {
        active = true;

        Minecraft mc = Minecraft.getInstance();
        originalEntity = mc.cameraEntity;

        originalWidth = mc.getWindow().getWidth();
        originalHeight = mc.getWindow().getHeight();

        setupFramebuffers();
    }

    public static void stop()
    {
        active = false;
        trackedEntities.clear();
        viewports.clear();

        Minecraft mc = Minecraft.getInstance();

        RenderSystem.viewport(0, 0, originalWidth, originalHeight);
        mc.getMainRenderTarget().bindWrite(true);
        mc.cameraEntity = originalEntity;

        originalEntity = null;
        originalWidth = 0;
        originalHeight = 0;

    }

    public static void setTrackedEntities(List<Entity> entities) {
        trackedEntities.clear();
        trackedEntities.addAll(entities);
        
    }

    public static List<Entity> getTrackedEntities()
    {
        return trackedEntities;
    }

    private static void setupFramebuffers() {
        Minecraft mc = Minecraft.getInstance();
        int width = mc.getWindow().getWidth();
        int height = mc.getWindow().getHeight();

        for (RenderTarget rt : viewports) {
            rt.destroyBuffers();
        }
        viewports.clear();

        // Create framebuffers at full resolution
        for (int i = 0; i < trackedEntities.size(); i++) {
            RenderTarget rt = new RenderTarget(true) {};
            rt.resize(width, height, Minecraft.ON_OSX);
            viewports.add(rt);
        }
    }

    public static void renderSplitScreen(GameRenderer renderer, DeltaTracker deltaTracker, boolean renderLevel) {
        Minecraft mc = Minecraft.getInstance();
        RenderTarget mainBuffer = mc.getMainRenderTarget();

        mc.options.setCameraType(SableCameraTypes.SUB_LEVEL_VIEW);

        // Calculate segment dimensions for display
        int segmentWidth = (trackedEntities.size() == 2) ? originalWidth / 2 : originalWidth;
        int segmentHeight = (trackedEntities.size() == 2) ? originalHeight : originalHeight / trackedEntities.size();

        // Step 1: Render each entity to full-resolution framebuffer
        for (int i = 0; i < trackedEntities.size(); i++) {
            Entity target = trackedEntities.get(i);
            RenderTarget rt = viewports.get(i);

            rt.bindWrite(true);
            mc.cameraEntity = target;

            // Access your ViewArea chunk collection array
            com.example.createletsrace.mixin.LevelRendererAccessor accessor = 
                (com.example.createletsrace.mixin.LevelRendererAccessor) mc.levelRenderer;
                
            net.minecraft.client.renderer.ViewArea viewAreaInstance = accessor.getViewArea();
            if(viewAreaInstance != null &&  SableCompanion.INSTANCE.getContaining(target) != null)
            {
                var cartPosition = SableCompanion.INSTANCE.getContaining(target).logicalPose();
                viewAreaInstance.repositionCamera(cartPosition.position().x(), cartPosition.position().z());
            }

            renderer.renderLevel(deltaTracker);
        }

        // Step 2: Composite scaled framebuffers side-by-side to main screen
        mainBuffer.bindWrite(true);
        RenderSystem.clear(256, Minecraft.ON_OSX);
        
        for (int i = 0; i < viewports.size(); i++) {
            RenderTarget rt = viewports.get(i);
            
            // Calculate screen position for this view
            int screenX, screenY;
            if (trackedEntities.size() == 2) {
                // Vertical split
                screenX = i * segmentWidth;
                screenY = 0;
            } else {
                // Horizontal split
                screenX = 0;
                screenY = i * segmentHeight;
            }
            
            // Bind the framebuffer to read from
            rt.bindRead();
            
            // Set viewport to the target region (scaled down)w
            RenderSystem.viewport(screenX, originalHeight - screenY - segmentHeight, segmentWidth, segmentHeight);
            
            // Blit the full-resolution framebuffer scaled to the viewport
            // Copied from blitToScreen but with slight modifications to not alter viewport
            RenderSystem.assertOnRenderThread();
            GlStateManager._colorMask(true, true, true, false);
            GlStateManager._disableDepthTest();
            GlStateManager._depthMask(false);
            GlStateManager._viewport(screenX, originalHeight - screenY - segmentHeight, segmentWidth, segmentHeight);

            Minecraft minecraft = Minecraft.getInstance();
            ShaderInstance shaderinstance = (ShaderInstance)Objects.requireNonNull(minecraft.gameRenderer.blitShader, "Blit shader not loaded");
            shaderinstance.setSampler("DiffuseSampler", rt.getColorTextureId());
            shaderinstance.apply();
            BufferBuilder bufferbuilder = RenderSystem.renderThreadTesselator().begin(Mode.QUADS, DefaultVertexFormat.BLIT_SCREEN);
            bufferbuilder.addVertex(0.0F, 0.0F, 0.0F);
            bufferbuilder.addVertex(1.0F, 0.0F, 0.0F);
            bufferbuilder.addVertex(1.0F, 1.0F, 0.0F);
            bufferbuilder.addVertex(0.0F, 1.0F, 0.0F);
            BufferUploader.draw(bufferbuilder.buildOrThrow());
            shaderinstance.clear();
            GlStateManager._depthMask(true);
            GlStateManager._colorMask(true, true, true, true);
        }

    }
}