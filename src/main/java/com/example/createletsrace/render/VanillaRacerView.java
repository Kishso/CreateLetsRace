package com.example.createletsrace.render;

import java.util.HashMap;

import com.mojang.blaze3d.pipeline.RenderTarget;

import dev.ryanhcode.sable.companion.SableCompanion;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.SectionOcclusionGraph;
import net.minecraft.client.renderer.ViewArea;
import net.minecraft.client.renderer.chunk.SectionRenderDispatcher;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ChunkPos;

public class VanillaRacerView {

    private Entity cameraEntity;

    private RenderTarget viewPort;

    private ViewArea isolatedViewArea = null;
    private SectionOcclusionGraph isolatedOcclusionGraph = null;
    private ObjectArrayList<SectionRenderDispatcher.RenderSection> isolatedVisibleSections = new ObjectArrayList<>();

    public VanillaRacerView(Entity cameraEntity, int width, int height)
    {
        this.cameraEntity = cameraEntity;
        isolatedViewArea = null;
        isolatedOcclusionGraph = null;

        isolatedVisibleSections = new ObjectArrayList<>();

        viewPort = new RenderTarget(true) {};
        viewPort.resize(width, height, Minecraft.ON_OSX);
    }


    public RenderTarget getViewPort()
    {
        return viewPort;
    } 

    public SectionOcclusionGraph getOcculsionGraph()
    {
        if(isolatedOcclusionGraph == null)
        {
            isolatedOcclusionGraph = new SectionOcclusionGraph();
        }
        return isolatedOcclusionGraph;
    }

    public ObjectArrayList<SectionRenderDispatcher.RenderSection> getVisibleSections()
    {
        if(isolatedVisibleSections == null)
        {
            isolatedVisibleSections = new ObjectArrayList<>();
        }
        return isolatedVisibleSections;
    }

    public void render(GameRenderer renderer, DeltaTracker deltaTracker)
    {
        Minecraft mc = Minecraft.getInstance();
        
        com.example.createletsrace.mixin.LevelRendererAccessor levelRendererAccessor =
            (com.example.createletsrace.mixin.LevelRendererAccessor) mc.levelRenderer;
        ViewArea vanillaViewArea = levelRendererAccessor.getViewArea();

        viewPort.bindWrite(true);
        mc.cameraEntity = this.cameraEntity;

        com.example.createletsrace.mixin.LevelRendererAccessor accessor = levelRendererAccessor;
        if (SableCompanion.INSTANCE.getContaining(this.cameraEntity) != null)
        {
            SectionRenderDispatcher activeDispatcher = accessor.getSectionRenderDispatcher();
            boolean newViewArea = (isolatedViewArea == null);
            if(newViewArea)
            {
                isolatedViewArea = new ViewArea(activeDispatcher, mc.level, mc.options.getEffectiveRenderDistance(), mc.levelRenderer);
            }

            var cartPosition = SableCompanion.INSTANCE.getContaining(cameraEntity).logicalPose();
            isolatedViewArea.repositionCamera(cartPosition.position().x(), cartPosition.position().z());

            if (newViewArea) {
                resetIsolatedRenderState();
            }

            accessor.setViewArea(isolatedViewArea);
            SplitScreenManager.isCurrentlyRenderingViewport = true;
            SplitScreenManager.activeEntityContext = this.cameraEntity;
        } else {
            accessor.setViewArea(vanillaViewArea);
            SplitScreenManager.isCurrentlyRenderingViewport = false;
            SplitScreenManager.activeEntityContext = null;
        }

        // --- FIX FOR REMOTE ENTITIES AND FRUSTUM DISAPPEARING ---
        // Cast to your GameRenderer Accessor
        com.example.createletsrace.mixin.GameRendererAccessor gameRendererAccessor = 
            (com.example.createletsrace.mixin.GameRendererAccessor) renderer;

        net.minecraft.client.Camera customCamera = renderer.getMainCamera();
        float partialTick = deltaTracker.getGameTimeDeltaPartialTick(true);

        // Explicitly setup camera position tracking for the target entity
        customCamera.setup(mc.level, this.cameraEntity, !mc.options.getCameraType().isFirstPerson(), false, partialTick);

        // Safely invoke private methods via your accessor
        double fov = gameRendererAccessor.invokeGetFov(customCamera, partialTick, true);

        // Build view matrix using look and up vectors
        org.joml.Matrix4f modelViewMatrix = new org.joml.Matrix4f().lookAt(
            new org.joml.Vector3f(), 
            customCamera.getLookVector(), 
            customCamera.getUpVector()
        );

        // Instantiate and bind the custom culling frustum
        net.minecraft.client.renderer.culling.Frustum targetFrustum = new net.minecraft.client.renderer.culling.Frustum(modelViewMatrix, getViewportProjection(renderer, fov));
        targetFrustum.prepare(customCamera.getPosition().x, customCamera.getPosition().y, customCamera.getPosition().z);

        levelRendererAccessor.setCullingFrustum(targetFrustum);
        // --------------------------------------------------------

        renderer.renderLevel(deltaTracker);
        // renderer.render(deltaTracker, false, customCamera, renderer, renderer.lightTexture(), targetFrustum, getViewportProjection(renderer, fov), false);
    }

    public org.joml.Matrix4f getViewportProjection(GameRenderer renderer, double fov)
    {
        if (viewPort == null) {
            return renderer.getProjectionMatrix(fov);
        }

        float aspectRatio = (float) viewPort.viewWidth / (float) viewPort.viewHeight;

        return new org.joml.Matrix4f().perspective(
            (float) Math.toRadians(fov),
            aspectRatio,
            0.05F,
            renderer.getRenderDistance() * 16.0F
        );
    }

    private void resetIsolatedRenderState() {
        isolatedOcclusionGraph = new SectionOcclusionGraph();

        isolatedOcclusionGraph.waitAndReset(isolatedViewArea);
        isolatedVisibleSections = new ObjectArrayList<>();
    }

        public void onChunkLoaded(ChunkPos chunkPos) {
        if(isolatedOcclusionGraph != null)
        {
            isolatedOcclusionGraph.onChunkLoaded(chunkPos);
        }
    }

    public void onSectionCompiled(SectionRenderDispatcher.RenderSection section) {
        if(isolatedOcclusionGraph != null)
        {
            isolatedOcclusionGraph.onSectionCompiled(section);
        }
    }


    
}
