package com.example.createletsrace.mixin;

import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.SectionOcclusionGraph;
import net.minecraft.client.renderer.ViewArea;
import net.minecraft.client.renderer.chunk.SectionRenderDispatcher;
import net.minecraft.client.Camera;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.world.level.ChunkPos;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import com.example.createletsrace.render.SplitScreenManager;

@Mixin(LevelRenderer.class)
public class LevelRendererMixin {
    @Shadow @Final @Mutable
    private SectionOcclusionGraph sectionOcclusionGraph;

    @Shadow @Final @Mutable
    private ObjectArrayList<SectionRenderDispatcher.RenderSection> visibleSections;

    @Inject(method = "setupRender", at = @At("HEAD"))
    private void selectViewAreaOcclusionGraph(
        Camera camera, Frustum frustum, boolean hasCapturedFrustum, boolean isSpectator, CallbackInfo ci
    ) {
        if(SplitScreenManager.isActive())
        {
            this.sectionOcclusionGraph = SplitScreenManager.getOcclusionGraph(camera.getEntity(), this.sectionOcclusionGraph);
            this.visibleSections = SplitScreenManager.getVisibleSections(camera.getEntity(), this.visibleSections);
        }
    }

    @Inject(method = "onChunkLoaded", at = @At("TAIL"))
    private void notifyIsolatedGraphs(ChunkPos chunkPos, CallbackInfo ci) {
        if(SplitScreenManager.isActive())
        {
            for(var racerView : SplitScreenManager.getRacerViews())
            {
                racerView.onChunkLoaded(chunkPos);
            }
        }
    }

    @Inject(method = "addRecentlyCompiledSection", at = @At("TAIL"))
    private void notifyIsolatedGraphs(SectionRenderDispatcher.RenderSection section, CallbackInfo ci) {
        if(SplitScreenManager.isActive())
        {
            for(var racerView : SplitScreenManager.getRacerViews())
            {
                racerView.onSectionCompiled(section);
            }
        }
    }

    @Redirect(
        method = "setupRender",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/ViewArea;repositionCamera(DD)V"
        )
    )
    private void repositionActiveViewArea(ViewArea viewArea, double playerX, double playerZ) {
        SplitScreenManager.repositionViewArea(viewArea, playerX, playerZ);
    }
}
