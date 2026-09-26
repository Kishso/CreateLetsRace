package com.example.createletsrace;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;

import org.slf4j.Logger;

import com.example.createletsrace.network.ControllerInputPacket;
import com.example.createletsrace.network.CreateGamePacket;
import com.example.createletsrace.network.NewPlayerRequestPacket;
import com.example.createletsrace.network.NewPlayerResponsePacket;
import com.example.createletsrace.network.SelectedCartPacket;
import com.example.createletsrace.network.StartRacePacket;
import com.example.createletsrace.network.StopRacePacket;
import com.example.createletsrace.network.UpdateGameStatePacket;
import com.example.createletsrace.network.UpdatedDriverLapPacket;
import com.example.createletsrace.network.UpdatedDriverRankingPacket;
import com.example.createletsrace.racing.CartRoster;
import com.example.createletsrace.racing.GameInstance;
import com.example.createletsrace.racing.PlayerRoster;
import com.example.createletsrace.tracks.TrackRoster;
import com.mojang.logging.LogUtils;
import com.simibubi.create.Create;
import com.simibubi.create.content.redstone.link.IRedstoneLinkable;

import dev.ryanhcode.sable.companion.SableCompanion;
import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.storage.DimensionDataStorage;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.EntityLeaveLevelEvent;
import net.neoforged.neoforge.event.level.ChunkEvent;
import net.neoforged.neoforge.event.level.LevelEvent;
import net.neoforged.neoforge.event.server.ServerStartingEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.DirectionalPayloadHandler;
import net.neoforged.neoforge.network.registration.HandlerThread;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

// The value here should match an entry in the META-INF/neoforge.mods.toml file
@Mod(CreateLetsRace.MODID)
public class CreateLetsRace {
    // Define mod id in a common place for everything to reference
    public static final String MODID = "createletsrace";
    // Directly reference a slf4j logger
    public static final Logger LOGGER = LogUtils.getLogger();
    // Create a Deferred Register to hold Blocks which will all be registered under the "createletsrace" namespace
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(MODID);
    // Create a Deferred Register to hold Items which will all be registered under the "createletsrace" namespace
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(MODID);
    // Create a Deferred Register to hold CreativeModeTabs which will all be registered under the "createletsrace" namespace
    public static final DeferredRegister<CreativeModeTab> CREATIVE_MODE_TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, MODID);

    // Creates a new Block with the id "createletsrace:example_block", combining the namespace and path
    public static final DeferredBlock<Block> EXAMPLE_BLOCK = BLOCKS.registerSimpleBlock("example_block", BlockBehaviour.Properties.of().mapColor(MapColor.STONE));
    // Creates a new BlockItem with the id "createletsrace:example_block", combining the namespace and path
    public static final DeferredItem<BlockItem> EXAMPLE_BLOCK_ITEM = ITEMS.registerSimpleBlockItem("example_block", EXAMPLE_BLOCK);

    // Creates a new food item with the id "createletsrace:example_id", nutrition 1 and saturation 2
    public static final DeferredItem<Item> EXAMPLE_ITEM = ITEMS.registerSimpleItem("example_item", new Item.Properties().food(new FoodProperties.Builder()
            .alwaysEdible().nutrition(1).saturationModifier(2f).build()));

    // Creates a creative tab with the id "createletsrace:example_tab" for the example item, that is placed after the combat tab
    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> EXAMPLE_TAB = CREATIVE_MODE_TABS.register("example_tab", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.createletsrace")) //The language key for the title of your CreativeModeTab
            .withTabsBefore(CreativeModeTabs.COMBAT)
            .icon(() -> EXAMPLE_ITEM.get().getDefaultInstance())
            .displayItems((parameters, output) -> {
                output.accept(EXAMPLE_ITEM.get());// Add the example item to the tab. For your own tabs, this method is preferred over the event
            }).build());

    // The constructor for the mod class is the first code that is run when your mod is loaded.
    // FML will recognize some parameter types like IEventBus or ModContainer and pass them in automatically.
    public CreateLetsRace(IEventBus modEventBus, ModContainer modContainer) {
        // Register the commonSetup method for modloading
        modEventBus.addListener(this::commonSetup);

        // Register the Deferred Register to the mod event bus so blocks get registered
        BLOCKS.register(modEventBus);
        // Register the Deferred Register to the mod event bus so items get registered
        ITEMS.register(modEventBus);
        // Register the Deferred Register to the mod event bus so tabs get registered
        CREATIVE_MODE_TABS.register(modEventBus);

        // Register ourselves for server and other game events we are interested in.
        // Note that this is necessary if and only if we want *this* class (CreateLetsRace) to respond directly to events.
        // Do not add this line if there are no @SubscribeEvent-annotated functions in this class, like onServerStarting() below.
        NeoForge.EVENT_BUS.register(this);

        // NeoForge.EVENT_BUS.register(new RaceRenderHooks());

        // Register the item to a creative tab
        modEventBus.addListener(this::addCreative);

        modEventBus.addListener(this::registerPayloads);

        // Register our mod's ModConfigSpec so that FML can create and load the config file for us
        modContainer.registerConfig(ModConfig.Type.COMMON, Config.SPEC);
    }

    private void commonSetup(FMLCommonSetupEvent event) {
        // Some common setup code
        LOGGER.info("HELLO FROM COMMON SETUP");

        if (Config.LOG_DIRT_BLOCK.getAsBoolean()) {
            LOGGER.info("DIRT BLOCK >> {}", BuiltInRegistries.BLOCK.getKey(Blocks.DIRT));
        }

        LOGGER.info("{}{}", Config.MAGIC_NUMBER_INTRODUCTION.get(), Config.MAGIC_NUMBER.getAsInt());

        Config.ITEM_STRINGS.get().forEach((item) -> LOGGER.info("ITEM >> {}", item));
    }

    // Add the example block item to the building blocks tab
    private void addCreative(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.BUILDING_BLOCKS) {
            event.accept(EXAMPLE_BLOCK_ITEM);
        }
    }

    public static HashMap<ServerLevel, CartRoster> CART_ROSTERS = new HashMap<>();
    public static HashMap<ServerLevel, TrackRoster> TRACK_ROSTERS = new HashMap<>();
    public static PlayerRoster GlobalRacerRoster = new PlayerRoster();

    public static HashMap<Player, GameInstance> GAME_INSTANCES = new HashMap<>();
    

    public static boolean isInvolvedRacePlayer(Entity player) {
        if(GAME_INSTANCES.containsKey(player)) {
            return true;
        }
        return false;
    }

    // You can use SubscribeEvent and let the Event Bus discover methods to call
    @SubscribeEvent
    public void onServerStarting(ServerStartingEvent event) {
        // Do something when the server starts
        LOGGER.info("HELLO from server starting");  

        

    }

    @SubscribeEvent
    public void onServerLevelLoad(LevelEvent.Load event) {
        if (event.getLevel() instanceof ServerLevel serverLevel) {
            // Create.REDSTONE_LINK_NETWORK_HANDLER.networksIn(serverLevel).clear();
            DimensionDataStorage storage = serverLevel.getDataStorage();
            CART_ROSTERS.put(serverLevel, storage.computeIfAbsent(
                new SavedData.Factory<CartRoster>(CartRoster::create, (tag, registries) -> CartRoster.load(tag, registries, serverLevel)), MODID + "_cart_roster"));
            TRACK_ROSTERS.put(serverLevel, storage.computeIfAbsent(
                new SavedData.Factory<TrackRoster>(TrackRoster::create, (tag, registries) -> TrackRoster.load(tag, registries, serverLevel)), MODID + "_track_roster"));
        }
    }

    @SubscribeEvent
    public void onChunkLoad(ChunkEvent.Load event) {
        if (event.getLevel() instanceof ServerLevel serverLevel) {
            // Safe to run server-specific logic for this level/dimension

        }
    }


    @SubscribeEvent
    public void onServerPostTick(ServerTickEvent.Post event) {
        // Retrieve the server instance directly from the event
        for(var gameInstance : new HashSet<GameInstance>(GAME_INSTANCES.values()))
        {
            gameInstance.tick();
        }
    
    }

    public void registerPayloads(final RegisterPayloadHandlersEvent event) {
        // Sets the current network version
        final PayloadRegistrar registrar = event.registrar(CreateLetsRace.MODID)
            .executesOn(HandlerThread.NETWORK); // All subsequent payloads will register on the network thread
        registrar.playToServer(
            ControllerInputPacket.TYPE,
            ControllerInputPacket.STREAM_CODEC,
            ControllerInputPacket::handle
        );

        registrar.playToClient(
            StartRacePacket.TYPE,
            StartRacePacket.STREAM_CODEC,
            StartRacePacket::handleClient
        );

        registrar.playToClient(
            StopRacePacket.TYPE,
            StopRacePacket.STREAM_CODEC,
            StopRacePacket::handleClient
        );

        registrar.playToClient(
            CreateGamePacket.TYPE,
            CreateGamePacket.STREAM_CODEC,
            CreateGamePacket::handleClient
        );

        registrar.playBidirectional(
            UpdateGameStatePacket.TYPE,
            UpdateGameStatePacket.STREAM_CODEC,
            new DirectionalPayloadHandler<>(
                UpdateGameStatePacket::handleClient, 
                UpdateGameStatePacket::handle)
        );

        registrar.playToServer(
            NewPlayerRequestPacket.TYPE,
            NewPlayerRequestPacket.STREAM_CODEC,
            NewPlayerRequestPacket::handle
        );

        registrar.playToClient(
            NewPlayerResponsePacket.TYPE,
            NewPlayerResponsePacket.STREAM_CODEC,
            NewPlayerResponsePacket::handleClient
        );

        registrar.playToClient(
            SelectedCartPacket.TYPE,
            SelectedCartPacket.STREAM_CODEC,
            SelectedCartPacket::handleClient);

        registrar.playToClient(
            UpdatedDriverRankingPacket.TYPE,
            UpdatedDriverRankingPacket.STREAM_CODEC,
            UpdatedDriverRankingPacket::handleClient);

        registrar.playToClient(
            UpdatedDriverLapPacket.TYPE,
            UpdatedDriverLapPacket.STREAM_CODEC,
            UpdatedDriverLapPacket::handleClient);
    }
}
