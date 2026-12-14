package com.fatecraft.choice;

import com.fatecraft.body.BodyModifierManager;
import com.fatecraft.compat.ModIntegrations;
import com.fatecraft.core.FateMode;
import com.fatecraft.donkey.DonkeyCurseManager;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public final class CoopBodyChoices {
    private static final Random R = new Random();

    private CoopBodyChoices() {}

    public static void registerAll() {
        // === BODY MODIFIERS (self) ===
        reg(ChoiceScope.PERSONAL, new ChoiceEvent(
                "body_fat_self", "Толстый режим", "Становишься толстым: медленный, но ломает блоки под собой при прыжке.",
                ChoiceCategory.CHAOS, FateMode.CLASSIC, 0, List.of(
                        new ChoiceOption("get_fat", "Стать толстым", "Медлительность + ломаешь блоки под собой при приземлении (2 мин).", ChoiceRarity.UNCOMMON, ctx -> {
                            for (ServerPlayer p : ctx.players()) BodyModifierManager.apply(p.serverLevel(), p, BodyModifierManager.BodyMod.FAT, 120);
                            ctx.broadcast("§6[WTFate] §fКто-то стал толстым. Пол в опасности.");
                        }),
                        new ChoiceOption("stay_fit", "Остаться стройным", "Без изменений, просто хлеб.", ChoiceRarity.COMMON, ctx -> {
                            give(ctx, new ItemStack(Items.BREAD, 2));
                            ctx.broadcast("§7[WTFate] §fИгрок отказался от пухлости.");
                        })
                ), ChoiceScope.PERSONAL));

        reg(ChoiceScope.PERSONAL, new ChoiceEvent(
                "body_tiny_self", "Мини-режим", "Уменьшиться в размере (визуально через Pehkui, если есть) + быстрый/слабый.",
                ChoiceCategory.CHAOS, FateMode.CLASSIC, 0, List.of(
                        new ChoiceOption("be_tiny", "Стать маленьким", "Маленький размер на 2 мин (если есть Pehkui) + скорость/слабость.", ChoiceRarity.UNCOMMON, ctx -> {
                            for (ServerPlayer p : ctx.players()) BodyModifierManager.apply(p.serverLevel(), p, BodyModifierManager.BodyMod.TINY, 120);
                            ctx.broadcast("§b[WTFate] §fКто-то уменьшился!");
                        }),
                        new ChoiceOption("no_tiny", "Остаться нормальным", "Ничего.", ChoiceRarity.COMMON, ctx -> { ctx.broadcast("§7[WTFate] §fРазмер остался прежним."); })
                ), ChoiceScope.PERSONAL));

        reg(ChoiceScope.PERSONAL, new ChoiceEvent(
                "body_giant_self", "Гигант", "Увеличиться в размере (визуально через Pehkui, если есть) + сильный/медленный.",
                ChoiceCategory.CHAOS, FateMode.ADVENTURE, 0, List.of(
                        new ChoiceOption("be_giant", "Стать гигантом", "Большой размер на 2 мин (если есть Pehkui) + сила/медлительность.", ChoiceRarity.RARE, ctx -> {
                            for (ServerPlayer p : ctx.players()) BodyModifierManager.apply(p.serverLevel(), p, BodyModifierManager.BodyMod.GIANT, 120);
                            ctx.broadcast("§c[WTFate] §fГИГАНТ В ЧАТЕ.");
                        }),
                        new ChoiceOption("no_giant", "Не надо", "Без изменений.", ChoiceRarity.COMMON, ctx -> { ctx.broadcast("§7[WTFate] §fГигантизм отменён."); })
                ), ChoiceScope.PERSONAL));

        reg(ChoiceScope.PERSONAL, new ChoiceEvent(
                "body_wide_self", "Широкий", "Стать шире (визуально через Pehkui, если есть) + медленнее/крепче.",
                ChoiceCategory.CHAOS, FateMode.CLASSIC, 0, List.of(
                        new ChoiceOption("be_wide", "Стать широким", "Ширина x1.6 на 2 мин (если есть Pehkui) + сопротивление.", ChoiceRarity.UNCOMMON, ctx -> {
                            for (ServerPlayer p : ctx.players()) BodyModifierManager.apply(p.serverLevel(), p, BodyModifierManager.BodyMod.WIDE, 120);
                            ctx.broadcast("§e[WTFate] §fКто-то стал широким.");
                        }),
                        new ChoiceOption("no_wide", "Остаться обычным", "Без изменений.", ChoiceRarity.COMMON, ctx -> { ctx.broadcast("§7[WTFate] §fШирина не изменилась."); })
                ), ChoiceScope.PERSONAL));

        reg(ChoiceScope.PERSONAL, new ChoiceEvent(
                "body_thin_self", "Тонкий", "Стать уже/тоньше (визуально через Pehkui, если есть) + быстрый/ловкий.",
                ChoiceCategory.CHAOS, FateMode.CLASSIC, 0, List.of(
                        new ChoiceOption("be_thin", "Стать тонким", "Узкий размер на 2 мин (если есть Pehkui) + скорость.", ChoiceRarity.UNCOMMON, ctx -> {
                            for (ServerPlayer p : ctx.players()) BodyModifierManager.apply(p.serverLevel(), p, BodyModifierManager.BodyMod.THIN, 120);
                            ctx.broadcast("§a[WTFate] §fКто-то стал тонким и быстрым.");
                        }),
                        new ChoiceOption("no_thin", "Остаться обычным", "Без изменений.", ChoiceRarity.COMMON, ctx -> { ctx.broadcast("§7[WTFate] §fФорма тела прежняя."); })
                ), ChoiceScope.PERSONAL));

        // === COOP: do something to another player ===
        reg(ChoiceScope.PERSONAL, new ChoiceEvent(
                "coop_fat_other", "Толстый друг", "Сделать толстым себя или случайного друга.",
                ChoiceCategory.COOP, FateMode.ADVENTURE, 0, List.of(
                        new ChoiceOption("fat_self", "Я сам", "Толстый режим для тебя (2 мин).", ChoiceRarity.COMMON, ctx -> {
                            for (ServerPlayer p : ctx.players()) BodyModifierManager.apply(p.serverLevel(), p, BodyModifierManager.BodyMod.FAT, 120);
                        }),
                        new ChoiceOption("fat_other", "Случайный друг", "Случайный другой игрок станет толстым (2 мин).", ChoiceRarity.UNCOMMON, ctx -> {
                            for (ServerPlayer p : ctx.players()) {
                                ServerPlayer t = randomOther(p, ctx);
                                BodyModifierManager.apply(t.serverLevel(), t, BodyModifierManager.BodyMod.FAT, 120);
                                broadcastTarget(p, t, "стал толстым");
                            }
                        })
                ), ChoiceScope.PERSONAL));

        reg(ChoiceScope.PERSONAL, new ChoiceEvent(
                "coop_tiny_other", "Минимизатор", "Уменьшить себя или случайного друга.",
                ChoiceCategory.COOP, FateMode.ADVENTURE, 0, List.of(
                        new ChoiceOption("tiny_self", "Я", "Ты станешь маленьким (2 мин).", ChoiceRarity.COMMON, ctx -> {
                            for (ServerPlayer p : ctx.players()) BodyModifierManager.apply(p.serverLevel(), p, BodyModifierManager.BodyMod.TINY, 120);
                        }),
                        new ChoiceOption("tiny_other", "Друг", "Случайный другой игрок станет маленьким (2 мин).", ChoiceRarity.UNCOMMON, ctx -> {
                            for (ServerPlayer p : ctx.players()) {
                                ServerPlayer t = randomOther(p, ctx);
                                BodyModifierManager.apply(t.serverLevel(), t, BodyModifierManager.BodyMod.TINY, 120);
                                broadcastTarget(p, t, "стал маленьким");
                            }
                        })
                ), ChoiceScope.PERSONAL));

        reg(ChoiceScope.PERSONAL, new ChoiceEvent(
                "coop_giant_other", "Гигантизатор", "Увеличить себя или случайного друга.",
                ChoiceCategory.COOP, FateMode.ADVENTURE, 0, List.of(
                        new ChoiceOption("giant_self", "Я", "Ты станешь гигантом (2 мин).", ChoiceRarity.COMMON, ctx -> {
                            for (ServerPlayer p : ctx.players()) BodyModifierManager.apply(p.serverLevel(), p, BodyModifierManager.BodyMod.GIANT, 120);
                        }),
                        new ChoiceOption("giant_other", "Друг", "Случайный другой игрок станет гигантом (2 мин).", ChoiceRarity.RARE, ctx -> {
                            for (ServerPlayer p : ctx.players()) {
                                ServerPlayer t = randomOther(p, ctx);
                                BodyModifierManager.apply(t.serverLevel(), t, BodyModifierManager.BodyMod.GIANT, 120);
                                broadcastTarget(p, t, "стал гигантом");
                            }
                        })
                ), ChoiceScope.PERSONAL));

        reg(ChoiceScope.PERSONAL, new ChoiceEvent(
                "coop_morph_other", "Превращение друга", "Превратить в моба себя или случайного друга.",
                ChoiceCategory.COOP, FateMode.ADVENTURE, 0, List.of(
                        new ChoiceOption("morph_self_random", "Себя", "Случайное превращение для тебя.", ChoiceRarity.UNCOMMON, ctx -> {
                            for (ServerPlayer p : ctx.players()) { String[] t = randomMob(); DonkeyCurseManager.cursePlayerAs(p.serverLevel(), p, 90, t[0], t[1]); }
                        }),
                        new ChoiceOption("morph_other_random", "Случайного друга", "Случайное превращение для случайного другого игрока.", ChoiceRarity.RARE, ctx -> {
                            for (ServerPlayer p : ctx.players()) {
                                ServerPlayer target = randomOther(p, ctx);
                                String[] t = randomMob();
                                DonkeyCurseManager.cursePlayerAs(target.serverLevel(), target, 90, t[0], t[1]);
                                broadcastTarget(p, target, "превратился в " + t[1]);
                            }
                        })
                ), ChoiceScope.PERSONAL));

        reg(ChoiceScope.GLOBAL, new ChoiceEvent(
                "coop_vote_victim", "Кто пострадает?", "Голосование: судьба выберет случайного игрока и сделает с ним пакость (или подарок).",
                ChoiceCategory.COOP, FateMode.ADVENTURE, 0, List.of(
                        new ChoiceOption("victim_morph", "Превратить случайного", "Случайный игрок станет случайным мобом на 90 сек.", ChoiceRarity.RARE, ctx -> {
                            ServerPlayer t = ctx.randomPlayer();
                            if (t != null) { String[] m = randomMob(); DonkeyCurseManager.cursePlayerAs(t.serverLevel(), t, 90, m[0], m[1]); ctx.broadcast("§d[WTFate] §fСудьба выбрала §e" + t.getGameProfile().getName() + "§f: теперь он " + m[1] + "!"); }
                        }),
                        new ChoiceOption("victim_fat", "Сделать толстым", "Случайный игрок станет толстым на 2 мин.", ChoiceRarity.UNCOMMON, ctx -> {
                            ServerPlayer t = ctx.randomPlayer();
                            if (t != null) { BodyModifierManager.apply(t.serverLevel(), t, BodyModifierManager.BodyMod.FAT, 120); ctx.broadcast("§6[WTFate] §fСудьба выбрала §e" + t.getGameProfile().getName() + "§f: теперь он толстый!"); }
                        }),
                        new ChoiceOption("victim_gift", "Подарок случайному", "Случайный игрок получит алмазы и реген.", ChoiceRarity.RARE, ctx -> {
                            ServerPlayer t = ctx.randomPlayer();
                            if (t != null) { t.addItem(new ItemStack(Items.DIAMOND, 2)); t.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 20*30, 1)); ctx.broadcast("§a[WTFate] §fСудьба выбрала героя: §e" + t.getGameProfile().getName()); }
                        })
                ), ChoiceScope.GLOBAL));

        reg(ChoiceScope.GLOBAL, new ChoiceEvent(
                "coop_vote_blessing", "Кого бафнуть?", "Голосование решает, кому судьба поможет.",
                ChoiceCategory.COOP, FateMode.CLASSIC, 0, List.of(
                        new ChoiceOption("bless_random", "Бафнуть случайного", "Случайный игрок получает силу и скорость.", ChoiceRarity.UNCOMMON, ctx -> {
                            ServerPlayer t = ctx.randomPlayer();
                            if (t != null) { t.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 20*120, 1)); t.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 20*120, 1)); ctx.broadcast("§a[WTFate] §fБафф получил §e" + t.getGameProfile().getName()); }
                        }),
                        new ChoiceOption("heal_all", "Всем лечение", "Все лечатся и сыты.", ChoiceRarity.COMMON, ctx -> {
                            for (ServerPlayer p : ctx.players()) { p.setHealth(p.getMaxHealth()); p.getFoodData().setFoodLevel(20); }
                            ctx.broadcast("§a[WTFate] §fВсех подлечили.");
                        })
                ), ChoiceScope.GLOBAL));

        // === Gender chaos (coop) ===
        reg(ChoiceScope.PERSONAL, new ChoiceEvent(
                "coop_gender_swap", "Смена гендера", "Wildfire Gender: сменить гендер себе (или случайно) + бонусы.",
                ChoiceCategory.PLAYER, FateMode.CLASSIC, 0, List.of(
                        new ChoiceOption("be_girl", "Стать девушкой", "Смена на female (если есть Wildfire) + скорость/реген.", ChoiceRarity.UNCOMMON, ctx -> {
                            for (ServerPlayer p : ctx.players()) {
                                ModIntegrations.setWildfireGender(p, "female");
                                p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 20*120, 0));
                                p.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 20*30, 0));
                                p.displayClientMessage(Component.literal("§d[WTFate] §fТы теперь девушка по воле судьбы. +вайб."), false);
                            }
                        }),
                        new ChoiceOption("be_boy", "Стать парнем", "Смена на male (если есть Wildfire) + сила/сопротивление.", ChoiceRarity.UNCOMMON, ctx -> {
                            for (ServerPlayer p : ctx.players()) {
                                ModIntegrations.setWildfireGender(p, "male");
                                p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 20*120, 0));
                                p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 20*60, 0));
                                p.displayClientMessage(Component.literal("§b[WTFate] §fТы теперь парень по воле судьбы. +сила."), false);
                            }
                        }),
                        new ChoiceOption("random_gender", "Рандом", "Случайный гендер.", ChoiceRarity.COMMON, ctx -> {
                            for (ServerPlayer p : ctx.players()) {
                                ModIntegrations.cycleWildfireGender(p);
                                p.displayClientMessage(Component.literal("§d[WTFate] §fГендер рандомизирован."), false);
                            }
                        })
                ), ChoiceScope.PERSONAL));

        reg(ChoiceScope.PERSONAL, new ChoiceEvent(
                "coop_gender_prank", "Гендерный прикол (на друга)", "Превратить в девушку себя или случайного друга.",
                ChoiceCategory.COOP, FateMode.ADVENTURE, 0, List.of(
                        new ChoiceOption("me_girl", "Меня", "Сделать тебя девушкой (Wildfire) + бафф.", ChoiceRarity.UNCOMMON, ctx -> {
                            for (ServerPlayer p : ctx.players()) {
                                ModIntegrations.setWildfireGender(p, "female");
                                p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 20*120, 0));
                                p.addEffect(new MobEffectInstance(MobEffects.LUCK, 20*120, 0));
                            }
                        }),
                        new ChoiceOption("other_girl", "Случайного друга", "Случайный другой игрок станет девушкой (Wildfire) + бафф.", ChoiceRarity.RARE, ctx -> {
                            for (ServerPlayer p : ctx.players()) {
                                ServerPlayer t = randomOther(p, ctx);
                                ModIntegrations.setWildfireGender(t, "female");
                                t.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 20*120, 0));
                                t.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 20*30, 0));
                                t.displayClientMessage(Component.literal("§d[WTFate] §f" + p.getGameProfile().getName() + " выбрал для тебя новую судьбу. Ты девушка!"), false);
                                p.displayClientMessage(Component.literal("§d[WTFate] §fТы превратил в девушку игрока " + t.getGameProfile().getName() + "."), false);
                            }
                        })
                ), ChoiceScope.PERSONAL));

        // === More coop interaction choices ===
        reg(ChoiceScope.PERSONAL, new ChoiceEvent(
                "coop_launch_other", "Подбросить друга", "Запустить в небо себя или случайного друга.",
                ChoiceCategory.COOP, FateMode.ADVENTURE, 0, List.of(
                        new ChoiceOption("launch_self", "Меня", "Подбросит тебя вверх.", ChoiceRarity.UNCOMMON, ctx -> {
                            for (ServerPlayer p : ctx.players()) { p.push(0, 1.8, 0); p.hurtMarked = true; p.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 20*10, 0)); }
                        }),
                        new ChoiceOption("launch_other", "Случайного друга", "Подбросит случайного другого игрока.", ChoiceRarity.RARE, ctx -> {
                            for (ServerPlayer p : ctx.players()) { ServerPlayer t = randomOther(p, ctx); t.push(0, 2.2, 0); t.hurtMarked = true; t.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 20*10, 0)); broadcastTarget(p, t, "улетел в небо"); }
                        })
                ), ChoiceScope.PERSONAL));

        reg(ChoiceScope.PERSONAL, new ChoiceEvent(
                "coop_swap_random", "Своп с другом", "Поменяться местами с случайным игроком или остаться.",
                CategoryFallback(), FateMode.ADVENTURE, 0, List.of(
                        new ChoiceOption("swap_me", "Свопнуть меня", "Меняешься местами со случайным игроком.", ChoiceRarity.RARE, ctx -> {
                            for (ServerPlayer p : ctx.players()) {
                                ServerPlayer t = randomOther(p, ctx);
                                if (t == p) continue;
                                double x=p.getX(), y=p.getY(), z=p.getZ();
                                p.teleportTo(t.getX(), t.getY(), t.getZ());
                                t.teleportTo(x,y,z);
                                broadcastTarget(p, t, "поменялся местами с");
                            }
                        }),
                        new ChoiceOption("no_swap", "Не трогать", "Никакого свопа.", ChoiceRarity.COMMON, ctx -> { ctx.broadcast("§7[WTFate] §fСвоп отменён."); })
                ), ChoiceScope.PERSONAL));

        // A few more simple coop fun
        reg(ChoiceScope.GLOBAL, new ChoiceEvent(
                "coop_mass_morph_vote", "Все в мобов!", "Голосование: превратить всех в одного типа моба.",
                ChoiceCategory.CHAOS, FateMode.CHAOS, 0, List.of(
                        new ChoiceOption("all_pigs", "Все свиньи", "Все игроки становятся свиньями на 60с.", ChoiceRarity.RARE, ctx -> {
                            for (ServerPlayer p : ctx.players()) DonkeyCurseManager.cursePlayerAs(p.serverLevel(), p, 60, "minecraft:pig", "СВИНЬЯ");
                            ctx.broadcast("§d[WTFate] §fВсе теперь свиньи!");
                        }),
                        new ChoiceOption("all_chickens", "Все курицы", "Все игроки становятся курицами на 60с.", ChoiceRarity.RARE, ctx -> {
                            for (ServerPlayer p : ctx.players()) DonkeyCurseManager.cursePlayerAs(p.serverLevel(), p, 60, "minecraft:chicken", "КУРИЦА");
                            ctx.broadcast("§e[WTFate] §fВсе теперь курицы!");
                        }),
                        new ChoiceOption("all_villagers", "Все жители", "Все игроки становятся жителями на 60с.", ChoiceRarity.RARE, ctx -> {
                            for (ServerPlayer p : ctx.players()) DonkeyCurseManager.cursePlayerAs(p.serverLevel(), p, 60, "minecraft:villager", "ЖИТЕЛЬ");
                            ctx.broadcast("§2[WTFate] §fХрм! Все жители.");
                        })
                ), ChoiceScope.GLOBAL));
    }

    private static ServerPlayer randomOther(ServerPlayer self, ChoiceContext ctx) {
        List<ServerPlayer> others = new ArrayList<>();
        for (ServerPlayer p : ctx.level().getServer().getPlayerList().getPlayers()) {
            if (!p.getUUID().equals(self.getUUID())) others.add(p);
        }
        if (others.isEmpty()) return self;
        return others.get(R.nextInt(others.size()));
    }

    private static String[] randomMob() {
        String[][] mobs = {
                {"minecraft:pig","СВИНЬЯ"}, {"minecraft:cow","КОРОВА"}, {"minecraft:chicken","КУРИЦА"},
                {"minecraft:sheep","ОВЦА"}, {"minecraft:goat","КОЗЁЛ"}, {"minecraft:frog","ЛЯГУШКА"},
                {"minecraft:cat","КОТ"}, {"minecraft:villager","ЖИТЕЛЬ"}, {"minecraft:zombie","ЗОМБИ"},
                {"minecraft:donkey","ОСЁЛ"}, {"minecraft:wolf","ВОЛК"}, {"minecraft:bee","ПЧЕЛА"}
        };
        return mobs[R.nextInt(mobs.length)];
    }

    private static void broadcastTarget(ServerPlayer actor, ServerPlayer target, String action) {
        if (actor.level().getServer() == null) return;
        Component msg = Component.literal("§d[WTFate] §e" + actor.getGameProfile().getName() + " §fрешил: §e" + target.getGameProfile().getName() + " §f" + action + ".");
        actor.level().getServer().getPlayerList().broadcastSystemMessage(msg, false);
    }

    private static ChoiceCategory CategoryFallback() { return ChoiceCategory.CHAOS; }

    private static void reg(ChoiceScope scope, ChoiceEvent event) {
        ChoiceRegistry.register(new ChoiceEvent(event.getId(), event.getTitle(), event.getDescription(), event.getCategory(), event.getMinMode(), event.getMinGameMinutes(), event.getOptions(), scope));
    }

    private static void give(ChoiceContext ctx, ItemStack... stacks) {
        for (ServerPlayer p : ctx.players()) {
            for (ItemStack s : stacks) p.addItem(s.copy());
        }
    }
}
