package com.example.createletsrace;

import java.util.ArrayList;

import com.example.createletsrace.network.CreateGamePacket;
import com.example.createletsrace.network.StartRacePacket;
import com.example.createletsrace.network.StopRacePacket;
import com.example.createletsrace.network.UpdateGameStatePacket;
import com.example.createletsrace.racing.GameInstance;
import com.example.createletsrace.racing.RaceCart;
import com.example.createletsrace.racing.game_states.WaitingForPlayersState;
import com.example.createletsrace.tracks.Checkpoint;
import com.example.createletsrace.tracks.RaceTrack;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.FloatArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;

import dev.ryanhcode.sable.api.command.SubLevelArgumentType;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.commands.arguments.ResourceArgument;
import net.minecraft.commands.arguments.ResourceLocationArgument;
import net.minecraft.commands.arguments.coordinates.BlockPosArgument;
import net.minecraft.commands.arguments.coordinates.RotationArgument;
import net.minecraft.commands.arguments.item.ItemArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;

@EventBusSubscriber(modid = CreateLetsRace.MODID)
public class CommandRegister {

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        CommandDispatcher<CommandSourceStack> dispatcher = event.getDispatcher();

        dispatcher.register(Commands.literal("createGame").executes(
            context -> {
                if(context.getSource().getLevel().isClientSide()) {
                    context.getSource().sendFailure(Component.literal("This command can only be run on the server."));
                    return 0; // Failure
                }

                var level = context.getSource().getLevel();
                var gameInstance = new GameInstance(level);
                gameInstance.addClient(context.getSource().getPlayer());
                CreateLetsRace.GAME_INSTANCES.put(context.getSource().getPlayer(), gameInstance);
                
                PacketDistributor.sendToPlayer(context.getSource().getPlayer(), new CreateGamePacket());

                gameInstance.setCurrentState(GameInstance.State.WAITING_FOR_PLAYERS);
                gameInstance.setStateImplmentation(new WaitingForPlayersState(gameInstance));
        
                context.getSource().sendSuccess(() -> Component.literal("Game instance started!"), true);
                return 1; // Success
            }

        ));

        dispatcher.register(Commands.literal("joinGame")
            .then(Commands.argument("hostPlayer", EntityArgument.player()).executes(
            context -> {
                CreateLetsRace.LOGGER.info("Player joining a current game!");
                if(context.getSource().getLevel().isClientSide()) {
                    context.getSource().sendFailure(Component.literal("This command can only be run on the server."));
                    return 0; // Failure
                }

                var gameInstance = CreateLetsRace.GAME_INSTANCES.get(EntityArgument.getPlayer(context, "hostPlayer"));
                if(gameInstance != null && gameInstance.getCurrentState() == GameInstance.State.WAITING_FOR_PLAYERS)
                {
                    gameInstance.addClient(context.getSource().getPlayer());
                    CreateLetsRace.GAME_INSTANCES.put(context.getSource().getPlayer(), gameInstance);
                    
                    PacketDistributor.sendToPlayer(context.getSource().getPlayer(), new CreateGamePacket());
                    PacketDistributor.sendToPlayer(context.getSource().getPlayer(), new UpdateGameStatePacket(gameInstance.getCurrentState()));
            
                    context.getSource().sendSuccess(() -> Component.literal("Game instance started!"), true);
                    return 1; // Success
                }
                else
                {
                    CreateLetsRace.LOGGER.info("Couldn't find game instance");
                    return 0;
                }
            }))

        );


        dispatcher.register(Commands.literal("addCart")
            .then(Commands.argument("sublevel", SubLevelArgumentType.singleSubLevel())
            .then(Commands.argument("cartId", StringArgumentType.string())
            .then(Commands.argument("primaryFrequency", ItemArgument.item(event.getBuildContext())).executes(context -> {

                var level = context.getSource().getLevel();
                if(level.isClientSide()) {
                    context.getSource().sendFailure(Component.literal("This command can only be run on the server."));
                    return 0; // Failure
                }

                // Add the cart to the server-side map
                RaceCart cart = new RaceCart(
                    StringArgumentType.getString(context, "cartId"),
                    level,
                    SubLevelArgumentType.getSingleSubLevel(context, "sublevel").getUniqueId(),
                    ItemArgument.getItem(context, "primaryFrequency").getItem());
                CreateLetsRace.CART_ROSTERS.get(level).addRaceCart(cart);
                context.getSource().sendSuccess(() -> Component.literal("Cart added!"), true);
                return 1; // Success
            }))))
        );

        dispatcher.register(
            Commands.literal("createTrack")
                .then(Commands.argument("trackName", StringArgumentType.string())
                .executes(context -> {
                    var trackRoster = CreateLetsRace.TRACK_ROSTERS.get(context.getSource().getLevel());
                    if(trackRoster != null)
                    {
                        trackRoster.addTrack(new RaceTrack(StringArgumentType.getString(context, "trackName")));
                        context.getSource().sendSuccess(() -> Component.literal("Track added!"), true);
                    }
                    return 1;
                }))
        );

        dispatcher.register(
            Commands.literal("addCheckpoint")
            .then(Commands.argument("trackName", StringArgumentType.string())
            .then(Commands.argument("centerPos", BlockPosArgument.blockPos())
            .then(Commands.argument("rotation", RotationArgument.rotation())
            .then(Commands.argument("width", IntegerArgumentType.integer())
            .executes(context -> {
                var trackRoster = CreateLetsRace.TRACK_ROSTERS.get(context.getSource().getLevel());
                if(trackRoster == null)
                {
                    return 0;
                }

                var track = trackRoster.getRaceTrack(StringArgumentType.getString(context, "trackName"));
                if(track == null)
                {
                    return 0;
                }

                // Spawn interaction block
                var interactionEntity = EntityType.INTERACTION.spawn(context.getSource().getLevel(),
                 BlockPosArgument.getBlockPos(context,
                     "centerPos"), MobSpawnType.EVENT);

                interactionEntity.setXRot(0);
                interactionEntity.setYRot(RotationArgument.getRotation(context, "rotation").getRotation(context.getSource()).y);

                track.addCheckPoint(
                    new Checkpoint(
                        BlockPosArgument.getBlockPos(context, "centerPos"),
                        RotationArgument.getRotation(context, "rotation").getRotation(context.getSource()).y,
                        IntegerArgumentType.getInteger(context, "width")
                        )
                    );
                trackRoster.markDirty();
                context.getSource().sendSuccess(() -> Component.literal("Checkpoint added!"), true);
                return 1;
            })))))
        );

        dispatcher.register(
          Commands.literal("setTrackMusic")
            .then(Commands.argument("trackName", StringArgumentType.string())
            .then(Commands.argument("sound", ResourceArgument.resource(event.getBuildContext(), Registries.SOUND_EVENT))
            .executes( context ->
                {
                    var trackRoster = CreateLetsRace.TRACK_ROSTERS.get(context.getSource().getLevel());
                    if(trackRoster == null)
                    {
                        return 0;
                    }

                    var track = trackRoster.getRaceTrack(StringArgumentType.getString(context, "trackName"));
                    if(track == null)
                    {
                        return 0;
                    }

                    Holder.Reference<SoundEvent> soundHolder = ResourceArgument.getResource(context, "sound", Registries.SOUND_EVENT);
                    track.setTrackMusic(soundHolder);
                    return 1;
                }
            )))
        );

        dispatcher.register(
            Commands.literal("startRace")
                .executes(context -> {
                    // Start the race for all racers in the roster
                    var level = context.getSource().getLevel();
                    CreateLetsRace.GlobalRacerRoster.StartRace(level);

                    var entities = level.getAllEntities();
                    var racerEntities = new ArrayList<Integer>();
                    
                    for(var entity : entities){
                        if(entity instanceof ArmorStand)
                        {
                            racerEntities.add(entity.getId());
                        }
                    }
                    PacketDistributor.sendToAllPlayers(new StartRacePacket(racerEntities));
                    context.getSource().sendSuccess(() -> Component.literal("Race started!"), true);
                    return 1; // Success
                })
        );

        dispatcher.register(
            Commands.literal("stopRace")
                .executes(context -> {
                    // Stop the race for all racers in the roster
                    CreateLetsRace.GlobalRacerRoster.StopRace(); 
                    PacketDistributor.sendToAllPlayers(new StopRacePacket());
                    context.getSource().sendSuccess(() -> Component.literal("Race stopped!"), true);
                    return 1; // Success
                })
        );
    }

}