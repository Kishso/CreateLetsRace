package com.example.createletsrace.mixin;

import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.core.SectionPos;
import net.minecraft.client.renderer.chunk.SectionRenderDispatcher;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SectionOcclusionGraph;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.example.createletsrace.CreateLetsRace;
import com.example.createletsrace.render.SplitScreenManager;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Mixin(SectionOcclusionGraph.class)
public class MixinSectionOcclusionGraph {

    @Unique
    private final Set<SectionRenderDispatcher.RenderSection> trackedSections = new HashSet<>();

    // 1.21.1 Signature uses a double-list framework for visible and checked render states
    @Inject(method = "addSectionsInFrustum", at = @At("HEAD"), cancellable = true)
    private void forceRemoteChunksVisible(Frustum frustum, List<SectionRenderDispatcher.RenderSection> visibleSections, CallbackInfo ci) {
        if (SplitScreenManager.isActive()) {
            Minecraft mc = Minecraft.getInstance();
            if (mc.levelRenderer == null || mc.level == null) return;
            
            // Access your ViewArea chunk collection array
            com.example.createletsrace.mixin.LevelRendererAccessor accessor = 
                (com.example.createletsrace.mixin.LevelRendererAccessor) mc.levelRenderer;
                
            net.minecraft.client.renderer.ViewArea viewAreaInstance = accessor.getViewArea();
            if (viewAreaInstance != null) {
                // Brute-force feed any chunk found within our packet-loaded cache that intersects the camera's sightline
                for (SectionRenderDispatcher.RenderSection section : viewAreaInstance.sections) {
                    if (section != null && !trackedSections.contains(section))
                    {
                        trackedSections.add(section);

                        SectionPos sectionPos = SectionPos.of(section.getOrigin());

                        if(frustum.isVisible(section.getBoundingBox())) {
                            if(sectionPos.y() == -4)
                            {
                                CreateLetsRace.LOGGER.info("Adding section [{}]", sectionPos);
                            }
                            visibleSections.add(section);
                        }
                        else
                        {
                            if(sectionPos.y() == -4)
                            {
                                CreateLetsRace.LOGGER.info("Not adding section [{}]", sectionPos);
                            }
                            
                        }
                    }
                    else if(section != null)
                    {
                        if(frustum.isVisible(section.getBoundingBox())) {
                            visibleSections.add(section);
                        }
                    }
                }
                ci.cancel(); // Terminate the player-relative graph calculation
            }
        }
    }
}

