package com.example.createletsrace.mixin;

import com.example.createletsrace.CreateLetsRace;
import com.example.createletsrace.render.*;
import com.mojang.blaze3d.platform.Window;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.VertexSorting;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.DeltaTracker;
import org.spongepowered.asm.mixin.Mixin;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(GameRenderer.class)
public class GameRendererMixin {
    @Shadow @Final Minecraft minecraft;

    @Redirect(
    method = "render",
    at = @At(
        value = "INVOKE",
        target = "Lnet/minecraft/client/renderer/GameRenderer;renderLevel(Lnet/minecraft/client/DeltaTracker;)V"
    ))
    private void renderSplitScreenInstead(GameRenderer renderer, DeltaTracker deltaTracker) 
    {
        if (SplitScreenManager.isActive()) {
            SplitScreenManager.renderSplitScreen(renderer, deltaTracker, true);
        } else {
            renderer.renderLevel(deltaTracker);
        }
    }
}
