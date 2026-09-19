package com.example.createletsrace.render;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;

public class RacingScreen extends Screen{


    private Entity passenger;

    private int viewWidth;
    private int viewHeight;

    private int viewWidthOffset;
    private int viewHeightOffset;

    public RacingScreen(Component title, Entity passenger, int viewWidth, int viewHeight, int viewWidthOffset, int viewHeightOffset) {
        super(title);

        this.passenger = passenger;

        this.viewWidth = viewWidth;
        this.viewHeight = viewHeight;

        this.viewWidthOffset = viewWidthOffset;
        this.viewHeightOffset = viewHeightOffset;
    }

    @Override
    protected void init() {
        super.init();

        // Add a standard vanilla Button widget centered horizontally
        this.addRenderableWidget(Button.builder(
            Component.literal("Click Me!"), 
            button -> onButtonClicked())
            .bounds(this.viewWidthOffset + 38, this.viewHeightOffset + 70, 100, 20) // x, y, width, height
            .build()
        );
    }

    private void onButtonClicked() {
        // Handle button logic here (e.g., send network packet, print chat message)
        if (this.minecraft != null && this.minecraft.player != null) {
            this.minecraft.player.sendSystemMessage(Component.literal("Button was pressed!"));
            this.onClose(); // Closes the screen
        }
    }

    @Override
    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        // 1. Render the semi-transparent black background behind the UI
        this.renderBackground(guiGraphics, mouseX, mouseY, partialTick);

        // 3. Render the widgets (like buttons) and labels
        super.render(guiGraphics, mouseX, mouseY, partialTick);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
    
}
