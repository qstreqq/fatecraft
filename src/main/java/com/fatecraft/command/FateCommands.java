package com.fatecraft.command;

import com.fatecraft.choice.ChoiceManager;
import com.fatecraft.core.FateMode;
import com.fatecraft.core.PlayMode;
import com.fatecraft.server.FateSavedData;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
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
                                .executes(ctx -> showChronicle(ctx.getSource()))
                        )
                        .then(Commands.literal("chronicle")
                                .executes(ctx -> showChronicle(ctx.getSource()))
                        )
                        .then(Commands.literal("storm")
                                .requires(src -> src.hasPermission(2))
                                .then(Commands.argument("count", IntegerArgumentType.integer(2, 20))
                                        .executes(ctx -> {
                                            int count = IntegerArgumentType.getInteger(ctx, "count");
                                            ChoiceManager.startBurst(ctx.getSource().getLevel(), count, 15);
                                            ctx.getSource().sendSuccess(() -> Component.literal("§d[WTFate] §fЗапущен шторм: " + count + " выборов."), true);
                                            return 1;
                                        })
                                        .then(Commands.argument("seconds", IntegerArgumentType.integer(5, 120))
                                                .executes(ctx -> {
                                                    int count = IntegerArgumentType.getInteger(ctx, "count");
                                                    int sec = IntegerArgumentType.getInteger(ctx, "seconds");
                                                    ChoiceManager.startBurst(ctx.getSource().getLevel(), count, sec);
                                                    ctx.getSource().sendSuccess(() -> Component.literal("§d[WTFate] §fЗапущен шторм: " + count + " выборов каждые " + sec + "с."), true);
                                                    return 1;
                                                })
                                        )
                                )
                        )
                        .then(Commands.literal("streamer")
                                .requires(src -> src.hasPermission(2))
                                .then(Commands.argument("state", StringArgumentType.word())
                                        .suggests((ctx, builder) -> SharedSuggestionProvider.suggest(new String[]{"on", "off"}, builder))
                                        .executes(ctx -> {
                                            String state = StringArgumentType.getString(ctx, "state");
                                            boolean on = state.equalsIgnoreCase("on") || state.equalsIgnoreCase("true");
                                            com.fatecraft.config.FateConfig.STREAMER_SAFE_MODE.set(on);
                                            ctx.getSource().sendSuccess(() -> Component.literal("§d[WTFate] §fStreamer-safe режим: " + (on ? "§aВКЛ" : "§cВЫКЛ")), true);
                                            return 1;
                                        })
                                )
                        )
                        .then(Commands.literal("voicestatus")
                                .requires(src -> src.hasPermission(2))
                                .executes(ctx -> {
                                    com.fatecraft.voice.SpeechChallengeManager.initBridgeIfNeeded();
                                    String s = com.fatecraft.voice.SpeechChallengeManager.getStatus();
                                    ctx.getSource().sendSuccess(() -> Component.literal("§d[WTFate] §fVoice: " + s), false);
                                    ctx.getSource().sendSuccess(() -> Component.literal("§7Если VoskReady=false — положи Vosk jar+модель или используй чат-фоллбек (напиши фразу в чат)."), false);
                                    ctx.getSource().sendSuccess(() -> Component.literal("§7Если PlasmoHooked=false — авто-слух из Plasmo недоступен, но чат/voiceok работают."), false);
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
                        .then(Commands.literal("undo")
                                .executes(ctx -> {
                                    ServerPlayer player = ctx.getSource().getPlayer();
                                    if (player == null) { ctx.getSource().sendFailure(Component.literal("Только игрок.")); return 0; }
                                    boolean ok = com.fatecraft.state.PermanentEffectManager.undoLast(player.serverLevel(), player);
                                    if (!ok) ctx.getSource().sendFailure(Component.literal("§d[WTFate] §fНечего откатывать."));
                                    return ok ? 1 : 0;
                                })
                        )
                        .then(Commands.literal("cleanse")
                                .executes(ctx -> {
                                    ServerPlayer player = ctx.getSource().getPlayer();
                                    if (player == null) { ctx.getSource().sendFailure(Component.literal("Только игрок.")); return 0; }
                                    com.fatecraft.state.PermanentEffectManager.clearAll(player.serverLevel(), player);
                                    ctx.getSource().sendSuccess(() -> Component.literal("§d[WTFate] §fВсе эффекты/формы очищены."), false);
                                    return 1;
                                })
                        )
                        .executes(ctx -> {
                            ctx.getSource().sendSuccess(() -> Component.literal("§d[WTFate] §fКоманды: /fatecraft status | trigger | mode | setup | reset | chronicle | storm | streamer | undo | cleanse | voicestatus | voiceok <player> | donkey <player>"), false);
                            return 1;
                        })
        );
    }

    private static int showChronicle(CommandSourceStack source) {
        ServerLevel level = source.getLevel();
        FateSavedData data = FateSavedData.get(level);
        java.util.List<String> history = data.getHistory();
        if (source.getEntity() instanceof ServerPlayer player) {
            com.fatecraft.network.NetworkHandler.sendToPlayer(player, new com.fatecraft.network.S2COpenChroniclePacket(history));
            // also send a short chat hint
            if (history.isEmpty()) {
                source.sendSuccess(() -> Component.literal("§5§l[Хроника мира] §7Пока тихо... Судьба ещё не вмешивалась."), false);
            } else {
                source.sendSuccess(() -> Component.literal("§5§l[Хроника мира] §fОткрыта хроника (" + history.size() + " записей)."), false);
            }
            return 1;
        }
        if (history.isEmpty()) {
            source.sendSuccess(() -> Component.literal("§5§l[Хроника мира] §7Пока тихо... Судьба ещё не вмешивалась."), false);
            return 1;
        }
        source.sendSuccess(() -> Component.literal("§5§l✦ Хроника мира WTFate ✦ §7(" + history.size() + ")"), false);
        int start = Math.max(0, history.size() - 20);
        if (start > 0) {
            final int hidden = start;
            source.sendSuccess(() -> Component.literal("§8... скрыто старых записей: " + hidden), false);
        }
        for (int i = start; i < history.size(); i++) {
            final int idx = i + 1;
            final String entry = history.get(i);
            String color = (idx == history.size()) ? "§e" : "§f";
            source.sendSuccess(() -> Component.literal("§7#" + idx + " " + color + entry), false);
        }
        source.sendSuccess(() -> Component.literal("§8Используй /fatecraft status для текущего состояния."), false);
        return 1;
    }
}
