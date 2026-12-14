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
import net.minecraft.server.level.ServerPlayer;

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
                                        ctx.getSource().sendSuccess(() -> Component.literal("§d[WTFate] §f" + line), false);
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
                                        ctx.getSource().sendSuccess(() -> Component.literal("§d[WTFate] §fВыбор вызван."), true);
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
                                    ctx.getSource().sendSuccess(() -> Component.literal("§d[WTFate] §fСостояние сброшено."), true);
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
                                        ctx.getSource().sendSuccess(() -> Component.literal("§d[WTFate] §fИстория пуста."), false);
                                    } else {
                                        ctx.getSource().sendSuccess(() -> Component.literal("§d[WTFate] §fХроника мира:"), false);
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
                        .then(Commands.literal("voiceok")
                                .requires(src -> src.hasPermission(2))
                                .then(Commands.argument("player", StringArgumentType.word())
                                        .suggests((ctx, builder) -> SharedSuggestionProvider.suggest(ctx.getSource().getServer().getPlayerNames(), builder))
                                        .executes(ctx -> {
                                            String name = StringArgumentType.getString(ctx, "player");
                                            ServerPlayer target = ctx.getSource().getServer().getPlayerList().getPlayerByName(name);
                                            if (target == null) {
                                                ctx.getSource().sendFailure(Component.literal("Игрок не найден: " + name));
                                                return 0;
                                            }
                                            boolean ok = com.fatecraft.voice.SpeechChallengeManager.forceComplete(target.getUUID(), ctx.getSource().getServer());
                                            if (ok) {
                                                ctx.getSource().sendSuccess(() -> Component.literal("§d[WTFate] §fГолосовое испытание засчитано для " + name), true);
                                            } else {
                                                ctx.getSource().sendFailure(Component.literal("У игрока нет активного голосового испытания."));
                                            }
                                            return ok ? 1 : 0;
                                        })
                                )
                        )
                        .then(Commands.literal("donkey")
                                .requires(src -> src.hasPermission(2))
                                .then(Commands.argument("player", StringArgumentType.word())
                                        .suggests((ctx, builder) -> SharedSuggestionProvider.suggest(ctx.getSource().getServer().getPlayerNames(), builder))
                                        .executes(ctx -> {
                                            String name = StringArgumentType.getString(ctx, "player");
                                            ServerPlayer target = ctx.getSource().getServer().getPlayerList().getPlayerByName(name);
                                            if (target == null) {
                                                ctx.getSource().sendFailure(Component.literal("Игрок не найден: " + name));
                                                return 0;
                                            }
                                            com.fatecraft.donkey.DonkeyCurseManager.cursePlayer(target.serverLevel(), target, 120);
                                            ctx.getSource().sendSuccess(() -> Component.literal("§d[WTFate] §f" + name + " теперь осёл на 120 сек."), true);
                                            return 1;
                                        })
                                )
                        )
                        .executes(ctx -> {
                            ctx.getSource().sendSuccess(() -> Component.literal("§d[WTFate] §fКоманды: /fatecraft status | trigger | mode <classic|adventure|chaos> [solo|coop] | setup | reset | history | voiceok <player> | donkey <player>"), false);
                            return 1;
                        })
        );
    }
}
