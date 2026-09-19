package com.example.createletsrace.render;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;

public class RacingScreen extends Screen{


    private Entity driver;

    private int viewWidth;
    private int viewHeight;

    private int viewWidthOffset;
    private int viewHeightOffset;

    public RacingScreen(Component title, Entity driver, int viewWidth int viewHeight, int viewWidthOffset, int viewHeightOffset) {
        super(title);

    }

    @Override
    protected void init() {
        super.init();

        // Calculate centered coordinates based on current window size
        this.leftPos = (this.width - this.imageWidth) / 2;
        this.topPos = (this.height - this.imageHeight) / 2;

        // Add a standard vanilla Button widget centered horizontally
        this.addRenderableWidget(Button.builder(
            Component.literal("Click Me!"), 
            button -> onButtonClicked())
            .bounds(this.leftPos + 38, this.topPos + 70, 100, 20) // x, y, width, height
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

        // 4. Render an additional string overlay
        guiGraphics.drawString(this.font, this.title, this.leftPos + 8, this.topPos + 6, 0x404040, false);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
    
}
