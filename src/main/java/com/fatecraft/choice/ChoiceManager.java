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
    // Per-player option lists for PERSONAL coop events when different options are enabled.
    private static final Map<UUID, List<String>> PERSONAL_OPTIONS = new HashMap<>();
    // Recent event IDs to reduce repeats (especially noticeable in solo).
    private static final java.util.Deque<String> RECENT_EVENTS = new java.util.ArrayDeque<>();
    private static final int RECENT_EVENTS_LIMIT = 25;

    private ChoiceManager() {}

    public static void onPlayerLoggedIn(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        FateSavedData data = FateSavedData.get(level);
        NetworkHandler.sendToPlayer(player, new S2CSyncFatePacket(data.getFateMode(), data.getPlayMode(), data.isConfigured()));
        com.fatecraft.compat.ModIntegrations.announceIntegrations(player);
        com.fatecraft.donkey.DonkeyCurseManager.syncToPlayer(player);
        com.fatecraft.state.PlayerStateManager.syncToPlayer(player);

        if (!data.isConfigured()) {
            // Ask the first/op player to configure.
            if (player.hasPermissions(2) || (level.getServer() != null && level.getServer().isSingleplayerOwner(player.getGameProfile()))) {
                NetworkHandler.sendToPlayer(player, new S2COpenModeSelectPacket());
            } else {
                player.displayClientMessage(Component.literal("§d[WTFate] §fМир ещё не настроен. Попросите оператора выбрать режим."), false);
            }
            return;
        }

        // If a choice is active, show it to the joining player (if they haven't resolved personal choice).
        if (data.isChoiceActive()) {
            if (data.getActiveScope() == ChoiceScope.PERSONAL && data.getPlayMode() == PlayMode.COOP && data.isResolved(player.getUUID())) {
                return;
            }
            ChoiceEvent event = ChoiceRegistry.getById(data.getActiveEventId());
            if (event != null) {
                List<String> optionIds = data.getActiveOptionIds();
                if (data.getActiveScope() == ChoiceScope.PERSONAL && data.getPlayMode() == PlayMode.COOP) {
                    optionIds = PERSONAL_OPTIONS.get(player.getUUID());
                    if (optionIds == null) {
                        // Late joiner or after restart: give a fresh subset if per-player mode, else global.
                        if (FateConfig.DIFFERENT_OPTIONS_PER_PLAYER.get() && event.getOptions().size() > 2) {
                            optionIds = pickOptionSubset(event, 2 + RANDOM.nextInt(Math.min(2, Math.max(1, event.getOptions().size() - 1))));
                        } else {
                            optionIds = data.getActiveOptionIds();
                        }
                        PERSONAL_OPTIONS.put(player.getUUID(), optionIds);
                    }
                }
                List<ClientFateState.ClientChoiceOption> opts = buildClientOptions(event, optionIds);
                int seconds = Math.max(1, data.getVoteTicksRemaining() / 20);
                String desc = event.getDescription();
                if (data.getPlayMode() == PlayMode.COOP) {
                    desc = (data.getActiveScope() == ChoiceScope.PERSONAL ? "[Личный выбор] " : "[Общее голосование] ") + desc;
                }
                NetworkHandler.sendToPlayer(player, new S2CShowChoicePacket(event.getId(), event.getTitle(), desc, seconds, opts));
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

        Component msg = Component.literal("§d[WTFate] §fРежим выбран: §e" + fateMode.getDisplayName().getString() + "§f / §e" + playMode.getDisplayName().getString());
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
            if (remaining > 0 && remaining % 20 == 0) {
                broadcastTimer(level, data, remaining / 20, true);
            }
            if (remaining <= 0) {
                resolveActiveChoice(level, null);
            }
            return;
        }

        int ticks = data.getTicksUntilNextChoice() - 1;
        data.setTicksUntilNextChoice(ticks);
        if (ticks > 0 && ticks % 20 == 0) {
            broadcastTimer(level, data, ticks / 20, false);
        }
        if (ticks <= 0) {
            triggerChoice(level, null);
        }
    }

    public static boolean triggerChoice(ServerLevel level, @Nullable ServerPlayer source) {
        FateSavedData data = FateSavedData.get(level);
        if (!data.isConfigured()) {
            if (source != null) {
                source.displayClientMessage(Component.literal("§c[WTFate] Сначала выберите режим: /fatecraft mode <classic|adventure|chaos> <solo|coop>"), false);
            }
            return false;
        }
        if (data.isChoiceActive()) {
            if (source != null) {
                source.displayClientMessage(Component.literal("§c[WTFate] Выбор уже активен."), false);
            }
            return false;
        }

        int gameMinutes = (int) (level.getGameTime() / (20 * 60));
        List<ChoiceEvent> eligible = new ArrayList<>(ChoiceRegistry.getEligible(data.getFateMode(), gameMinutes));
        eligible.removeIf(e -> !isEventAllowed(e));

        // avoid repeating recent events (big window to reduce "same choices" feeling)
        List<ChoiceEvent> filtered = new ArrayList<>();
        for (ChoiceEvent e : eligible) {
            if (!RECENT_EVENTS.contains(e.getId())) filtered.add(e);
        }
        if (filtered.size() >= 3) {
            eligible = filtered;
        } else if (!filtered.isEmpty()) {
            // small pool: allow some recent but still avoid the very last one
            String last = getLastEventId(data);
            List<ChoiceEvent> soft = new ArrayList<>();
            for (ChoiceEvent e : eligible) {
                if (last == null || !e.getId().equals(last)) soft.add(e);
            }
            if (!soft.isEmpty()) eligible = soft;
        }
        if (eligible.isEmpty()) {
            eligible = new ArrayList<>(ChoiceRegistry.getEligible(data.getFateMode(), gameMinutes));
            eligible.removeIf(e -> !isEventAllowed(e));
        }
        if (eligible.isEmpty()) {
            if (source != null) {
                source.displayClientMessage(Component.literal("§c[WTFate] Нет доступных выборов (проверь config)."), false);
            }
            return false;
        }

        ChoiceEvent event = pickWeightedEvent(eligible, data);
        data.setLastEventId(event.getId());
        rememberRecent(event.getId());
        List<String> optionIds = new ArrayList<>();
        for (ChoiceOption opt : event.getOptions()) {
            optionIds.add(opt.getId());
        }

        ChoiceScope scope = event.getScope();
        // In solo, global/personal doesn't change much; keep it simple.
        // In coop, PERSONAL means each player gets their own result.
        int voteTicks = FateConfig.VOTE_DURATION_SECONDS.get() * 20;
        PERSONAL_OPTIONS.clear();
        data.startChoice(event.getId(), optionIds, voteTicks, scope);

        boolean perPlayerDifferent = data.getPlayMode() == PlayMode.COOP
                && scope == ChoiceScope.PERSONAL
                && FateConfig.DIFFERENT_OPTIONS_PER_PLAYER.get()
                && event.getOptions().size() > 2;

        String shownTitle = event.getTitle();
        String shownDesc = event.getDescription();
        if (data.getPlayMode() == PlayMode.COOP) {
            if (scope == ChoiceScope.PERSONAL) {
                shownDesc = "[Личный выбор] " + shownDesc + (perPlayerDifferent ? " (у каждого свой набор вариантов)" : "");
            } else {
                shownDesc = "[Общее голосование] " + shownDesc;
            }
        }

        for (ServerPlayer p : level.getServer().getPlayerList().getPlayers()) {
            List<String> playerOptionIds = optionIds;
            if (perPlayerDifferent) {
                playerOptionIds = pickOptionSubset(event, 2 + RANDOM.nextInt(Math.min(2, Math.max(1, event.getOptions().size() - 1)))); // 2-3 options
                PERSONAL_OPTIONS.put(p.getUUID(), playerOptionIds);
            }
            List<ClientFateState.ClientChoiceOption> clientOptions = buildClientOptions(event, playerOptionIds);
            S2CShowChoicePacket packet = new S2CShowChoicePacket(event.getId(), shownTitle, shownDesc, FateConfig.VOTE_DURATION_SECONDS.get(), clientOptions);
            NetworkHandler.sendToPlayer(p, packet);
        }

        if (FateConfig.ANNOUNCE_IN_CHAT.get()) {
            String scopeLabel = (data.getPlayMode() == PlayMode.COOP && scope == ChoiceScope.PERSONAL)
                    ? " §b[личный выбор]"
                    : (data.getPlayMode() == PlayMode.COOP ? " §6[общее голосование]" : "");
            boolean legendary = event.getCategory() == ChoiceCategory.LEGENDARY || event.getCategory() == ChoiceCategory.MEGA;
            Component announce = Component.literal((legendary ? "§6§l[!!! ЛЕГЕНДАРНАЯ СУДЬБА !!!] §e" : "§5§l[Судьба] §d") + event.getTitle() + " §7— " + event.getDescription() + scopeLabel);
            for (ServerPlayer p : level.getServer().getPlayerList().getPlayers()) {
                p.displayClientMessage(announce, false);
                if (legendary) {
                    p.playNotifySound(net.minecraft.sounds.SoundEvents.ENDER_DRAGON_GROWL, net.minecraft.sounds.SoundSource.MASTER, 0.6f, 1.2f);
                    p.playNotifySound(net.minecraft.sounds.SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, net.minecraft.sounds.SoundSource.MASTER, 0.7f, 1.0f);
                    p.displayClientMessage(Component.literal("§6§k!!§r §e§lСУДЬБА РЕШАЕТ ВСЁ §6§k!!"), true);
                    sendTitle(p, "§6§lЛЕГЕНДАРНОЕ СОБЫТИЕ", "§e" + event.getTitle());
                } else {
                    p.playNotifySound(net.minecraft.sounds.SoundEvents.NOTE_BLOCK_BELL.value(), net.minecraft.sounds.SoundSource.MASTER, 0.9f, 0.8f);
                    p.playNotifySound(net.minecraft.sounds.SoundEvents.UI_BUTTON_CLICK.value(), net.minecraft.sounds.SoundSource.MASTER, 0.4f, 1.4f);
                }
            }
        }

        FateCraft.LOGGER.info("Triggered choice event: {} (scope={}, perPlayerDifferent={})", event.getId(), scope, perPlayerDifferent);
        return true;
    }

    public static void submitVote(ServerLevel level, ServerPlayer player, int optionIndex) {
        FateSavedData data = FateSavedData.get(level);
        if (!data.isChoiceActive()) return;
        List<String> optionIdsForPlayer = PERSONAL_OPTIONS.getOrDefault(player.getUUID(), data.getActiveOptionIds());
        if (optionIndex < 0 || optionIndex >= optionIdsForPlayer.size()) return;

        if (data.getActiveScope() == ChoiceScope.PERSONAL && data.getPlayMode() == PlayMode.COOP) {
            if (data.isResolved(player.getUUID())) {
                player.displayClientMessage(Component.literal("§d[WTFate] §7Ты уже сделал свой выбор."), false);
                return;
            }
            data.recordVote(player.getUUID(), optionIndex);
            String chosenTitle = applyOptionToPlayer(level, data, player, optionIndex);
            data.markResolved(player.getUUID());
            String msg = (chosenTitle != null)
                    ? "§d[WTFate] §fТвой личный выбор применён: §e" + chosenTitle
                    : "§d[WTFate] §fТвой личный выбор принят: вариант §e" + (optionIndex + 1);
            NetworkHandler.sendToPlayer(player, new S2CCloseChoicePacket(msg));
            player.playNotifySound(net.minecraft.sounds.SoundEvents.NOTE_BLOCK_CHIME.value(), net.minecraft.sounds.SoundSource.MASTER, 0.8f, 1.2f);

            // If everyone online resolved, close the event.
            if (allOnlineResolved(level, data)) {
                finalizePersonalChoice(level, data);
            }
            return;
        }

        // GLOBAL (or SOLO)
        data.recordVote(player.getUUID(), optionIndex);
        player.displayClientMessage(Component.literal("§d[WTFate] §fГолос принят: вариант §e" + (optionIndex + 1)), false);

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
            Component progress = Component.literal("§d[WTFate] §fГолосов: §e" + data.getVotes().size() + "§f/§e" + online);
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
                List<String> playerOpts = PERSONAL_OPTIONS.getOrDefault(p.getUUID(), data.getActiveOptionIds());
                int pick = RANDOM.nextInt(Math.max(1, playerOpts.size()));
                data.recordVote(p.getUUID(), pick);
                String title = applyOptionToPlayer(level, data, p, pick);
                data.markResolved(p.getUUID());
                String what = title != null ? ("§e" + title) : ("вариант §e" + (pick + 1));
                NetworkHandler.sendToPlayer(p, new S2CCloseChoicePacket("§d[WTFate] §7Время вышло — судьба выбрала за тебя: " + what));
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
            NetworkHandler.sendToAll(new S2CCloseChoicePacket("§c[WTFate] Выбор отменён (событие не найдено)."));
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
            resultMessage = "§c[WTFate] Не удалось применить выбор.";
        }

        data.clearChoice();
        scheduleNext(level, data);

        NetworkHandler.sendToAll(new S2CCloseChoicePacket(resultMessage));
        for (ServerPlayer p : level.getServer().getPlayerList().getPlayers()) {
            p.playNotifySound(net.minecraft.sounds.SoundEvents.NOTE_BLOCK_PLING.value(), net.minecraft.sounds.SoundSource.MASTER, 0.7f, 1.1f);
        }
    }

    private static String applyOptionToPlayer(ServerLevel level, FateSavedData data, ServerPlayer player, int optionIndex) {
        ChoiceEvent event = ChoiceRegistry.getById(data.getActiveEventId());
        List<String> optionIds = new ArrayList<>(PERSONAL_OPTIONS.getOrDefault(player.getUUID(), data.getActiveOptionIds()));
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
        ChoiceEvent event = ChoiceRegistry.getById(data.getActiveEventId());
        String title = event != null ? event.getTitle() : data.getActiveEventId();
        List<String> optionIds = data.getActiveOptionIds();
        Map<String, Integer> counts = new LinkedHashMap<>();
        for (Map.Entry<UUID, Integer> vote : data.getVotes().entrySet()) {
            Integer idx = vote.getValue();
            if (idx == null) continue;
            List<String> playerOpts = PERSONAL_OPTIONS.getOrDefault(vote.getKey(), optionIds);
            if (idx < 0 || idx >= playerOpts.size()) continue;
            String id = playerOpts.get(idx);
            ChoiceOption opt = event != null ? findOption(event, id, idx) : null;
            String name = opt != null ? opt.getTitle() : id;
            counts.put(name, counts.getOrDefault(name, 0) + 1);
        }
        StringBuilder sb = new StringBuilder();
        for (Map.Entry<String, Integer> en : counts.entrySet()) {
            if (sb.length() > 0) sb.append(" §7| ");
            sb.append("§f").append(en.getKey()).append(" §7(").append(en.getValue()).append("§7)");
        }
        data.addHistory("[" + data.getFateMode().getId() + "/personal] " + title + " -> personal picks");
        PERSONAL_OPTIONS.clear();
        data.clearChoice();
        scheduleNext(level, data);
        NetworkHandler.sendToAll(new S2CCloseChoicePacket("§5§l[Судьба] §fЛичные выборы завершены: §e" + title + (sb.length() > 0 ? " §7(" + sb + "§7)" : "")));
        for (ServerPlayer p : level.getServer().getPlayerList().getPlayers()) {
            p.playNotifySound(net.minecraft.sounds.SoundEvents.NOTE_BLOCK_PLING.value(), net.minecraft.sounds.SoundSource.MASTER, 0.7f, 1.0f);
        }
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

    private static void broadcastTimer(ServerLevel level, FateSavedData data, int secondsLeft, boolean activeChoice) {
        String time = formatTime(secondsLeft);
        String msg;
        if (activeChoice) {
            String kind = (data.getActiveScope() == ChoiceScope.PERSONAL && data.getPlayMode() == PlayMode.COOP) ? "личный выбор" : "голосование";
            msg = "§5[WTFate] §d" + kind + " §fзакончится через: §e" + time;
        } else {
            msg = "§5[WTFate] §fСледующий выбор через: §e" + time;
        }
        Component c = Component.literal(msg);
        for (ServerPlayer p : level.getServer().getPlayerList().getPlayers()) {
            p.displayClientMessage(c, true); // action bar
        }
    }

    private static String formatTime(int totalSeconds) {
        int m = Math.max(0, totalSeconds) / 60;
        int s = Math.max(0, totalSeconds) % 60;
        return String.format("%d:%02d", m, s);
    }

    private static void scheduleNext(ServerLevel level, FateSavedData data) {
        // Burst mode: rapid-fire choices ("10 choices in a row" etc.)
        if (data.getBurstChoicesRemaining() > 0) {
            data.consumeBurstChoice();
            int interval = Math.max(20 * 5, data.getBurstIntervalTicks());
            data.setTicksUntilNextChoice(interval);
            if (data.getBurstChoicesRemaining() > 0) {
                broadcast(level, "§d[WTFate] §fШторм судьбы продолжается! Осталось быстрых выборов: §e" + data.getBurstChoicesRemaining());
                for (ServerPlayer p : level.getServer().getPlayerList().getPlayers()) {
                    p.playNotifySound(net.minecraft.sounds.SoundEvents.NOTE_BLOCK_HAT.value(), net.minecraft.sounds.SoundSource.MASTER, 0.6f, 1.5f);
                }
            } else {
                broadcast(level, "§d[WTFate] §fШторм судьбы закончился. Передохните... ненадолго.");
                for (ServerPlayer p : level.getServer().getPlayerList().getPlayers()) {
                    p.playNotifySound(net.minecraft.sounds.SoundEvents.EXPERIENCE_ORB_PICKUP, net.minecraft.sounds.SoundSource.MASTER, 0.7f, 0.8f);
                }
            }
            return;
        }

        int baseSeconds = data.getFateMode().getIntervalSeconds();
        int seconds = baseSeconds;
        if (FateConfig.RANDOMIZE_INTERVALS.get()) {
            // Randomize between 50% and 150% of base, floor 20s.
            int min = Math.max(20, (int) (baseSeconds * 0.5));
            int max = Math.max(min + 5, (int) (baseSeconds * 1.5));
            seconds = min + RANDOM.nextInt(max - min + 1);
        }
        data.setTicksUntilNextChoice(Math.max(20, seconds) * 20);
    }

    public static void startBurst(ServerLevel level, int count, int intervalSeconds) {
        FateSavedData data = FateSavedData.get(level);
        data.startBurst(count, intervalSeconds);
        broadcast(level, "§5§l[WTFate] §d§lШТОРМ СУДЬБЫ! §fСледующие §e" + count + " §fвыборов будут подряд (каждые ~" + intervalSeconds + " сек).");
        for (ServerPlayer p : level.getServer().getPlayerList().getPlayers()) {
            p.playNotifySound(net.minecraft.sounds.SoundEvents.RAID_HORN.value(), net.minecraft.sounds.SoundSource.MASTER, 0.8f, 1.0f);
            p.playNotifySound(net.minecraft.sounds.SoundEvents.WITHER_SPAWN, net.minecraft.sounds.SoundSource.MASTER, 0.25f, 1.5f);
            sendTitle(p, "§d§lШТОРМ СУДЬБЫ", "§f" + count + " выборов подряд!");
        }
    }

    private static void broadcast(ServerLevel level, String msg) {
        Component c = Component.literal(msg);
        for (ServerPlayer p : level.getServer().getPlayerList().getPlayers()) {
            p.displayClientMessage(c, false);
        }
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
        if (players.isEmpty()) return;

        switch (id) {
            case "contract_debt" -> {
                Component msg = Component.literal("§4§l[Судьба] §cКоллектор пришёл за долгом по контракту!");
                for (ServerPlayer p : players) {
                    p.displayClientMessage(msg, false);
                    p.playNotifySound(net.minecraft.sounds.SoundEvents.WITHER_SPAWN, net.minecraft.sounds.SoundSource.MASTER, 0.5f, 1.2f);
                }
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
                broadcast(level, "§7Долг возвращён. Надеюсь, оно того стоило...");
            }
            case "chicken_revenge" -> {
                broadcast(level, "§e[Судьба] §fКуриная месть настала. Они помнят всё.");
                for (ServerPlayer p : players) {
                    for (int i = 0; i < 8; i++) {
                        var chicken = net.minecraft.world.entity.EntityType.CHICKEN.create(level);
                        if (chicken != null) {
                            var pos = level.getHeightmapPos(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, p.blockPosition().offset(RANDOM.nextInt(6) - 3, 0, RANDOM.nextInt(6) - 3));
                            chicken.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, RANDOM.nextFloat() * 360f, 0);
                            chicken.setCustomName(Component.literal("Мститель"));
                            level.addFreshEntity(chicken);
                        }
                    }
                    p.playNotifySound(net.minecraft.sounds.SoundEvents.CHICKEN_HURT, net.minecraft.sounds.SoundSource.MASTER, 1.0f, 0.8f);
                }
            }
            case "lucky_rain" -> {
                broadcast(level, "§a[Судьба] §fОтложенная награда! С неба падает лут.");
                for (ServerPlayer p : players) {
                    level.addFreshEntity(new net.minecraft.world.entity.item.ItemEntity(level, p.getX(), p.getY() + 10, p.getZ(), new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.DIAMOND, 1)));
                    level.addFreshEntity(new net.minecraft.world.entity.item.ItemEntity(level, p.getX() + 0.5, p.getY() + 11, p.getZ(), new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.GOLDEN_APPLE, 1)));
                    p.giveExperiencePoints(80);
                    p.playNotifySound(net.minecraft.sounds.SoundEvents.PLAYER_LEVELUP, net.minecraft.sounds.SoundSource.MASTER, 0.8f, 1.2f);
                }
            }
            case "meteor_echo" -> {
                broadcast(level, "§c[Судьба] §fЭхо метеорита! Последний удар.");
                for (ServerPlayer p : players) {
                    var tnt = net.minecraft.world.entity.EntityType.TNT.create(level);
                    if (tnt != null) {
                        tnt.moveTo(p.getX() + (RANDOM.nextInt(5) - 2), p.getY() + 12, p.getZ() + (RANDOM.nextInt(5) - 2));
                        tnt.setFuse(60);
                        level.addFreshEntity(tnt);
                    }
                    p.playNotifySound(net.minecraft.sounds.SoundEvents.TNT_PRIMED, net.minecraft.sounds.SoundSource.MASTER, 0.8f, 1.0f);
                }
            }
            case "second_wave" -> {
                broadcast(level, "§c[Судьба] §fВторая волна! Ты думал, это всё?");
                for (ServerPlayer p : players) {
                    for (int i = 0; i < 2; i++) {
                        var mob = net.minecraft.world.entity.EntityType.HUSK.create(level);
                        if (mob != null) {
                            var pos = level.getHeightmapPos(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, p.blockPosition().offset(RANDOM.nextInt(8) - 4, 0, RANDOM.nextInt(8) - 4));
                            mob.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, RANDOM.nextFloat() * 360f, 0);
                            mob.setCustomName(Component.literal("Вторая волна"));
                            level.addFreshEntity(mob);
                        }
                    }
                    p.playNotifySound(net.minecraft.sounds.SoundEvents.GOAT_HORN_SOUND_VARIANTS.get(2).value(), net.minecraft.sounds.SoundSource.MASTER, 0.7f, 1.0f);
                }
            }
            case "curse_echo" -> {
                broadcast(level, "§5[Судьба] §fПроклятое эхо возвращается...");
                for (ServerPlayer p : players) {
                    p.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.DARKNESS, 20 * 10, 0));
                    p.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.MOVEMENT_SLOWDOWN, 20 * 15, 0));
                    p.playNotifySound(net.minecraft.sounds.SoundEvents.AMBIENT_CAVE.value(), net.minecraft.sounds.SoundSource.MASTER, 0.8f, 0.7f);
                }
            }
            case "blessing_echo" -> {
                broadcast(level, "§a[Судьба] §fЭхо благословения! Судьба не забыла.");
                for (ServerPlayer p : players) {
                    p.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.REGENERATION, 20 * 10, 1));
                    p.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.ABSORPTION, 20 * 60, 1));
                    p.playNotifySound(net.minecraft.sounds.SoundEvents.PLAYER_LEVELUP, net.minecraft.sounds.SoundSource.MASTER, 0.7f, 1.4f);
                }
            }
            case "random_chaos_echo" -> {
                broadcast(level, "§d[Судьба] §fЦепочка судьбы сработала: случайное эхо!");
                for (ServerPlayer p : players) {
                    int roll = RANDOM.nextInt(4);
                    switch (roll) {
                        case 0 -> {
                            p.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.LEVITATION, 20 * 4, 0));
                            p.displayClientMessage(Component.literal("§dЭхо: подлёт!"), false);
                        }
                        case 1 -> {
                            p.getInventory().add(new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.COOKED_BEEF, 4));
                            p.displayClientMessage(Component.literal("§dЭхо: еда!"), false);
                        }
                        case 2 -> {
                            var slime = net.minecraft.world.entity.EntityType.SLIME.create(level);
                            if (slime != null) {
                                slime.moveTo(p.getX(), p.getY() + 1, p.getZ(), 0, 0);
                                slime.setSize(2, true);
                                level.addFreshEntity(slime);
                            }
                            p.displayClientMessage(Component.literal("§dЭхо: слизень!"), false);
                        }
                        default -> {
                            p.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.MOVEMENT_SPEED, 20 * 30, 2));
                            p.displayClientMessage(Component.literal("§dЭхо: СКОРОСТЬ!"), false);
                        }
                    }
                }
            }
            default -> FateCraft.LOGGER.info("Unknown delayed event: {}", id);
        }
        data.addHistory("[цепочка] " + id);
    }

    public static void reset(ServerLevel level) {
        FateSavedData data = FateSavedData.get(level);
        data.resetRuntimeState();
        RECENT_EVENTS.clear();
        PERSONAL_OPTIONS.clear();
        for (ServerPlayer p : level.getServer().getPlayerList().getPlayers()) {
            try {
                com.fatecraft.state.PermanentEffectManager.clearAll(level, p);
            } catch (Throwable ignored) {}
        }
        NetworkHandler.sendToAll(new S2CCloseChoicePacket("§d[WTFate] §fСостояние сброшено."));
        NetworkHandler.sendToAll(new S2CSyncFatePacket(data.getFateMode(), data.getPlayMode(), data.isConfigured()));
    }

    public static String getStatus(ServerLevel level) {
        FateSavedData data = FateSavedData.get(level);
        StringBuilder sb = new StringBuilder();
        sb.append("Режим: ").append(data.getFateMode().getId()).append(" / ").append(data.getPlayMode().getId()).append("\n");
        sb.append("Интеграции: ").append(com.fatecraft.compat.ModIntegrations.summary()).append("\n");
        sb.append("Настроен: ").append(data.isConfigured()).append("\n");
        sb.append("До следующего выбора: ").append(Math.max(0, data.getTicksUntilNextChoice() / 20)).append(" сек.\n");
        if (data.getBurstChoicesRemaining() > 0) {
            sb.append("ШТОРМ СУДЬБЫ: осталось ").append(data.getBurstChoicesRemaining()).append(" быстрых выборов.\n");
        }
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

    private static void sendTitle(ServerPlayer player, String title, String subtitle) {
        try {
            player.connection.send(new net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket(8, 50, 12));
            player.connection.send(new net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket(Component.literal(title)));
            player.connection.send(new net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket(Component.literal(subtitle)));
        } catch (Exception ignored) {
        }
    }

    private static boolean isEventAllowed(ChoiceEvent event) {
        if (event == null) return false;
        if (FateConfig.STREAMER_SAFE_MODE.get()) {
            // Conservative defaults in streamer-safe mode.
            if (event.getCategory() == ChoiceCategory.MEGA) return false;
        }
        String id = event.getId().toLowerCase(Locale.ROOT);
        ChoiceCategory cat = event.getCategory();
        if (!FateConfig.ENABLE_MEGA_EVENTS.get() && cat == ChoiceCategory.MEGA) return false;
        if (!FateConfig.ENABLE_CHAIN_EVENTS.get() && (id.contains("chain") || id.contains("contract") || id.contains("debt") || id.contains("curse"))) return false;
        if (!FateConfig.ENABLE_LOOT_EVENTS.get() && (cat == ChoiceCategory.INVENTORY || id.contains("loot") || id.contains("reward") || id.contains("gift"))) return false;
        if (!FateConfig.ENABLE_GENDER_EVENTS.get() && (id.contains("gender") || id.contains("wildfire"))) return false;
        if (!FateConfig.ENABLE_TACZ_EVENTS.get() && id.contains("tacz")) return false;
        if (!FateConfig.ENABLE_LRTACTICAL_EVENTS.get() && id.startsWith("lrtac")) return false;
        if (!FateConfig.ENABLE_PLASMO_EVENTS.get() && (id.contains("plasm") || id.contains("voice"))) return false;
        if (!FateConfig.ENABLE_UPGRADER_EVENTS.get() && id.contains("upgrader")) return false;
        if (!FateConfig.ENABLE_DESTRUCTIVE_EVENTS.get() && (id.contains("tnt") || id.contains("explode") || id.contains("grief") || id.contains("fire") || id.contains("lava") || id.contains("anvil_rain"))) return false;
        if (!FateConfig.ENABLE_DEADLY_EVENTS.get() && (id.contains("wither") || id.contains("void") || id.contains("death") || id.contains("hardcore"))) return false;
        return true;
    }

    private static ChoiceEvent pickWeightedEvent(List<ChoiceEvent> eligible, FateSavedData data) {
        if (data.getPlayMode() != PlayMode.COOP) {
            return eligible.get(RANDOM.nextInt(eligible.size()));
        }
        int weight = FateConfig.PERSONAL_CHOICE_WEIGHT.get();
        if (weight <= 0 || weight >= 100) {
            if (weight >= 100) {
                List<ChoiceEvent> personal = new ArrayList<>();
                for (ChoiceEvent e : eligible) if (e.getScope() == ChoiceScope.PERSONAL) personal.add(e);
                if (!personal.isEmpty()) return personal.get(RANDOM.nextInt(personal.size()));
            }
            return eligible.get(RANDOM.nextInt(eligible.size()));
        }
        boolean wantPersonal = RANDOM.nextInt(100) < weight;
        List<ChoiceEvent> preferred = new ArrayList<>();
        List<ChoiceEvent> other = new ArrayList<>();
        for (ChoiceEvent e : eligible) {
            boolean isPersonal = e.getScope() == ChoiceScope.PERSONAL;
            if (isPersonal == wantPersonal) preferred.add(e); else other.add(e);
        }
        List<ChoiceEvent> pool = !preferred.isEmpty() ? preferred : other;
        return pool.get(RANDOM.nextInt(pool.size()));
    }

    private static List<String> pickOptionSubset(ChoiceEvent event, int count) {
        List<String> all = new ArrayList<>();
        for (ChoiceOption o : event.getOptions()) all.add(o.getId());
        Collections.shuffle(all, RANDOM);
        if (count >= all.size()) return all;
        return new ArrayList<>(all.subList(0, Math.max(2, count)));
    }

    private static String getLastEventId(FateSavedData data) {
        String id = data.getLastEventId();
        return (id == null || id.isBlank()) ? null : id;
    }

    private static void rememberRecent(String id) {
        if (id == null || id.isBlank()) return;
        RECENT_EVENTS.remove(id);
        RECENT_EVENTS.addLast(id);
        while (RECENT_EVENTS.size() > RECENT_EVENTS_LIMIT) {
            RECENT_EVENTS.pollFirst();
        }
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
