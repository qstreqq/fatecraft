package com.fatecraft.client;

import com.fatecraft.FateCraft;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderPlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashMap;
import java.util.Map;

@Mod.EventBusSubscriber(modid = FateCraft.MOD_ID, value = Dist.CLIENT)
public class ClientDonkeyRenderEvents {
    private static final Map<String, Entity> DUMMIES = new HashMap<>();

    private static Entity getOrCreate(net.minecraft.client.multiplayer.ClientLevel level, String entityTypeId) {
        String key = entityTypeId == null ? "minecraft:donkey" : entityTypeId;
        Entity existing = DUMMIES.get(key);
        if (existing != null && existing.level() == level) return existing;

        EntityType<?> type = BuiltInRegistries.ENTITY_TYPE.getOptional(ResourceLocation.tryParse(key))
                .orElse(EntityType.DONKEY);
        Entity ent = type.create(level);
        if (ent == null) {
            ent = EntityType.DONKEY.create(level);
        }
        if (ent instanceof net.minecraft.world.entity.Mob mob) {
            mob.setNoAi(true);
        }
        if (ent != null) {
            ent.setCustomNameVisible(false);
        }
        DUMMIES.put(key, ent);
        return ent;
    }

    @SubscribeEvent
    public static void onRenderPlayerPre(RenderPlayerEvent.Pre event) {
        Player player = event.getEntity();
        if (!ClientDonkeyState.isCursed(player.getUUID())) return;

        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;

        String typeId = ClientDonkeyState.getEntityTypeId(player.getUUID());
        Entity entity = getOrCreate(mc.level, typeId);
        if (entity == null) return;

        // Cancel player render and render the morph entity instead (literal visual transformation).
        event.setCanceled(true);

        // Sync transform/animation state from player.
        entity.setPos(player.getX(), player.getY(), player.getZ());
        entity.xo = player.xo;
        entity.yo = player.yo;
        entity.zo = player.zo;
        entity.xOld = player.xOld;
        entity.yOld = player.yOld;
        entity.zOld = player.zOld;
        entity.setYRot(player.getYRot());
        entity.setXRot(player.getXRot());
        entity.yRotO = player.yRotO;
        entity.xRotO = player.xRotO;
        entity.setOnGround(player.onGround());
        entity.setDeltaMovement(player.getDeltaMovement());
        entity.tickCount = player.tickCount;

        entity.setCustomName(player.getName());
        entity.setCustomNameVisible(true);

        if (entity instanceof LivingEntity living) {
            living.setYHeadRot(player.getYHeadRot());
            living.yHeadRotO = player.yHeadRotO;
            living.yBodyRot = player.yBodyRot;
            living.yBodyRotO = player.yBodyRotO;
            try {
                living.walkAnimation.update(player.walkAnimation.speed(), 0.4f);
            } catch (Throwable ignored) {
                // best-effort animation sync
            }
            living.setPose(player.getPose());
            living.setInvisible(false);
            if (player.isSleeping()) {
                living.startSleeping(player.getSleepingPos().orElse(player.blockPosition()));
            } else {
                try { living.stopSleeping(); } catch (Throwable ignored) {}
            }
        }

        float partialTick = event.getPartialTick();
        PoseStack poseStack = event.getPoseStack();
        poseStack.pushPose();
        try {
            mc.getEntityRenderDispatcher().render(
                    entity,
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
