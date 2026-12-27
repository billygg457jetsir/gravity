package com.gravityfruit.mod.command;

import com.gravityfruit.mod.ability.AbilityManager;
import com.gravityfruit.mod.capability.GravityDataProvider;
import com.gravityfruit.mod.capability.IGravityData;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

public final class GravityCommand {
    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("gravityfruit")
                .requires(source -> source.hasPermission(2))
                .then(Commands.literal("stage")
                        .then(Commands.argument("value", IntegerArgumentType.integer(0, 3))
                                .executes(c -> set(c.getSource(), "stage", IntegerArgumentType.getInteger(c, "value")))))
                .then(Commands.literal("meter")
                        .then(Commands.argument("value", IntegerArgumentType.integer(0, 100))
                                .executes(c -> set(c.getSource(), "meter", IntegerArgumentType.getInteger(c, "value")))))
                .then(Commands.literal("remove").executes(c -> {
                    AbilityManager.remove(c.getSource().getPlayerOrException());
                    c.getSource().sendSuccess(() -> Component.translatable("commands.gravityfruit.remove"), false);
                    return 1;
                })));
    }

    private static int set(CommandSourceStack source, String what, int value) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        IGravityData data = GravityDataProvider.get(player);
        if (data == null || !data.hasGravityFruit()) {
            source.sendFailure(Component.translatable("commands.gravityfruit.no_fruit"));
            return 0;
        }
        if (what.equals("stage")) data.setUpgradeStage(value);
        else data.setForceMeter(value);
        AbilityManager.sync(player);
        source.sendSuccess(() -> Component.translatable("commands.gravityfruit." + what, value), false);
        return 1;
    }

    private GravityCommand() {}
}
