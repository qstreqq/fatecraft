package com.fatecraft.client;

import com.fatecraft.FateCraft;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.horse.Donkey;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderPlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = FateCraft.MOD_ID, value = Dist.CLIENT)
public class ClientDonkeyRenderEvents {
    private static Donkey dummyDonkey;

    private static Donkey getOrCreate(net.minecraft.client.multiplayer.ClientLevel level) {
        if (dummyDonkey == null || dummyDonkey.level() != level) {
            dummyDonkey = EntityType.DONKEY.create(level);
            if (dummyDonkey != null) {
                dummyDonkey.setNoAi(true);
                dummyDonkey.setCustomNameVisible(false);
            }
        }
        return dummyDonkey;
    }

    @SubscribeEvent
    public static void onRenderPlayerPre(RenderPlayerEvent.Pre event) {
        Player player = event.getEntity();
        if (!ClientDonkeyState.isCursed(player.getUUID())) return;

        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;

        Donkey donkey = getOrCreate(mc.level);
        if (donkey == null) return;

        // Cancel player render and render a donkey instead (literal visual transformation).
        event.setCanceled(true);

        // Sync transform/animation state from player to dummy donkey.
        donkey.setPos(player.getX(), player.getY(), player.getZ());
        donkey.xo = player.xo;
        donkey.yo = player.yo;
        donkey.zo = player.zo;
        donkey.xOld = player.xOld;
        donkey.yOld = player.yOld;
        donkey.zOld = player.zOld;
        donkey.setYRot(player.getYRot());
        donkey.setXRot(player.getXRot());
        donkey.yRotO = player.yRotO;
        donkey.xRotO = player.xRotO;
        donkey.setYHeadRot(player.getYHeadRot());
        donkey.yHeadRotO = player.yHeadRotO;
        donkey.yBodyRot = player.yBodyRot;
        donkey.yBodyRotO = player.yBodyRotO;
        donkey.setOnGround(player.onGround());
        donkey.setDeltaMovement(player.getDeltaMovement());
        donkey.tickCount = player.tickCount;
        donkey.setCustomName(player.getName());
        donkey.setCustomNameVisible(true);

        // Walk animation (1.20.1 uses WalkAnimationState)
        try {
            donkey.walkAnimation.update(player.walkAnimation.speed(), 0.4f);
        } catch (Throwable ignored) {
            // best-effort animation sync
        }

        // If player is sleeping/dead-ish, approximate
        if (player.isSleeping()) {
            donkey.startSleeping(player.getSleepingPos().orElse(player.blockPosition()));
        } else {
            donkey.stopSleeping();
        }

        float partialTick = event.getPartialTick();
        PoseStack poseStack = event.getPoseStack();
        poseStack.pushPose();
        try {
            mc.getEntityRenderDispatcher().render(
                    donkey,
                    0.0D, 0.0D, 0.0D,
                    player.getYRot(),
                    partialTick,
                    poseStack,
                    event.getMultiBufferSource(),
                    event.getPackedLight()
            );
        } finally {
            poseStack.popPose();
        }
    }
}
