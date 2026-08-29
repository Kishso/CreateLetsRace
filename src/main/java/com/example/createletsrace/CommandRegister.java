package com.example.createletsrace;

import java.util.ArrayList;

import org.joml.Vector3d;

import com.example.createletsrace.network.StopRacePacket;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;

import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.api.SubLevelHelper;
import dev.ryanhcode.sable.api.command.SubLevelArgumentType;
import dev.ryanhcode.sable.api.physics.PhysicsPipeline;
import dev.ryanhcode.sable.api.sublevel.ServerSubLevelContainer;
import dev.ryanhcode.sable.api.sublevel.SubLevelContainer;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import dev.ryanhcode.sable.sublevel.SubLevel;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.item.ItemArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.animal.Fox;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.npc.Villager;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;

@EventBusSubscriber(modid = CreateLetsRace.MODID)
public class CommandRegister {

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        CommandDispatcher<CommandSourceStack> dispatcher = event.getDispatcher();
        
        dispatcher.register(
            Commands.literal("addRacer")
                .then(Commands.argument("racerId", StringArgumentType.string())
                    .executes(context -> {
                        String racerId = StringArgumentType.getString(context, "racerId");

                        if(context.getSource().getLevel().isClientSide()) {
                            context.getSource().sendFailure(Component.literal("This command can only be run on the server."));
                            return 0; // Failure
                        }

                        if(context.getSource().getPlayer() == null) {
                            context.getSource().sendFailure(Component.literal("This command can only be run by a player."));
                            return 0; // Failure
                        }

                        PacketDistributor.sendToPlayer(context.getSource().getPlayer(), new AddRacerRequestPacket(racerId));

                        // Add the racer to the server-side map
                        CreateLetsRace.GlobalRacerRoster.addServerRacer(new RacerServer(racerId));
                        
                        CreateLetsRace.GlobalRacerRoster.addInvolvedPlayer(context.getSource().getPlayer());

                        context.getSource().sendSuccess(() -> Component.literal("Racer added!"), true);
                        return 1; // Success
                    })
                )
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
                    SubLevelArgumentType.getSingleSubLevel(context, "sublevel"),
                    ItemArgument.getItem(context, "primaryFrequency").getItem());
                CreateLetsRace.GlobalCartRosters.get(level).addRaceCart(cart);
                context.getSource().sendSuccess(() -> Component.literal("Cart added!"), true);
                return 1; // Success
            }))))
        );

        dispatcher.register(Commands.literal("selectCart")
            .then(Commands.argument("racerId", StringArgumentType.string())
            .then(Commands.argument("cartId", StringArgumentType.string())
                .executes(context -> {
                String racerId = StringArgumentType.getString(context, "racerId");
                String cartId = StringArgumentType.getString(context, "cartId");

                var level = context.getSource().getLevel();
                if(level.isClientSide()) {
                    context.getSource().sendFailure(Component.literal("This command can only be run on the server."));
                    return 0; // Failure
                }

                var racer = CreateLetsRace.GlobalRacerRoster.getServerRacerById(racerId);
                if(racer == null) {
                    context.getSource().sendFailure(Component.literal("No racer found with ID: " + racerId));
                    return 0; // Failure
                }

                var cart = CreateLetsRace.GlobalCartRosters.get(level).getRaceCartById(cartId);
                if(cart == null) {
                    context.getSource().sendFailure(Component.literal("No cart found with ID: " + cartId));
                    return 0; // Failure
                }

                racer.SetRaceCart(cart);
                context.getSource().sendSuccess(() -> Component.literal("Racer " + racerId + " has selected cart " + cartId), true);
                return 1; // Success
            })))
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