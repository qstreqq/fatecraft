package com.fatecraft.state;

import com.fatecraft.FateCraft;
import com.fatecraft.network.NetworkHandler;
import com.fatecraft.network.S2CPlayerStatePacket;
import com.fatecraft.sound.ModSounds;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

import java.util.*;

public final class PlayerStateManager {
    public enum Mode {
        NONE,
        ADHD,
        BHOP,
        BOGATYR_HUNT
    }

    private static final class Active {
        Mode mode;
        int untilTick;
        Active(Mode mode, int untilTick) { this.mode = mode; this.untilTick = untilTick; }
    }

    private static final Map<UUID, Active> ACTIVE = new HashMap<>();
    private static final Map<UUID, Boolean> WAS_ON_GROUND = new HashMap<>();
    private static final Map<UUID, List<UUID>> BOGATYRS = new HashMap<>();

    private PlayerStateManager() {}

    public static void setMode(ServerLevel level, ServerPlayer player, Mode mode, int durationSeconds) {
        if (mode == null || mode == Mode.NONE) {
            clear(level, player);
            return;
        }
        int until = (int) (level.getGameTime() + durationSeconds * 20L);
        ACTIVE.put(player.getUUID(), new Active(mode, until));
        NetworkHandler.sendToAll(new S2CPlayerStatePacket(player.getUUID(), mode.name(), durationSeconds));

        switch (mode) {
            case ADHD -> {
                player.displayClientMessage(Component.literal("§d[WTFate] §fСДВГ РЕЖИМ АКТИВИРОВАН. Смотри на всё сразу."), false);
                player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, durationSeconds * 20, 0));
                player.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 20 * 5, 0));
            }
            case BHOP -> {
                player.displayClientMessage(Component.literal("§b[WTFate] §fBHOP MODE ON. Доставай нож и прыгай."), false);
                giveKnife(player);
                player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, durationSeconds * 20, 1));
                playBhopSound(level, player);
            }
            case BOGATYR_HUNT -> {
                player.displayClientMessage(Component.literal("§c[WTFate] §fЗа тобой выехали три богатыря!"), false);
                spawnBogatyrs(level, player);
                level.playSound(null, player.blockPosition(), SoundEvents.RAID_HORN.value(), SoundSource.PLAYERS, 1.2f, 0.8f);
            }
            default -> {}
        }
    }

    public static void clear(ServerLevel level, ServerPlayer player) {
        ACTIVE.remove(player.getUUID());
        NetworkHandler.sendToAll(new S2CPlayerStatePacket(player.getUUID(), Mode.NONE.name(), 0));
        player.displayClientMessage(Component.literal("§7[WTFate] §fРежим закончился."), true);
    }

    public static boolean isBhop(ServerPlayer player) {
        Active a = ACTIVE.get(player.getUUID());
        return a != null && a.mode == Mode.BHOP;
    }

    public static boolean isAdhd(ServerPlayer player) {
        Active a = ACTIVE.get(player.getUUID());
        return a != null && a.mode == Mode.ADHD;
    }

    public static void tick(ServerLevel overworld) {
        if (overworld.dimension() != ServerLevel.OVERWORLD) return;
        long now = overworld.getGameTime();
        if (now % 20 != 0) return;

        List<UUID> expired = new ArrayList<>();
        for (ServerPlayer player : overworld.getServer().getPlayerList().getPlayers()) {
            Active a = ACTIVE.get(player.getUUID());
            if (a == null) continue;
            if (now >= a.untilTick) { expired.add(player.getUUID()); continue; }

            if (a.mode == Mode.BHOP) {
                // keep speed and occasional "music" pulse
                player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 40, 1, false, false, true));
                if (now % 200 == 0) {
                    playBhopSound(player.serverLevel(), player);
                }
            } else if (a.mode == Mode.ADHD) {
                if (now % 100 == 0) {
                    player.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 60, 0, false, false, true));
                }
            } else if (a.mode == Mode.BOGATYR_HUNT) {
                tickBogatyrs(player.serverLevel(), player);
            }
        }

        for (UUID id : expired) {
            ServerPlayer p = overworld.getServer().getPlayerList().getPlayer(id);
            if (p != null) clear(p.serverLevel(), p);
            else ACTIVE.remove(id);
        }
    }

    public static void onPlayerTick(ServerPlayer player) {
        Active a = ACTIVE.get(player.getUUID());
        if (a == null || a.mode != Mode.BHOP) {
            WAS_ON_GROUND.put(player.getUUID(), player.onGround());
            return;
        }
        boolean was = WAS_ON_GROUND.getOrDefault(player.getUUID(), true);
        boolean nowOnGround = player.onGround();
        // Bunny hop: when jumping/leaving ground, add forward momentum boost
        if (was && !nowOnGround) {
            Vec3 look = player.getLookAngle();
            Vec3 horiz = new Vec3(look.x, 0, look.z);
            if (horiz.lengthSqr() > 0.0001) {
                horiz = horiz.normalize().scale(0.35);
                player.setDeltaMovement(player.getDeltaMovement().add(horiz.x, 0.0, horiz.z));
                player.hurtMarked = true;
            }
        }
        // small air control boost
        if (!nowOnGround) {
            Vec3 vel = player.getDeltaMovement();
            double max = 0.95;
            double horizLen = Math.sqrt(vel.x * vel.x + vel.z * vel.z);
            if (horizLen > max) {
                double scale = max / horizLen;
                player.setDeltaMovement(vel.x * scale, vel.y, vel.z * scale);
                player.hurtMarked = true;
            }
        }
        WAS_ON_GROUND.put(player.getUUID(), nowOnGround);
    }

    public static void syncToPlayer(ServerPlayer target) {
        for (Map.Entry<UUID, Active> e : ACTIVE.entrySet()) {
            NetworkHandler.sendToPlayer(target, new S2CPlayerStatePacket(e.getKey(), e.getValue().mode.name(), Math.max(0, (e.getValue().untilTick - (int) target.serverLevel().getGameTime()) / 20)));
        }
    }

    private static void giveKnife(ServerPlayer player) {
        // Prefer LRTactical melee if present (item id from pack), otherwise iron sword named Knife
        boolean gave = com.fatecraft.compat.ModIntegrations.tryGiveLrTacticalMelee(player, "lrtactical:dagger");
        if (!gave) gave = com.fatecraft.compat.ModIntegrations.tryGiveLrTacticalMelee(player, "lrtactical:karambit");
        if (!gave) {
            ItemStack knife = new ItemStack(Items.IRON_SWORD);
            knife.setHoverName(Component.literal("§bНож BHOP"));
            player.addItem(knife);
        }
    }

    private static void spawnBogatyrs(ServerLevel level, ServerPlayer player) {
        List<UUID> ids = new ArrayList<>();
        String[] names = {"Алёша Попович", "Добрыня Никитич", "Илья Муромец"};
        for (int i = 0; i < 3; i++) {
            EntityType<? extends Mob> type = (i == 1) ? EntityType.VINDICATOR : EntityType.PILLAGER;
            Mob mob = type.create(level);
            if (mob == null) continue;
            Vec3 pos = player.position().add((i - 1) * 2.0, 0, -4 - i);
            mob.moveTo(pos.x, pos.y, pos.z, player.getYRot(), 0);
            mob.setCustomName(Component.literal("§6" + names[i]));
            mob.setCustomNameVisible(true);
            mob.setPersistenceRequired();
            mob.setTarget(player);
            // Make them stronger
            if (mob.getAttribute(Attributes.MAX_HEALTH) != null) {
                mob.getAttribute(Attributes.MAX_HEALTH).setBaseValue(60.0);
                mob.setHealth(60.0f);
            }
            if (mob.getAttribute(Attributes.ATTACK_DAMAGE) != null) {
                mob.getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(8.0);
            }
            if (mob.getAttribute(Attributes.MOVEMENT_SPEED) != null) {
                mob.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0.35);
            }
            mob.setItemSlot(net.minecraft.world.entity.EquipmentSlot.MAINHAND, new ItemStack(Items.IRON_AXE));
            level.addFreshEntity(mob);
            ids.add(mob.getUUID());
        }
        BOGATYRS.put(player.getUUID(), ids);
    }

    private static void playBhopSound(ServerLevel level, ServerPlayer player) {
        try {
            if (ModSounds.BHOP != null && ModSounds.BHOP.isPresent()) {
                level.playSound(null, player.blockPosition(), ModSounds.BHOP.get(), SoundSource.PLAYERS, 0.8f, 1.0f);
                return;
            }
        } catch (Throwable ignored) {}
        // Fallback if custom ogg is missing
        level.playSound(null, player.blockPosition(), SoundEvents.MUSIC_DISC_PIGSTEP, SoundSource.PLAYERS, 0.5f, 1.0f);
    }

    private static void tickBogatyrs(ServerLevel level, ServerPlayer player) {
        List<UUID> ids = BOGATYRS.get(player.getUUID());
        if (ids == null) return;
        for (UUID id : ids) {
            Entity e = level.getEntity(id);
            if (e instanceof Mob mob && mob.isAlive()) {
                if (mob.getTarget() == null || mob.getTarget() != player) {
                    mob.setTarget(player);
                }
            }
        }
    }
}
