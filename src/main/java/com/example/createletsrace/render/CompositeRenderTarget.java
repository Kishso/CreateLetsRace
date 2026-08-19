package com.example.createletsrace.render;

import java.util.ArrayList;
import java.util.List;

import com.mojang.blaze3d.pipeline.RenderTarget;

public class CompositeRenderTarget extends RenderTarget {

    private List<RenderTarget> subRenderTargets = new ArrayList<>();

    public CompositeRenderTarget(boolean useDepth) {
        super(useDepth);
    }

    public void AddRenderTarget(int xOffset, int yOffset)
    {
        
    }
    
}
