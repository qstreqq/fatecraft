package com.fatecraft.choice;

import com.fatecraft.FateCraft;
import com.fatecraft.client.ClientFateState;
import com.fatecraft.config.FateConfig;
import com.fatecraft.core.FateMode;
import com.fatecraft.core.PlayMode;
import com.fatecraft.network.NetworkHandler;
import com.fatecraft.network.S2CCloseChoicePacket;
import com.fatecraft.network.S2COpenModeSelectPacket;
import com.fatecraft.network.S2CShowChoicePacket;
import com.fatecraft.network.S2CSyncFatePacket;
import com.fatecraft.server.FateSavedData;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

import javax.annotation.Nullable;
import java.util.*;

public final class ChoiceManager {
    private static final Random RANDOM = new Random();

    private ChoiceManager() {}

    public static void onPlayerLoggedIn(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        FateSavedData data = FateSavedData.get(level);
        NetworkHandler.sendToPlayer(player, new S2CSyncFatePacket(data.getFateMode(), data.getPlayMode(), data.isConfigured()));
        com.fatecraft.compat.ModIntegrations.announceIntegrations(player);

        if (!data.isConfigured()) {
            // Ask the first/op player to configure.
            if (player.hasPermissions(2) || (level.getServer() != null && level.getServer().isSingleplayerOwner(player.getGameProfile()))) {
                NetworkHandler.sendToPlayer(player, new S2COpenModeSelectPacket());
            } else {
                player.displayClientMessage(Component.literal("§d[FateCraft] §fМир ещё не настроен. Попросите оператора выбрать режим."), false);
            }
            return;
        }

        // If a choice is active, show it to the joining player (if they haven't resolved personal choice).
        if (data.isChoiceActive()) {
            if (data.getActiveScope() == ChoiceScope.PERSONAL && data.isResolved(player.getUUID())) {
                return;
            }
            ChoiceEvent event = ChoiceRegistry.getById(data.getActiveEventId());
            if (event != null) {
                List<ClientFateState.ClientChoiceOption> opts = buildClientOptions(event, data.getActiveOptionIds());
                int seconds = Math.max(1, data.getVoteTicksRemaining() / 20);
                NetworkHandler.sendToPlayer(player, new S2CShowChoicePacket(event.getId(), event.getTitle(), event.getDescription(), seconds, opts));
            }
        }
    }

    public static void setMode(ServerLevel level, FateMode fateMode, PlayMode playMode, @Nullable ServerPlayer source) {
        FateSavedData data = FateSavedData.get(level);
        data.setFateMode(fateMode);
        data.setPlayMode(playMode);
        data.setConfigured(true);
        data.setTicksUntilNextChoice(FateConfig.FIRST_CHOICE_DELAY_SECONDS.get() * 20);
        data.clearChoice();

        NetworkHandler.sendToAll(new S2CSyncFatePacket(fateMode, playMode, true));
        NetworkHandler.sendToAll(new S2CCloseChoicePacket(""));

        Component msg = Component.literal("§d[FateCraft] §fРежим выбран: §e" + fateMode.getDisplayName().getString() + "§f / §e" + playMode.getDisplayName().getString());
        for (ServerPlayer p : level.getServer().getPlayerList().getPlayers()) {
            p.displayClientMessage(msg, false);
        }
        FateCraft.LOGGER.info("FateCraft mode set to {} / {} by {}", fateMode.getId(), playMode.getId(), source == null ? "system" : source.getGameProfile().getName());
    }

    public static void tick(ServerLevel level) {
        if (level.dimension() != ServerLevel.OVERWORLD) return;
        FateSavedData data = FateSavedData.get(level);

        tickDelayedEvents(level, data);

        if (!data.isConfigured()) return;
        MinecraftServer server = level.getServer();
        if (server.getPlayerList().getPlayerCount() == 0) return;

        if (data.isChoiceActive()) {
            int remaining = data.getVoteTicksRemaining() - 1;
            data.setVoteTicksRemaining(remaining);
            if (remaining <= 0) {
                resolveActiveChoice(level, null);
            }
            return;
        }

        int ticks = data.getTicksUntilNextChoice() - 1;
        data.setTicksUntilNextChoice(ticks);
        if (ticks <= 0) {
            triggerChoice(level, null);
        }
    }

    public static boolean triggerChoice(ServerLevel level, @Nullable ServerPlayer source) {
        FateSavedData data = FateSavedData.get(level);
        if (!data.isConfigured()) {
            if (source != null) {
                source.displayClientMessage(Component.literal("§c[FateCraft] Сначала выберите режим: /fatecraft mode <classic|adventure|chaos> <solo|coop>"), false);
            }
            return false;
        }
        if (data.isChoiceActive()) {
            if (source != null) {
                source.displayClientMessage(Component.literal("§c[FateCraft] Выбор уже активен."), false);
            }
            return false;
        }

        int gameMinutes = (int) (level.getGameTime() / (20 * 60));
        List<ChoiceEvent> eligible = new ArrayList<>(ChoiceRegistry.getEligible(data.getFateMode(), gameMinutes));
        // avoid repeating last event
        String last = getLastEventId(data);
        if (eligible.size() > 1 && last != null) {
            eligible.removeIf(e -> e.getId().equals(last));
        }
        if (eligible.isEmpty()) {
            eligible = new ArrayList<>(ChoiceRegistry.getEligible(data.getFateMode(), gameMinutes));
        }
        if (eligible.isEmpty()) {
            if (source != null) {
                source.displayClientMessage(Component.literal("§c[FateCraft] Нет доступных выборов."), false);
            }
            return false;
        }

        ChoiceEvent event = eligible.get(RANDOM.nextInt(eligible.size()));
        List<String> optionIds = new ArrayList<>();
        for (ChoiceOption opt : event.getOptions()) {
            optionIds.add(opt.getId());
        }

        ChoiceScope scope = event.getScope();
        // In solo, global/personal doesn't change much; keep it simple.
        // In coop, PERSONAL means each player gets their own result.
        int voteTicks = FateConfig.VOTE_DURATION_SECONDS.get() * 20;
        data.startChoice(event.getId(), optionIds, voteTicks, scope);

        List<ClientFateState.ClientChoiceOption> clientOptions = buildClientOptions(event, optionIds);
        String shownTitle = event.getTitle();
        String shownDesc = event.getDescription();
        if (data.getPlayMode() == PlayMode.COOP) {
            if (scope == ChoiceScope.PERSONAL) {
                shownDesc = "[Личный выбор] " + shownDesc;
            } else {
                shownDesc = "[Общее голосование] " + shownDesc;
            }
        }
        S2CShowChoicePacket packet = new S2CShowChoicePacket(event.getId(), shownTitle, shownDesc, FateConfig.VOTE_DURATION_SECONDS.get(), clientOptions);
        for (ServerPlayer p : level.getServer().getPlayerList().getPlayers()) {
            NetworkHandler.sendToPlayer(p, packet);
        }

        if (FateConfig.ANNOUNCE_IN_CHAT.get()) {
            String scopeLabel = (data.getPlayMode() == PlayMode.COOP && scope == ChoiceScope.PERSONAL)
                    ? " §b[личный выбор]"
                    : (data.getPlayMode() == PlayMode.COOP ? " §6[общее голосование]" : "");
            Component announce = Component.literal("§5§l[Судьба] §d" + event.getTitle() + " §7— " + event.getDescription() + scopeLabel);
            for (ServerPlayer p : level.getServer().getPlayerList().getPlayers()) {
                p.displayClientMessage(announce, false);
                p.playNotifySound(net.minecraft.sounds.SoundEvents.NOTE_BLOCK_BELL.value(), net.minecraft.sounds.SoundSource.MASTER, 0.8f, 0.8f);
            }
        }

        FateCraft.LOGGER.info("Triggered choice event: {} (scope={})", event.getId(), scope);
        return true;
    }

    public static void submitVote(ServerLevel level, ServerPlayer player, int optionIndex) {
        FateSavedData data = FateSavedData.get(level);
        if (!data.isChoiceActive()) return;
        if (optionIndex < 0 || optionIndex >= data.getActiveOptionIds().size()) return;

        if (data.getActiveScope() == ChoiceScope.PERSONAL && data.getPlayMode() == PlayMode.COOP) {
            if (data.isResolved(player.getUUID())) {
                player.displayClientMessage(Component.literal("§d[FateCraft] §7Ты уже сделал свой выбор."), false);
                return;
            }
            data.recordVote(player.getUUID(), optionIndex);
            String chosenTitle = applyOptionToPlayer(level, data, player, optionIndex);
            data.markResolved(player.getUUID());
            String msg = (chosenTitle != null)
                    ? "§d[FateCraft] §fТвой личный выбор применён: §e" + chosenTitle
                    : "§d[FateCraft] §fТвой личный выбор принят: вариант §e" + (optionIndex + 1);
            NetworkHandler.sendToPlayer(player, new S2CCloseChoicePacket(msg));

            // If everyone online resolved, close the event.
            if (allOnlineResolved(level, data)) {
                finalizePersonalChoice(level, data);
            }
            return;
        }

        // GLOBAL (or SOLO)
        data.recordVote(player.getUUID(), optionIndex);
        player.displayClientMessage(Component.literal("§d[FateCraft] §fГолос принят: вариант §e" + (optionIndex + 1)), false);

        if (data.getPlayMode() == PlayMode.SOLO) {
            // In solo, resolve immediately on first vote.
            resolveActiveChoice(level, optionIndex);
            return;
        }

        // Coop global: if all online players voted, resolve.
        int online = level.getServer().getPlayerList().getPlayerCount();
        if (data.getVotes().size() >= online) {
            resolveActiveChoice(level, null);
        } else {
            // Broadcast vote progress
            Component progress = Component.literal("§d[FateCraft] §fГолосов: §e" + data.getVotes().size() + "§f/§e" + online);
            for (ServerPlayer p : level.getServer().getPlayerList().getPlayers()) {
                p.displayClientMessage(progress, true); // action bar
            }
        }
    }

    public static void resolveActiveChoice(ServerLevel level, @Nullable Integer forcedWinnerIndex) {
        FateSavedData data = FateSavedData.get(level);
        if (!data.isChoiceActive()) return;

        if (data.getActiveScope() == ChoiceScope.PERSONAL && data.getPlayMode() == PlayMode.COOP) {
            // Apply random choice for unresolved players, then finalize.
            for (ServerPlayer p : level.getServer().getPlayerList().getPlayers()) {
                if (data.isResolved(p.getUUID())) continue;
                int pick = RANDOM.nextInt(Math.max(1, data.getActiveOptionIds().size()));
                data.recordVote(p.getUUID(), pick);
                applyOptionToPlayer(level, data, p, pick);
                data.markResolved(p.getUUID());
                p.displayClientMessage(Component.literal("§d[FateCraft] §7Время вышло — судьба выбрала за тебя вариант §e" + (pick + 1)), false);
            }
            finalizePersonalChoice(level, data);
            return;
        }

        // GLOBAL resolution
        ChoiceEvent event = ChoiceRegistry.getById(data.getActiveEventId());
        List<String> optionIds = new ArrayList<>(data.getActiveOptionIds());
        if (event == null || optionIds.isEmpty()) {
            data.clearChoice();
            scheduleNext(level, data);
            NetworkHandler.sendToAll(new S2CCloseChoicePacket("§c[FateCraft] Выбор отменён (событие не найдено)."));
            return;
        }

        int winnerIndex = forcedWinnerIndex != null ? forcedWinnerIndex : pickWinnerIndex(data, optionIds.size());
        winnerIndex = Math.max(0, Math.min(winnerIndex, optionIds.size() - 1));

        String winnerOptionId = optionIds.get(winnerIndex);
        ChoiceOption winner = findOption(event, winnerOptionId, winnerIndex);

        String resultMessage;
        if (winner != null) {
            ChoiceContext ctx = new ChoiceContext(level.getServer(), level, new ArrayList<>(level.getServer().getPlayerList().getPlayers()), data, RANDOM);
            try {
                winner.getEffect().apply(ctx);
            } catch (Exception e) {
                FateCraft.LOGGER.error("Error applying choice effect {} / {}", event.getId(), winner.getId(), e);
            }
            data.addHistory("[" + data.getFateMode().getId() + "] " + event.getTitle() + " -> " + winner.getTitle());
            resultMessage = "§5§l[Судьба] §fВыбрано: §e" + winner.getTitle();
            FateCraft.LOGGER.info("Choice resolved: {} -> {} (votes={})", event.getId(), winner.getId(), data.getVotes());
        } else {
            resultMessage = "§c[FateCraft] Не удалось применить выбор.";
        }

        data.clearChoice();
        scheduleNext(level, data);

        NetworkHandler.sendToAll(new S2CCloseChoicePacket(resultMessage));
    }

    private static String applyOptionToPlayer(ServerLevel level, FateSavedData data, ServerPlayer player, int optionIndex) {
        ChoiceEvent event = ChoiceRegistry.getById(data.getActiveEventId());
        List<String> optionIds = new ArrayList<>(data.getActiveOptionIds());
        if (event == null || optionIds.isEmpty()) return null;

        optionIndex = Math.max(0, Math.min(optionIndex, optionIds.size() - 1));
        String optionId = optionIds.get(optionIndex);
        ChoiceOption option = findOption(event, optionId, optionIndex);
        if (option == null) return null;

        ChoiceContext ctx = new ChoiceContext(level.getServer(), level, List.of(player), data, RANDOM);
        try {
            option.getEffect().apply(ctx);
        } catch (Exception e) {
            FateCraft.LOGGER.error("Error applying personal choice {} / {} for {}", event.getId(), option.getId(), player.getGameProfile().getName(), e);
        }
        data.addHistory("[" + data.getFateMode().getId() + "/personal] " + event.getTitle() + " -> " + player.getGameProfile().getName() + ": " + option.getTitle());
        return option.getTitle();
    }

    private static void finalizePersonalChoice(ServerLevel level, FateSavedData data) {
        String title = data.getActiveEventId();
        ChoiceEvent event = ChoiceRegistry.getById(data.getActiveEventId());
        if (event != null) title = event.getTitle();
        data.clearChoice();
        scheduleNext(level, data);
        NetworkHandler.sendToAll(new S2CCloseChoicePacket("§5§l[Судьба] §fЛичные выборы завершены: §e" + title));
    }

    private static boolean allOnlineResolved(ServerLevel level, FateSavedData data) {
        for (ServerPlayer p : level.getServer().getPlayerList().getPlayers()) {
            if (!data.isResolved(p.getUUID())) return false;
        }
        return true;
    }

    private static ChoiceOption findOption(ChoiceEvent event, String optionId, int index) {
        for (ChoiceOption opt : event.getOptions()) {
            if (opt.getId().equals(optionId)) return opt;
        }
        if (index >= 0 && index < event.getOptions().size()) return event.getOptions().get(index);
        return null;
    }

    private static int pickWinnerIndex(FateSavedData data, int optionCount) {
        if (optionCount <= 0) return 0;
        int[] counts = new int[optionCount];
        for (Integer v : data.getVotes().values()) {
            if (v != null && v >= 0 && v < optionCount) {
                counts[v]++;
            }
        }
        int max = 0;
        for (int c : counts) max = Math.max(max, c);
        if (max == 0) {
            return RANDOM.nextInt(optionCount);
        }
        List<Integer> winners = new ArrayList<>();
        for (int i = 0; i < optionCount; i++) {
            if (counts[i] == max) winners.add(i);
        }
        return winners.get(RANDOM.nextInt(winners.size()));
    }

    private static void scheduleNext(ServerLevel level, FateSavedData data) {
        int base = data.getFateMode().getIntervalSeconds();
        // randomize +/- 20%
        int variance = Math.max(5, base / 5);
        int seconds = base - variance + RANDOM.nextInt(variance * 2 + 1);
        data.setTicksUntilNextChoice(Math.max(20 * 15, seconds * 20));
    }

    private static void tickDelayedEvents(ServerLevel level, FateSavedData data) {
        if (data.getDelayedEvents().isEmpty()) return;
        List<FateSavedData.DelayedEvent> due = new ArrayList<>();
        for (FateSavedData.DelayedEvent e : new ArrayList<>(data.getDelayedEvents())) {
            e.ticksRemaining -= 1;
            if (e.ticksRemaining <= 0) {
                due.add(e);
            }
        }
        if (!due.isEmpty()) {
            data.removeDelayedEvents(due);
            for (FateSavedData.DelayedEvent e : due) {
                runDelayedEvent(level, data, e.id);
            }
            data.setDirty();
        } else {
            // save occasionally? setDirty is cheap; but we don't want to spam. 
            // We'll mark dirty every 20 seconds to persist countdown.
            if (level.getGameTime() % 20 == 0) {
                data.setDirty();
            }
        }
    }

    private static void runDelayedEvent(ServerLevel level, FateSavedData data, String id) {
        MinecraftServer server = level.getServer();
        List<ServerPlayer> players = new ArrayList<>(server.getPlayerList().getPlayers());
        if (id.equals("contract_debt")) {
            Component msg = Component.literal("§4§l[Судьба] §cКоллектор пришёл за долгом по контракту!");
            for (ServerPlayer p : players) {
                p.displayClientMessage(msg, false);
                p.playNotifySound(net.minecraft.sounds.SoundEvents.WITHER_SPAWN, net.minecraft.sounds.SoundSource.MASTER, 0.5f, 1.2f);
            }
            // spawn a small wave
            ChoiceContext ctx = new ChoiceContext(server, level, players, data, RANDOM);
            // manually spawn some mobs
            for (ServerPlayer p : players) {
                for (int i = 0; i < 3; i++) {
                    var zombie = net.minecraft.world.entity.EntityType.ZOMBIE.create(level);
                    if (zombie != null) {
                        var pos = level.getHeightmapPos(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, p.blockPosition().offset(RANDOM.nextInt(6) - 3, 0, RANDOM.nextInt(6) - 3));
                        zombie.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, RANDOM.nextFloat() * 360f, 0);
                        zombie.setCustomName(Component.literal("Коллектор"));
                        level.addFreshEntity(zombie);
                    }
                }
            }
            for (ServerPlayer p : players) {
                p.displayClientMessage(Component.literal("§7Долг возвращён. Надеюсь, оно того стоило..."), false);
            }
            return;
        }

        FateCraft.LOGGER.info("Unknown delayed event: {}", id);
    }

    public static void reset(ServerLevel level) {
        FateSavedData data = FateSavedData.get(level);
        data.resetRuntimeState();
        NetworkHandler.sendToAll(new S2CCloseChoicePacket("§d[FateCraft] §fСостояние сброшено."));
        NetworkHandler.sendToAll(new S2CSyncFatePacket(data.getFateMode(), data.getPlayMode(), data.isConfigured()));
    }

    public static String getStatus(ServerLevel level) {
        FateSavedData data = FateSavedData.get(level);
        StringBuilder sb = new StringBuilder();
        sb.append("Режим: ").append(data.getFateMode().getId()).append(" / ").append(data.getPlayMode().getId()).append("\n");
        sb.append("Интеграции: ").append(com.fatecraft.compat.ModIntegrations.summary()).append("\n");
        sb.append("Настроен: ").append(data.isConfigured()).append("\n");
        sb.append("До следующего выбора: ").append(Math.max(0, data.getTicksUntilNextChoice() / 20)).append(" сек.\n");
        sb.append("Активный выбор: ").append(data.isChoiceActive()).append("\n");
        if (data.isChoiceActive()) {
            sb.append("  Событие: ").append(data.getActiveEventId()).append("\n");
            sb.append("  Тип: ").append(data.getActiveScope().name()).append("\n");
            sb.append("  Осталось: ").append(Math.max(0, data.getVoteTicksRemaining() / 20)).append(" сек.\n");
            sb.append("  Голосов: ").append(data.getVotes().size()).append("\n");
            sb.append("  Решено игроков: ").append(data.getResolvedPlayers().size()).append("\n");
        }
        sb.append("Отложенных событий: ").append(data.getDelayedEvents().size()).append("\n");
        sb.append("История (последние 5):\n");
        List<String> hist = data.getHistory();
        int start = Math.max(0, hist.size() - 5);
        for (int i = start; i < hist.size(); i++) {
            sb.append("  - ").append(hist.get(i)).append("\n");
        }
        return sb.toString();
    }

    private static String getLastEventId(FateSavedData data) {
        // crude: look at last history entry, not perfect but avoids immediate repeat if we stored event id.
        // We don't store event id separately; skip this heuristic for now.
        return null;
    }

    private static List<ClientFateState.ClientChoiceOption> buildClientOptions(ChoiceEvent event, List<String> optionIds) {
        List<ClientFateState.ClientChoiceOption> out = new ArrayList<>();
        for (String optId : optionIds) {
            ChoiceOption found = null;
            for (ChoiceOption o : event.getOptions()) {
                if (o.getId().equals(optId)) { found = o; break; }
            }
            if (found != null) {
                out.add(new ClientFateState.ClientChoiceOption(found.getId(), found.getTitle(), found.getDescription(), found.getRarity().getId(), found.getRarity().getColor()));
            } else {
                out.add(new ClientFateState.ClientChoiceOption(optId, optId, "", "common", 0xAAAAAA));
            }
        }
        return out;
    }
}
