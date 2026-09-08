package com.example.createletsrace.mixin;

import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.ViewArea;
import net.minecraft.client.renderer.culling.Frustum;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(LevelRenderer.class)
public interface LevelRendererAccessor {
    
    // "viewArea" matches the Mojang mapping name for the private field
    @Accessor("viewArea")
    ViewArea getViewArea();

    @Accessor("cullingFrustum")
    Frustum getCullingFrustum();

    @Accessor("cullingFrustum")
    void setCullingFrustum(Frustum frustum);

}