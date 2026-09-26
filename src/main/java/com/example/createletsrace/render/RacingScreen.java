package com.example.createletsrace.render;

import java.util.Collection;
import java.util.HashMap;

import com.example.createletsrace.CreateLetsRace;
import com.example.createletsrace.racing.RacerClient;
import com.mojang.blaze3d.systems.RenderSystem;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;

public class RacingScreen extends Screen{

    private static final ResourceLocation SPRITE_1ST = 
        ResourceLocation.fromNamespaceAndPath(CreateLetsRace.MODID, "textures/gui/1st.png");
    private static final ResourceLocation SPRITE_2ND = 
        ResourceLocation.fromNamespaceAndPath(CreateLetsRace.MODID, "textures/gui/2nd.png");
    private static final ResourceLocation SPRITE_3RD = 
        ResourceLocation.fromNamespaceAndPath(CreateLetsRace.MODID, "textures/gui/3rd.png");
    private static final ResourceLocation SPRITE_4TH = 
        ResourceLocation.fromNamespaceAndPath(CreateLetsRace.MODID, "textures/gui/4th.png");


    private record SplitScreenInfo(int viewWidth, int viewHeight, int viewWidthOffset, int viewHeightOffset){};

    private HashMap<String, SplitScreenInfo> racerScreenInfos;
    private HashMap<SplitScreenInfo, Integer> rankings;
    private HashMap<SplitScreenInfo, Integer> laps;

    private int MAX_COLUMNS = 2;
    private int MAX_ROWS = 2;


    public RacingScreen(Component title, Collection<RacerClient> racers) {
        super(title);

        racerScreenInfos = new HashMap<>();
        rankings = new HashMap<>();
        laps = new HashMap<>();

        var window = Minecraft.getInstance().getWindow();
        var individualScreenWidth = racers.size() > 1 ? window.getGuiScaledWidth() / MAX_COLUMNS : window.getGuiScaledWidth();
        var individualScreenHeight = racers.size() > 2 ? window.getGuiScaledHeight() / MAX_ROWS : window.getGuiScaledHeight();

        int currentWidthOffset = 0;
        int currentHeightOffset = 0;
        for(var racer : racers)
        {
            racerScreenInfos.put(racer.getRacerId(), new SplitScreenInfo(individualScreenWidth, individualScreenHeight, currentWidthOffset, currentHeightOffset));

            currentWidthOffset += individualScreenWidth;
            if(currentWidthOffset >= individualScreenWidth * MAX_COLUMNS)
            {
                currentWidthOffset = 0;
                currentHeightOffset += individualScreenHeight;
            }
        }
    }

    @Override
    protected void init() {
        super.init();
    }

    public void updateRanking(String racerId, int ranking)
    {
        if(!racerScreenInfos.containsKey(racerId))
        {
            return;
        }

        var screenInfo = racerScreenInfos.get(racerId);

        rankings.put(screenInfo, ranking);
    }

    public void updateLap(String racerId, int lap)
    {
        if(!racerScreenInfos.containsKey(racerId))
        {
            return;
        }

        var screenInfo = racerScreenInfos.get(racerId);

        laps.put(screenInfo, lap);
    }


    @Override
    public void renderBackground(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        
    }

    @Override
    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        
        this.renderBackground(guiGraphics, mouseX, mouseY, partialTick);

        super.render(guiGraphics, mouseX, mouseY, partialTick);

        for(var screenInfo : racerScreenInfos.values())
        {

            if(rankings.containsKey(screenInfo))
            {
                String displayString = rankings.get(screenInfo).toString();
                switch(rankings.get(screenInfo) % 10)
                {
                    case 1 -> {displayString = displayString + "st"; break;}
                    case 2 -> {displayString = displayString + "nd"; break;}
                    case 3 -> {displayString = displayString + "rd"; break;}
                    default -> {displayString =  displayString + "th"; break;}
                }

                float scale = 1.5f; 
                guiGraphics.pose().pushPose();
                guiGraphics.pose().scale(scale, scale, 1.0f);

                int originalX = screenInfo.viewWidthOffset + 4;
                int originalY = screenInfo.viewHeightOffset + 4;
                int scaledX = (int) (originalX / scale);
                int scaledY = (int) (originalY / scale);

                guiGraphics.drawString(this.font, displayString, scaledX, scaledY, 0xFFFFFFFF, true);
                guiGraphics.pose().popPose();
            }

            
            if(laps.containsKey(screenInfo))
            {
                guiGraphics.drawString(this.font, "Lap " + laps.get(screenInfo).toString(), screenInfo.viewWidthOffset + 4, screenInfo.viewHeightOffset + (int)(this.font.lineHeight * 1.5) + 4, 0xFFFFFFFF, true);
            }
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
    
}
