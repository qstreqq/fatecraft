package com.fatecraft.server;

import com.fatecraft.body.BodyModifierManager;
import com.fatecraft.choice.ChoiceManager;
import com.fatecraft.donkey.DonkeyCurseManager;
import com.fatecraft.state.GamblerManager;
import com.fatecraft.state.PlayerStateManager;
import com.fatecraft.state.SuperToolManager;
import com.fatecraft.voice.SpeechChallengeManager;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraftforge.event.ServerChatEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.AdvancementEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

import java.util.HashSet;
import java.util.Set;

public class FateEvents {
    private static final Set<String> FIRED_TRIGGERS = new HashSet<>();
    private static long lastProgressTriggerTick = 0;

    @SubscribeEvent
    public void onLevelTick(TickEvent.LevelTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        if (event.level.isClientSide()) return;
        if (!(event.level instanceof ServerLevel serverLevel)) return;
        if (serverLevel.dimension() != ServerLevel.OVERWORLD) return;

        ChoiceManager.tick(serverLevel);
        com.fatecraft.voice.SpeechChallengeManager.tick(serverLevel.getServer());
        com.fatecraft.donkey.DonkeyCurseManager.tick(serverLevel);
        BodyModifierManager.tick(serverLevel);
        PlayerStateManager.tick(serverLevel);
        GamblerManager.tick(serverLevel);
    }

    @SubscribeEvent
    public void onPlayerLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        ChoiceManager.onPlayerLoggedIn(player);
    }

    @SubscribeEvent
    public void onPlayerChangeDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        // Re-sync when changing dimensions so client has current state.
        ChoiceManager.onPlayerLoggedIn(player);

        // Progress trigger: entering Nether/End can provoke fate.
        ServerLevel level = player.serverLevel();
        ServerLevel overworld = level.getServer().overworld();
        FateSavedData data = FateSavedData.get(overworld);
        if (!data.isConfigured() || data.isChoiceActive()) return;
        String dim = event.getTo().location().toString();
        String key = "dim:" + dim;
        if (FIRED_TRIGGERS.add(key) && canFireProgress(overworld)) {
            lastProgressTriggerTick = overworld.getGameTime();
            broadcastProgress(level, "§5[WTFate] §dИзмерение §e" + dim + " §dразбудило судьбу...");
            ChoiceManager.triggerChoice(overworld, null);
        }
    }

    @SubscribeEvent
    public void onEntityInteract(PlayerInteractEvent.EntityInteract event) {
        if (event.getLevel().isClientSide()) return;
        if (!(event.getEntity() instanceof ServerPlayer rider)) return;
        if (!(event.getTarget() instanceof ServerPlayer target)) return;
        if (DonkeyCurseManager.tryMountCursedPlayer(rider, target)) {
            event.setCancellationResult(net.minecraft.world.InteractionResult.SUCCESS);
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public void onLivingDeath(LivingDeathEvent event) {
        if (event.getEntity().level().isClientSide()) return;
        // Player death trigger
        if (event.getEntity() instanceof ServerPlayer player) {
            ServerLevel level = player.serverLevel();
            ServerLevel overworld = level.getServer().overworld();
            FateSavedData data = FateSavedData.get(overworld);
            if (data.isConfigured() && !data.isChoiceActive() && canFireProgress(overworld)) {
                // 35% chance on death
                if (level.getRandom().nextFloat() < 0.35f) {
                    lastProgressTriggerTick = overworld.getGameTime();
                    broadcastProgress(level, "§c[WTFate] §fСмерть §e" + player.getGameProfile().getName() + " §fпривлекла внимание судьбы...");
                    ChoiceManager.triggerChoice(overworld, null);
                }
            }
            return;
        }
        // Boss kill trigger
        if (event.getEntity() instanceof EnderDragon || event.getEntity() instanceof WitherBoss) {
            if (!(event.getEntity().level() instanceof ServerLevel level)) return;
            ServerLevel overworld = level.getServer().overworld();
            FateSavedData data = FateSavedData.get(overworld);
            if (data.isConfigured() && !data.isChoiceActive() && canFireProgress(overworld)) {
                lastProgressTriggerTick = overworld.getGameTime();
                String boss = (event.getEntity() instanceof EnderDragon) ? "Эндер-дракон" : "Визер";
                broadcastProgress(level, "§6[WTFate] §d" + boss + " повержен! Судьба устраивает легендарный поворот...");
                ChoiceManager.triggerChoice(overworld, null);
            }
        }
    }

    @SubscribeEvent
    public void onAdvancement(AdvancementEvent.AdvancementEarnEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        ServerLevel level = player.serverLevel();
        ServerLevel overworld = level.getServer().overworld();
        FateSavedData data = FateSavedData.get(overworld);
        if (!data.isConfigured() || data.isChoiceActive() || !canFireProgress(overworld)) return;

        String id = event.getAdvancement().getId().toString();
        // only react to notable milestones
        String key = null;
        String msg = null;
        if (id.contains("story/mine_diamond")) { key = "adv:diamond"; msg = "§b[WTFate] §fПервый алмаз! Судьба это заметила..."; }
        else if (id.contains("story/enter_the_nether")) { key = "adv:nether"; msg = "§c[WTFate] §fНезер открыт. Судьба улыбается."; }
        else if (id.contains("story/enter_the_end")) { key = "adv:end"; msg = "§5[WTFate] §fЭнд близко. Судьба готовит финальный цирк."; }
        else if (id.contains("end/kill_dragon")) { key = "adv:dragon"; msg = "§d[WTFate] §fДракон повержен! Это точно изменит судьбу."; }
        else if (id.contains("nether/summon_wither")) { key = "adv:wither"; msg = "§8[WTFate] §fВизер призван. Было ли это мудро?"; }
        if (key == null) return;
        if (!FIRED_TRIGGERS.add(key)) return;

        lastProgressTriggerTick = overworld.getGameTime();
        broadcastProgress(level, msg);
        // don't always trigger instantly; 50% chance, otherwise just shorten timer
        if (level.getRandom().nextFloat() < 0.5f) {
            ChoiceManager.triggerChoice(overworld, null);
        } else {
            data.setTicksUntilNextChoice(Math.min(data.getTicksUntilNextChoice(), 20 * 20)); // at most 20s
        }
    }

    private static boolean canFireProgress(ServerLevel level) {
        return (level.getGameTime() - lastProgressTriggerTick) > 20 * 60; // 1 min cooldown
    }

    private static void broadcastProgress(ServerLevel level, String msg) {
        Component c = Component.literal(msg);
        for (ServerPlayer p : level.getServer().getPlayerList().getPlayers()) {
            p.displayClientMessage(c, false);
        }
    }

    @SubscribeEvent
    public void onServerStarted(ServerStartedEvent event) {
        try {
            SpeechChallengeManager.initBridgeIfNeeded();
            // Start async model download/load (non-blocking). Path is relative to server run dir.
            java.nio.file.Path configDir = java.nio.file.Path.of("config");
            SpeechChallengeManager.ensureModelLoadedAsync(configDir);
        } catch (Throwable t) {
            com.fatecraft.FateCraft.LOGGER.warn("[WTFate] Speech init failed: {}", t.toString());
        }
    }

    @SubscribeEvent
    public void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        if (event.player.level().isClientSide()) return;
        if (!(event.player instanceof ServerPlayer sp)) return;
        BodyModifierManager.onPlayerTick(sp);
        PlayerStateManager.onPlayerTick(sp);
    }

    @SubscribeEvent
    public void onBlockBreak(BlockEvent.BreakEvent event) {
        if (!(event.getPlayer() instanceof ServerPlayer player)) return;
        if (event.getLevel().isClientSide()) return;

        if (GamblerManager.isGambler(player)) {
            event.setCanceled(true);
            player.displayClientMessage(Component.literal("§c[WTFate] §fЛудоман-режим: ломать блоки нельзя. Только апгрейдер."), true);
            return;
        }

        if (SuperToolManager.isSuperPickaxe10x10(player.getMainHandItem())) {
            if (event.getLevel() instanceof ServerLevel level) {
                SuperToolManager.onSuperPickaxeBreak(level, player, event.getPos());
            }
        }
    }

    @SubscribeEvent
    public void onBlockPlace(BlockEvent.EntityPlaceEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        if (event.getLevel().isClientSide()) return;
        if (GamblerManager.isGambler(player)) {
            event.setCanceled(true);
            player.displayClientMessage(Component.literal("§c[WTFate] §fЛудоман-режим: ставить блоки нельзя."), true);
        }
    }

    @SubscribeEvent
    public void onBlockMultiPlace(BlockEvent.EntityMultiPlaceEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        if (event.getLevel().isClientSide()) return;
        if (GamblerManager.isGambler(player)) {
            event.setCanceled(true);
            player.displayClientMessage(Component.literal("§c[WTFate] §fЛудоман-режим: ставить блоки нельзя."), true);
        }
    }

    @SubscribeEvent
    public void onServerChat(ServerChatEvent event) {
        ServerPlayer player = event.getPlayer();
        if (player == null) return;
        if (!SpeechChallengeManager.hasActive(player.getUUID())) return;
        String msg = event.getRawText();
        if (msg == null || msg.isBlank()) return;
        // Allow chat as fallback (useful when STT/Plasmo is unavailable). Still literal match.
        SpeechChallengeManager.onRecognizedText(player.serverLevel().getServer(), player.getUUID(), msg);
    }
}
