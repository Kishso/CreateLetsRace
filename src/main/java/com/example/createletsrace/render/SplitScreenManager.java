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
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.SectionOcclusionGraph;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.client.renderer.ViewArea;
import net.minecraft.client.renderer.chunk.SectionRenderDispatcher;
import net.minecraft.core.SectionPos;
import net.minecraft.client.DeltaTracker;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ChunkPos;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import it.unimi.dsi.fastutil.objects.ObjectArrayList;

import com.example.createletsrace.CreateLetsRace;


public class SplitScreenManager {
    private static boolean active = false;
    private static final List<Entity> trackedEntities = new ArrayList<>();
    private static final List<RenderTarget> viewports = new ArrayList<>();

    public static boolean isCurrentlyRenderingViewport = false;
    public static Entity activeEntityContext = null;
    
    // Maintain an independent chunk rendering section grid per player
    public static final Map<Entity, ViewArea> isolatedViewAreas = new HashMap<>();
    private static final Map<ViewArea, SectionOcclusionGraph> isolatedOcclusionGraphs = new HashMap<>();
    private static final Map<ViewArea, ObjectArrayList<SectionRenderDispatcher.RenderSection>> isolatedVisibleSections = new HashMap<>();

    // Render Cleanup
    private static Map<Entity, VanillaRacerView> racerViews = new HashMap<>();

    // Call this inside your stop() method to avoid leaks
    public static void clearIsolatedViewAreas() {
        isolatedViewAreas.clear();
        isolatedOcclusionGraphs.clear();
        isolatedVisibleSections.clear();
    }

    private static Entity originalEntity = null;
    private static int originalWidth = 0;
    private static int originalHeight = 0;

    public static boolean isActive() {
        return active;
    }

    public static boolean isCurrentlyRenderingViewport()
    {
        return isCurrentlyRenderingViewport;
    }

    public static void start()
    {
        active = true;

        Minecraft mc = Minecraft.getInstance();
        originalEntity = mc.cameraEntity;

        if (mc.level != null) {
            int cacheRadius = getRequiredClientCacheRadius();
            ((com.example.createletsrace.mixin.ClientChunkCacheInvoker) mc.level.getChunkSource())
                .invokeUpdateViewRadius(cacheRadius);
        }

        setupFramebuffers();
    }

    public static void stop()
    {
        active = false;
        trackedEntities.clear();
        for (RenderTarget viewport : viewports) {
            viewport.destroyBuffers();
        }
        viewports.clear();
        clearIsolatedViewAreas();
    }

    public static void setTrackedEntities(List<Entity> entities) {
        
        racerViews.clear();

        Minecraft mc = Minecraft.getInstance();
        originalWidth = mc.getWindow().getWidth();
        originalHeight = mc.getWindow().getHeight();

        int racerCount = entities.size();
        int viewWidth = racerCount >= 2
            ? originalWidth / 2
            : originalWidth;
        int viewHeight = racerCount >= 3
            ? originalHeight / 2
            : originalHeight;

        for(var entity : entities)
        {
            racerViews.put(entity, new VanillaRacerView(entity, viewWidth, viewHeight));
        }

        trackedEntities.clear();
        trackedEntities.addAll(entities);
        
    }

    public static Collection<VanillaRacerView> getRacerViews()
    {
        return racerViews.values();
    }

    public static List<Entity> getTrackedEntities()
    {
        return trackedEntities;
    }

    public static ChunkPos getMultiViewChunkCenter() {
        if (trackedEntities.isEmpty()) {
            return null;
        }

        int minX = Integer.MAX_VALUE;
        int maxX = Integer.MIN_VALUE;
        int minZ = Integer.MAX_VALUE;
        int maxZ = Integer.MIN_VALUE;

        for (Entity entity : trackedEntities) {
            var containing = SableCompanion.INSTANCE.getContaining(entity);
            if (containing == null) {
                continue;
            }

            var position = containing.logicalPose().position();
            int chunkX = SectionPos.blockToSectionCoord(position.x());
            int chunkZ = SectionPos.blockToSectionCoord(position.z());
            minX = Math.min(minX, chunkX);
            maxX = Math.max(maxX, chunkX);
            minZ = Math.min(minZ, chunkZ);
            maxZ = Math.max(maxZ, chunkZ);
        }

        if (minX == Integer.MAX_VALUE) {
            return null;
        }

        return new ChunkPos((minX + maxX) / 2, (minZ + maxZ) / 2);
    }

    public static int getRequiredClientCacheRadius() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) {
            return 32;
        }

        ChunkPos playerChunk = mc.player.chunkPosition();
        int requiredRadius = Math.max(2, mc.options.getEffectiveRenderDistance()) + 3;
        for (Entity entity : trackedEntities) {
            var containing = SableCompanion.INSTANCE.getContaining(entity);
            ChunkPos entityChunk;
            if (containing != null) {
                var position = containing.logicalPose().position();
                entityChunk = new ChunkPos(
                    SectionPos.blockToSectionCoord(position.x()),
                    SectionPos.blockToSectionCoord(position.z())
                );
            } else {
                entityChunk = entity.chunkPosition();
            }

            requiredRadius = Math.max(
                requiredRadius,
                Math.max(
                    Math.abs(playerChunk.x - entityChunk.x),
                    Math.abs(playerChunk.z - entityChunk.z)
                ) + 16
            );
        }
        return requiredRadius;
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

        if(trackedEntities.size() == 0)
        {
            return;
        }

        if(mc.gameMode == null)
        {
            CreateLetsRace.LOGGER.warn("GameMode is null, skipping split-screen rendering.");
            return;
        }

        mc.options.setCameraType(SableCameraTypes.SUB_LEVEL_VIEW);

        // Calculate segment dimensions for display
        int segmentWidth = (trackedEntities.size() == 2) ? originalWidth / 2 : originalWidth;
        int segmentHeight = (trackedEntities.size() == 2) ? originalHeight : originalHeight / trackedEntities.size();

        com.example.createletsrace.mixin.LevelRendererAccessor levelRendererAccessor =
            (com.example.createletsrace.mixin.LevelRendererAccessor) mc.levelRenderer;
        ViewArea vanillaViewArea = levelRendererAccessor.getViewArea();

        for(var view : racerViews.values())
        {
            view.render(renderer, deltaTracker);
        }

        levelRendererAccessor.setViewArea(vanillaViewArea);

        // Step 2: Composite scaled framebuffers side-by-side to main screen
        mainBuffer.bindWrite(true);
        RenderSystem.clear(256, Minecraft.ON_OSX);

        var i = -1;
        for(var racerView : racerViews.values())
        {
            i++;
            RenderTarget rt = racerView.getViewPort();
            
            // Calculate screen position for this view
            int screenX, screenY;
            if (trackedEntities.size() == 2) {
                // Vertical split
                screenX = i * rt.width;
                screenY = 0;
            } else {
                // Horizontal split
                screenX = 0;
                screenY = i * rt.height;
            }
            
            // Bind the framebuffer to read from
            rt.bindRead();
            
            // Set viewport to the target region (scaled down)w
            RenderSystem.viewport(
                screenX,
                originalHeight - screenY - segmentHeight,
                segmentWidth,
                segmentHeight
            );
                        
            // Blit the full-resolution framebuffer scaled to the viewport
            // Copied from blitToScreen but with slight modifications to not alter viewport
            RenderSystem.assertOnRenderThread();
            GlStateManager._colorMask(true, true, true, false);
            GlStateManager._disableDepthTest();
            GlStateManager._depthMask(false);
            GlStateManager._viewport(screenX, originalHeight - screenY - segmentHeight, rt.width, rt.height);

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
        
        RenderSystem.viewport(0, 0, originalWidth, originalHeight);
        mc.getMainRenderTarget().bindWrite(true);

        RenderSystem.disableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);

        mc.cameraEntity = originalEntity;
        
    }

    public static org.joml.Matrix4f getViewportProjection(GameRenderer renderer, float fov) 
    {
        if (!isCurrentlyRenderingViewport || activeEntityContext == null) {
            return renderer.getProjectionMatrix(fov);
        }

        VanillaRacerView view = racerViews.get(activeEntityContext);
        if (view == null) {
            return renderer.getProjectionMatrix(fov);
        }

        return view.getViewportProjection(renderer, fov);
    }

    public static void repositionViewArea(ViewArea viewArea, double playerX, double playerZ) {
        if (isCurrentlyRenderingViewport && activeEntityContext != null) {
            var containing = SableCompanion.INSTANCE.getContaining(activeEntityContext);
            if (containing != null) {
                var position = containing.logicalPose().position();
                viewArea.repositionCamera(position.x(), position.z());
                // resetIsolatedRenderState(viewArea);
                return;
            }
        }
        viewArea.repositionCamera(playerX, playerZ);
    }

    private static void resetIsolatedRenderState(ViewArea viewArea) {
        if (!isolatedViewAreas.containsValue(viewArea)) {
            return;
        }

        SectionOcclusionGraph graph = isolatedOcclusionGraphs.computeIfAbsent(
            viewArea,
            area -> new SectionOcclusionGraph()
        );

        graph.waitAndReset(viewArea);
        isolatedVisibleSections.computeIfAbsent(
            viewArea,
            area -> new ObjectArrayList<>()
        ).clear();
    }

    public static SectionOcclusionGraph getOcclusionGraph(Entity trackedEntity, SectionOcclusionGraph vanillaGraph) 
    {
        if (trackedEntity == null || !racerViews.containsKey(trackedEntity)) {
            CreateLetsRace.LOGGER.info("Returning Vanilla Graph for entity [{}]", trackedEntity.toString());
            return vanillaGraph;
        }
        return racerViews.get(trackedEntity).getOcculsionGraph();
    }

    public static ObjectArrayList<SectionRenderDispatcher.RenderSection> getVisibleSections(Entity trackedEntity, ObjectArrayList<SectionRenderDispatcher.RenderSection> vanillaSections) 
    {
        if (trackedEntity == null || !racerViews.containsKey(trackedEntity)) {
            CreateLetsRace.LOGGER.info("Returning Vanilla Visible Sections for entity [{}]", trackedEntity.toString());
            return vanillaSections;
        }

        return racerViews.get(trackedEntity).getVisibleSections();
    }
}