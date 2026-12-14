package com.fatecraft.server;

import com.fatecraft.choice.ChoiceManager;
import com.fatecraft.donkey.DonkeyCurseManager;
import com.fatecraft.voice.SpeechChallengeManager;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

public class FateEvents {

    @SubscribeEvent
    public void onLevelTick(TickEvent.LevelTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        if (event.level.isClientSide()) return;
        if (!(event.level instanceof ServerLevel serverLevel)) return;
        if (serverLevel.dimension() != ServerLevel.OVERWORLD) return;

        ChoiceManager.tick(serverLevel);
        com.fatecraft.voice.SpeechChallengeManager.tick(serverLevel.getServer());
        com.fatecraft.donkey.DonkeyCurseManager.tick(serverLevel);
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
}
