package com.fatecraft.command;

import com.fatecraft.choice.ChoiceManager;
import com.fatecraft.core.FateMode;
import com.fatecraft.core.PlayMode;
import com.fatecraft.server.FateSavedData;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;

public final class FateCommands {
    private FateCommands() {}

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(
                Commands.literal("fatecraft")
                        .then(Commands.literal("status")
                                .executes(ctx -> {
                                    ServerLevel level = ctx.getSource().getLevel();
                                    String status = ChoiceManager.getStatus(level);
                                    for (String line : status.split("\n")) {
                                        ctx.getSource().sendSuccess(() -> Component.literal("§d[FateCraft] §f" + line), false);
                                    }
                                    return 1;
                                })
                        )
                        .then(Commands.literal("trigger")
                                .requires(src -> src.hasPermission(2))
                                .executes(ctx -> {
                                    ServerLevel level = ctx.getSource().getLevel();
                                    boolean ok = ChoiceManager.triggerChoice(level, ctx.getSource().getPlayer());
                                    if (ok) {
                                        ctx.getSource().sendSuccess(() -> Component.literal("§d[FateCraft] §fВыбор вызван."), true);
                                    }
                                    return ok ? 1 : 0;
                                })
                        )
                        .then(Commands.literal("mode")
                                .requires(src -> src.hasPermission(2))
                                .then(Commands.argument("intensity", StringArgumentType.word())
                                        .suggests((ctx, builder) -> SharedSuggestionProvider.suggest(new String[]{"classic", "adventure", "chaos"}, builder))
                                        .executes(ctx -> {
                                            String intensity = StringArgumentType.getString(ctx, "intensity");
                                            ServerLevel level = ctx.getSource().getLevel();
                                            FateSavedData data = FateSavedData.get(level);
                                            ChoiceManager.setMode(level, FateMode.byId(intensity), data.getPlayMode(), ctx.getSource().getPlayer());
                                            return 1;
                                        })
                                        .then(Commands.argument("play", StringArgumentType.word())
                                                .suggests((ctx, builder) -> SharedSuggestionProvider.suggest(new String[]{"solo", "coop"}, builder))
                                                .executes(ctx -> {
                                                    String intensity = StringArgumentType.getString(ctx, "intensity");
                                                    String play = StringArgumentType.getString(ctx, "play");
                                                    ServerLevel level = ctx.getSource().getLevel();
                                                    ChoiceManager.setMode(level, FateMode.byId(intensity), PlayMode.byId(play), ctx.getSource().getPlayer());
                                                    return 1;
                                                })
                                        )
                                )
                        )
                        .then(Commands.literal("reset")
                                .requires(src -> src.hasPermission(2))
                                .executes(ctx -> {
                                    ServerLevel level = ctx.getSource().getLevel();
                                    ChoiceManager.reset(level);
                                    ctx.getSource().sendSuccess(() -> Component.literal("§d[FateCraft] §fСостояние сброшено."), true);
                                    return 1;
                                })
                        )
                        .then(Commands.literal("setup")
                                .requires(src -> src.hasPermission(2))
                                .executes(ctx -> {
                                    if (ctx.getSource().getPlayer() == null) {
                                        ctx.getSource().sendFailure(Component.literal("Только игрок может открыть экран настройки."));
                                        return 0;
                                    }
                                    com.fatecraft.network.NetworkHandler.sendToPlayer(ctx.getSource().getPlayer(),
                                            new com.fatecraft.network.S2COpenModeSelectPacket());
                                    return 1;
                                })
                        )
                        .then(Commands.literal("history")
                                .executes(ctx -> {
                                    ServerLevel level = ctx.getSource().getLevel();
                                    FateSavedData data = FateSavedData.get(level);
                                    if (data.getHistory().isEmpty()) {
                                        ctx.getSource().sendSuccess(() -> Component.literal("§d[FateCraft] §fИстория пуста."), false);
                                    } else {
                                        ctx.getSource().sendSuccess(() -> Component.literal("§d[FateCraft] §fХроника мира:"), false);
                                        int i = 1;
                                        for (String h : data.getHistory()) {
                                            final int idx = i++;
                                            final String entry = h;
                                            ctx.getSource().sendSuccess(() -> Component.literal("§7" + idx + ". §f" + entry), false);
                                        }
                                    }
                                    return 1;
                                })
                        )
                        .executes(ctx -> {
                            ctx.getSource().sendSuccess(() -> Component.literal("§d[FateCraft] §fКоманды: /fatecraft status | trigger | mode <classic|adventure|chaos> [solo|coop] | setup | reset | history"), false);
                            return 1;
                        })
        );
    }
}
