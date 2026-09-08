package com.example.createletsrace;

import java.util.ArrayList;
import java.util.List;

import org.lwjgl.glfw.GLFW;

import com.example.createletsrace.racing.GameInstance;
import com.example.createletsrace.racing.GameInstanceClient;
import com.example.createletsrace.racing.PlayerRoster;

import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.gui.ConfigurationScreen;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;

// This class will not load on dedicated servers. Accessing client side code from here is safe.
@Mod(value = CreateLetsRace.MODID, dist = Dist.CLIENT)
// You can use EventBusSubscriber to automatically register all static methods in the class annotated with @SubscribeEvent
@EventBusSubscriber(modid = CreateLetsRace.MODID, value = Dist.CLIENT)
public class CreateLetsRaceClient {
    public CreateLetsRaceClient(ModContainer container) {
        // Allows NeoForge to create a config screen for this mod's configs.
        // The config screen is accessed by going to the Mods screen > clicking on your mod > clicking on config.
        // Do not forget to add translations for your config options to the en_us.json file.
        container.registerExtensionPoint(IConfigScreenFactory.class, ConfigurationScreen::new);
    }

    public static PlayerRoster GlobalClientSideRacerRoster = new PlayerRoster();
    public static GameInstanceClient CurrentClientGameInstance = null;

    @SubscribeEvent
    static void onClientSetup(FMLClientSetupEvent event) {
        // Some client setup code
        CreateLetsRace.LOGGER.info("HELLO FROM CLIENT SETUP");
        CreateLetsRace.LOGGER.info("MINECRAFT NAME >> {}", Minecraft.getInstance().getUser().getName());
    }

    @SubscribeEvent
    static void onClientTick(FMLClientSetupEvent event) {
        // Some client tick code
        CreateLetsRace.LOGGER.info("HELLO FROM CLIENT TICK");
    }

    @SubscribeEvent
    static void onClientConnect(FMLClientSetupEvent event) {
        // Some client connect code
        CreateLetsRace.LOGGER.info("HELLO FROM CLIENT CONNECT");


    }

    @SubscribeEvent
    public static void onClientJoinWorld(ClientPlayerNetworkEvent.LoggingIn event) {
        // Code executed when the client logs into a world/server
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        // Run your client-side tick code here
        if(CurrentClientGameInstance != null) {
            CurrentClientGameInstance.tick();
        }
    }

}
