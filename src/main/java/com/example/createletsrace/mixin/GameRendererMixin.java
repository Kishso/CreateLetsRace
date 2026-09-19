package com.example.createletsrace.mixin;

import com.example.createletsrace.render.*;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.DeltaTracker;
import org.spongepowered.asm.mixin.Mixin;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArgs;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.invoke.arg.Args;

@Mixin(GameRenderer.class)
public class GameRendererMixin {
    @Shadow @Final Minecraft minecraft;

    @Inject(method = "render", at = @At("HEAD"), cancellable = true)
    private void onRender(DeltaTracker deltaTracker, boolean renderLevel, CallbackInfo ci) {
        if (SplitScreenManager.isActive()) {
            SplitScreenManager.renderSplitScreen((GameRenderer) (Object) this, deltaTracker, renderLevel);
            ci.cancel(); // Bypass standard single-viewport rendering loop
        }
    }
}
