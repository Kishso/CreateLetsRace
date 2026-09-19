package com.example.createletsrace.mixin;

import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.SectionOcclusionGraph;
import net.minecraft.client.renderer.ViewArea;
import net.minecraft.client.renderer.chunk.SectionRenderDispatcher;
import net.minecraft.client.renderer.culling.Frustum;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(LevelRenderer.class)
public interface LevelRendererAccessor {
    
    // "viewArea" matches the Mojang mapping name for the private field
    @Accessor("viewArea")
    ViewArea getViewArea();

    @Accessor("viewArea")
    void setViewArea(ViewArea viewArea);

    @Accessor("cullingFrustum")
    Frustum getCullingFrustum();

    @Accessor("cullingFrustum")
    void setCullingFrustum(Frustum frustum);

    @Accessor("sectionRenderDispatcher")
    SectionRenderDispatcher getSectionRenderDispatcher();

    @Accessor("sectionOcclusionGraph")
    SectionOcclusionGraph getSectionOcclusionGraph();

}