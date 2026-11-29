package com.quiu;

import com.mojang.brigadier.CommandDispatcher;
import net.minecraft.command.CommandRegistryAccess;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;

public final class QuiuCommands {
    private QuiuCommands() {}

    public static void register(CommandDispatcher<ServerCommandSource> dispatcher,
                                CommandRegistryAccess registryAccess,
                                CommandManager.RegistrationEnvironment environment) {
        dispatcher.register(CommandManager.literal("quiu")
                .requires(src -> src.hasPermissionLevel(2))
                .then(CommandManager.literal("setreturn").executes(ctx -> {
                    ServerPlayerEntity p = ctx.getSource().getPlayerOrThrow();
                    QuiuConfig.setReturn(p.getBlockPos());
                    ctx.getSource().sendFeedback(() -> Text.literal("Punto de regreso guardado aqui (crater)."), true);
                    return 1;
                }))
                .then(CommandManager.literal("enter").executes(ctx -> {
                    QuiuTeleport.toQuiu(ctx.getSource().getPlayerOrThrow());
                    return 1;
                }))
                .then(CommandManager.literal("back").executes(ctx -> {
                    QuiuTeleport.toOverworld(ctx.getSource().getPlayerOrThrow());
                    return 1;
                })));
    }
}
