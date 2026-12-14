package com.fatecraft.choice;

import com.fatecraft.body.BodyModifierManager;
import com.fatecraft.core.FateMode;
import com.fatecraft.donkey.DonkeyCurseManager;
import com.fatecraft.state.PermanentEffectManager;
import com.fatecraft.state.PlayerStateManager;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.levelgen.Heightmap;

import java.util.List;
import java.util.Random;

/**
 * Large procedural batch to make the mod feel endless.
 * Generated choices are real (apply effects/items/morphs/world changes).
 */
public final class ProceduralMegaChoices {
    private static final Random R = new Random();

    private ProceduralMegaChoices() {}

    public static void registerAll() {
        registerEffectDuels();      // 120
        registerLootTradeoffs();    // 120
        registerMorphRoulette();    // 100
        registerBodyRoulette();     // 80
        registerWorldMayhem();      // 100
        registerMobMayhem();        // 80
        registerPermanentTemptations(); // 80
        registerMemeGifts();        // 120
        registerRiskyContracts();   // 100
    }

    private static void registerEffectDuels() {
        MobEffect[] good = {
                MobEffects.MOVEMENT_SPEED, MobEffects.DIG_SPEED, MobEffects.DAMAGE_BOOST, MobEffects.JUMP,
                MobEffects.REGENERATION, MobEffects.DAMAGE_RESISTANCE, MobEffects.FIRE_RESISTANCE, MobEffects.WATER_BREATHING,
                MobEffects.NIGHT_VISION, MobEffects.LUCK, MobEffects.SLOW_FALLING, MobEffects.ABSORPTION, MobEffects.SATURATION,
                MobEffects.HERO_OF_THE_VILLAGE, MobEffects.DOLPHINS_GRACE
        };
        String[] goodNames = {"Скорость","Спешка","Сила","Прыжок","Реген","Сопротивление","Огнестойкость","Подводное дыхание","Ночное зрение","Удача","Пёрышко","Поглощение","Сытость","Герой деревни","Грация дельфина"};
        MobEffect[] bad = {
                MobEffects.MOVEMENT_SLOWDOWN, MobEffects.DIG_SLOWDOWN, MobEffects.WEAKNESS, MobEffects.HUNGER,
                MobEffects.GLOWING, MobEffects.UNLUCK, MobEffects.DARKNESS, MobEffects.BAD_OMEN, MobEffects.CONFUSION
        };
        String[] badNames = {"Медлительность","Усталость","Слабость","Голод","Свечение","Неудача","Тьма","Дурное знамение","Тошнота"};

        for (int i = 0; i < 120; i++) {
            final int gi = i % good.length;
            final int bi = i % bad.length;
            final int gSec = 45 + (i % 6) * 20;
            final int bSec = 15 + (i % 5) * 10;
            final int amp = i % 3;
            final int diamonds = 1 + (i % 2);
            String id = "mega_duel_" + i;
            FateMode min = (i % 4 == 0) ? FateMode.CHAOS : FateMode.ADVENTURE;
            ChoiceScope scope = (i % 3 == 0) ? ChoiceScope.PERSONAL : ChoiceScope.GLOBAL;
            reg(scope, id, "Сделка судьбы #" + (i + 1), "Бонус или расплата — но скучно не будет.",
                    ChoiceCategory.BUFF_DEBUFF, min, 0, List.of(
                            opt("take_good_" + i, goodNames[gi], goodNames[gi] + " на " + gSec + " сек.", ChoiceRarity.UNCOMMON, ctx -> {
                                addEffectAll(ctx, good[gi], 20 * gSec, amp);
                                broadcast(ctx, "Бафф: " + goodNames[gi] + " (" + gSec + "с).");
                                soundAll(ctx, SoundEvents.PLAYER_LEVELUP, 0.5f, 1.4f);
                            }),
                            opt("take_bad_" + i, badNames[bi] + " + награда", badNames[bi] + " на " + bSec + " сек, но +" + diamonds + " алмаз(а).", ChoiceRarity.CURSED, ctx -> {
                                addEffectAll(ctx, bad[bi], 20 * bSec, Math.min(1, amp));
                                giveAll(ctx, new ItemStack(Items.DIAMOND, diamonds));
                                broadcast(ctx, "Цена силы: " + badNames[bi] + ". Зато алмазы.");
                                soundAll(ctx, SoundEvents.WITCH_CELEBRATE, 0.7f, 1.0f);
                            })
                    ));
        }
    }

    private static void registerLootTradeoffs() {
        ItemStack[] loots = {
                new ItemStack(Items.IRON_INGOT, 16), new ItemStack(Items.GOLD_INGOT, 12), new ItemStack(Items.DIAMOND, 2),
                new ItemStack(Items.EMERALD, 10), new ItemStack(Items.COOKED_BEEF, 16), new ItemStack(Items.GOLDEN_CARROT, 8),
                new ItemStack(Items.ENDER_PEARL, 4), new ItemStack(Items.TNT, 6), new ItemStack(Items.EXPERIENCE_BOTTLE, 16),
                new ItemStack(Items.ARROW, 64), new ItemStack(Items.FIREWORK_ROCKET, 16), new ItemStack(Items.GOLDEN_APPLE, 1),
                new ItemStack(Items.OBSIDIAN, 10), new ItemStack(Items.TORCH, 64), new ItemStack(Items.COAL, 32),
                new ItemStack(Items.COPPER_INGOT, 32), new ItemStack(Items.REDSTONE, 24), new ItemStack(Items.LAPIS_LAZULI, 24),
                new ItemStack(Items.CAKE, 1), new ItemStack(Items.COOKIE, 32)
        };
        String[] lootNames = {"железо","золото","алмазы","изумруды","стейки","золотая морковь","жемчуг эндера","TNT","опыт","стрелы","фейерверки","золотое яблоко","обсидиан","факелы","уголь","медь","редстоун","лазурит","торт","печеньки"};
        MobEffect[] sideBad = {MobEffects.MOVEMENT_SLOWDOWN, MobEffects.HUNGER, MobEffects.WEAKNESS, MobEffects.GLOWING, MobEffects.DARKNESS, MobEffects.UNLUCK};
        String[] sideBadNames = {"медлительность","голод","слабость","свечение","тьма","неудача"};

        for (int i = 0; i < 120; i++) {
            final int li = i % loots.length;
            final int bi = i % sideBad.length;
            final int sec = 20 + (i % 6) * 10;
            String id = "mega_loot_" + i;
            FateMode min = (i % 5 == 0) ? FateMode.CHAOS : FateMode.CLASSIC;
            ChoiceScope scope = (i % 2 == 0) ? ChoiceScope.PERSONAL : ChoiceScope.GLOBAL;
            reg(scope, id, "Лут с подвохом #" + (i + 1), "Подарок есть. Подвох тоже.",
                    ChoiceCategory.INVENTORY, min, 0, List.of(
                            opt("loot_take_" + i, "Взять " + lootNames[li], "Получишь " + lootNames[li] + ", но +" + sideBadNames[bi] + " на " + sec + " сек.", ChoiceRarity.UNCOMMON, ctx -> {
                                giveAll(ctx, loots[li].copy());
                                addEffectAll(ctx, sideBad[bi], 20 * sec, 0);
                                broadcast(ctx, "Лут: " + lootNames[li] + ". Подвох: " + sideBadNames[bi] + ".");
                            }),
                            opt("loot_safe_" + i, "Скромно", "Меньше лута, но без дебаффа: хлеб + факелы.", ChoiceRarity.COMMON, ctx -> {
                                giveAll(ctx, new ItemStack(Items.BREAD, 4), new ItemStack(Items.TORCH, 8));
                                broadcast(ctx, "Скромный выбор. Зато без сюрпризов.");
                            })
                    ));
        }
    }

    private static void registerMorphRoulette() {
        String[][] mobs = {
                {"minecraft:pig","СВИНЬЯ"}, {"minecraft:cow","КОРОВА"}, {"minecraft:chicken","КУРИЦА"}, {"minecraft:sheep","ОВЦА"},
                {"minecraft:goat","КОЗЁЛ"}, {"minecraft:wolf","ВОЛК"}, {"minecraft:cat","КОТ"}, {"minecraft:frog","ЛЯГУШКА"},
                {"minecraft:bee","ПЧЕЛА"}, {"minecraft:rabbit","КРОЛИК"}, {"minecraft:fox","ЛИСА"}, {"minecraft:axolotl","АКСОЛОТЛЬ"},
                {"minecraft:bat","ЛЕТУЧАЯ МЫШЬ"}, {"minecraft:parrot","ПОПУГАЙ"}, {"minecraft:allay","ЭЛЛЕЙ"}, {"minecraft:villager","ЖИТЕЛЬ"},
                {"minecraft:iron_golem","ЖЕЛЕЗНЫЙ ГОЛЕМ"}, {"minecraft:slime","СЛИЗЕНЬ"}, {"minecraft:zombie","ЗОМБИ"}, {"minecraft:skeleton","СКЕЛЕТ"}
        };
        for (int i = 0; i < 100; i++) {
            final int mi = i % mobs.length;
            final int sec = 45 + (i % 6) * 20;
            final boolean permanent = (i % 10 == 0); // every 10th is permanent
            final int ii = i;
            String id = "mega_morph_" + i;
            FateMode min = (i % 3 == 0) ? FateMode.CHAOS : FateMode.ADVENTURE;
            reg(ChoiceScope.PERSONAL, id, "Морф-рулетка #" + (i + 1), permanent ? "Постоянный морф. Откат ищи у судьбы." : "Временное превращение с бонусом.",
                    ChoiceCategory.CHAOS, min, 0, List.of(
                            opt("morph_do_" + i, "Стать " + mobs[mi][1], (permanent ? "Постоянно: " : "На " + sec + " сек: ") + mobs[mi][1] + " + случайный бонус.", permanent ? ChoiceRarity.RARE : ChoiceRarity.UNCOMMON, ctx -> {
                                for (ServerPlayer p : ctx.players()) {
                                    if (permanent) {
                                        PermanentEffectManager.applyPermanentMorph(p.serverLevel(), p, mobs[mi][0], mobs[mi][1]);
                                    } else {
                                        DonkeyCurseManager.cursePlayerAs(p.serverLevel(), p, sec, mobs[mi][0], mobs[mi][1]);
                                    }
                                    // side bonus
                                    MobEffect[] bonuses = {MobEffects.MOVEMENT_SPEED, MobEffects.JUMP, MobEffects.DAMAGE_RESISTANCE, MobEffects.DAMAGE_BOOST, MobEffects.REGENERATION, MobEffects.LUCK};
                                    p.addEffect(new MobEffectInstance(bonuses[ii % bonuses.length], 20 * sec, 0));
                                }
                                broadcast(ctx, "Морф-рулетка: " + mobs[mi][1] + (permanent ? " (постоянно)!" : "!"));
                            }),
                            opt("morph_refuse_" + i, "Отказаться", "Нет превращению. Получишь еду и немного опыта.", ChoiceRarity.COMMON, ctx -> {
                                giveAll(ctx, new ItemStack(Items.COOKED_BEEF, 6));
                                for (ServerPlayer p : ctx.players()) p.giveExperiencePoints(40);
                                broadcast(ctx, "Превращение отклонено. Скучно, но сытно.");
                            })
                    ));
        }
    }

    private static void registerBodyRoulette() {
        BodyModifierManager.BodyMod[] mods = BodyModifierManager.BodyMod.values();
        for (int i = 0; i < 80; i++) {
            final BodyModifierManager.BodyMod mod = mods[i % mods.length];
            final int sec = 60 + (i % 5) * 30;
            final boolean permanent = (i % 12 == 0);
            String id = "mega_body_" + i;
            reg(ChoiceScope.PERSONAL, id, "Телесная рулетка #" + (i + 1), "Судьба меняет тело.",
                    ChoiceCategory.CHAOS, (i % 2 == 0) ? FateMode.ADVENTURE : FateMode.CHAOS, 0, List.of(
                            opt("body_take_" + i, mod.label, (permanent ? "Постоянно: " : "На " + sec + " сек: ") + mod.label + ".", permanent ? ChoiceRarity.RARE : ChoiceRarity.UNCOMMON, ctx -> {
                                for (ServerPlayer p : ctx.players()) {
                                    if (permanent) {
                                        PermanentEffectManager.applyPermanentBody(p.serverLevel(), p, mod);
                                    } else {
                                        BodyModifierManager.apply(p.serverLevel(), p, mod, sec);
                                    }
                                }
                                broadcast(ctx, "Тело изменено: " + mod.label + (permanent ? " (постоянно)." : "."));
                            }),
                            opt("body_skip_" + i, "Оставить тело", "Отказ от изменения + небольшой бафф.", ChoiceRarity.COMMON, ctx -> {
                                addEffectAll(ctx, MobEffects.DAMAGE_RESISTANCE, 20 * 30, 0);
                                giveAll(ctx, new ItemStack(Items.GOLDEN_CARROT, 2));
                                broadcast(ctx, "Тело оставили в покое. Пока.");
                            })
                    ));
        }
    }

    private static void registerWorldMayhem() {
        for (int i = 0; i < 100; i++) {
            final int idx = i;
            String id = "mega_world_" + i;
            FateMode min = (i % 3 == 0) ? FateMode.CHAOS : FateMode.ADVENTURE;
            ChoiceScope scope = (i % 2 == 0) ? ChoiceScope.GLOBAL : ChoiceScope.PERSONAL;
            reg(scope, id, "Мировая рулетка #" + (i + 1), "Судьба крутит мир как ручку громкости.",
                    ChoiceCategory.WORLD_RULE, min, 0, List.of(
                            opt("world_a_" + i, pickWorldNameA(i), pickWorldDescA(i), ChoiceRarity.UNCOMMON, ctx -> {
                                applyWorldA(ctx, idx);
                            }),
                            opt("world_b_" + i, pickWorldNameB(i), pickWorldDescB(i), ChoiceRarity.UNCOMMON, ctx -> {
                                applyWorldB(ctx, idx);
                            })
                    ));
        }
    }

    private static String pickWorldNameA(int i) {
        String[] a = {"День/Ночь","Погода","Телепорт","Небо","Гравитация шутит","Разброс","Тишина перед бурей","Рывок"};
        return a[i % a.length];
    }
    private static String pickWorldNameB(int i) {
        String[] a = {"Комбо погоды","Комбо времени","Притяжение спавна","Случайный прыжок","Хаос-смена","Лут и дождь","Солнечный бафф","Ночной риск"};
        return a[i % a.length];
    }
    private static String pickWorldDescA(int i) {
        String[] a = {"Сменить время и дать бафф.","Поменять погоду и выдать предмет.","Телепортировать рядом и дать скорость.","Подкинуть вверх с медленным падением.","Левитация на пару секунд.","Разброс игроков по округе.","Ясная погода + еда.","Скорость + прыжок."};
        return a[i % a.length];
    }
    private static String pickWorldDescB(int i) {
        String[] a = {"Погода + эффект.","Время + награда.","Всех к спавну/точке.","Случайный телепорт.","Смена времени, погоды и баффа.","Дождь и лут.","Ясно и реген.","Ночь и сила."};
        return a[i % a.length];
    }

    private static void applyWorldA(ChoiceContext ctx, int i) {
        ServerLevel level = ctx.level();
        int mode = i % 8;
        switch (mode) {
            case 0 -> { level.setDayTime(i % 2 == 0 ? 6000 : 18000); addEffectAll(ctx, MobEffects.NIGHT_VISION, 20 * 120, 0); broadcast(ctx, "Судьба крутанула время."); }
            case 1 -> { if (i % 2 == 0) level.setWeatherParameters(0, 20 * 60 * 5, true, true); else level.setWeatherParameters(20 * 60 * 10, 0, false, false); giveAll(ctx, new ItemStack(Items.WATER_BUCKET, 1)); broadcast(ctx, "Погода переключена."); }
            case 2 -> { for (ServerPlayer p : ctx.players()) { BlockPos pos = randomNearby(level, p.blockPosition(), 20 + (i % 5) * 10); p.teleportTo(level, pos.getX()+0.5, pos.getY(), pos.getZ()+0.5, p.getYRot(), p.getXRot()); p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 20*60, 1)); } broadcast(ctx, "Телепорт-рывок!"); }
            case 3 -> { for (ServerPlayer p : ctx.players()) { p.push(0, 1.2 + (i % 3) * 0.2, 0); p.hurtMarked = true; p.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 20*15, 0)); } broadcast(ctx, "В небо!"); }
            case 4 -> { addEffectAll(ctx, MobEffects.LEVITATION, 20 * 3, 0); addEffectAll(ctx, MobEffects.SLOW_FALLING, 20 * 20, 0); broadcast(ctx, "Гравитация пошутила."); }
            case 5 -> { for (ServerPlayer p : ctx.players()) { BlockPos pos = randomNearby(level, p.blockPosition(), 60); p.teleportTo(level, pos.getX()+0.5, pos.getY(), pos.getZ()+0.5, p.getYRot(), p.getXRot()); } broadcast(ctx, "Разброс по местности!"); }
            case 6 -> { level.setWeatherParameters(20 * 60 * 10, 0, false, false); giveAll(ctx, new ItemStack(Items.COOKED_BEEF, 4)); broadcast(ctx, "Тишина и еда. Подозрительно."); }
            default -> { addEffectAll(ctx, MobEffects.MOVEMENT_SPEED, 20 * 60, 1); addEffectAll(ctx, MobEffects.JUMP, 20 * 60, 1); broadcast(ctx, "Рывок судьбы!"); }
        }
    }

    private static void applyWorldB(ChoiceContext ctx, int i) {
        ServerLevel level = ctx.level();
        int mode = i % 8;
        switch (mode) {
            case 0 -> { level.setWeatherParameters(0, 20 * 60 * 4, true, i % 2 == 0); addEffectAll(ctx, MobEffects.DAMAGE_RESISTANCE, 20 * 60, 0); broadcast(ctx, "Погода-комбо."); }
            case 1 -> { level.setDayTime(i % 2 == 0 ? 12000 : 0); giveAll(ctx, new ItemStack(Items.IRON_INGOT, 6)); broadcast(ctx, "Время-комбо + ресурсы."); }
            case 2 -> { BlockPos sp = level.getSharedSpawnPos(); for (ServerPlayer p : ctx.players()) p.teleportTo(level, sp.getX()+0.5, sp.getY()+1, sp.getZ()+0.5, p.getYRot(), p.getXRot()); broadcast(ctx, "Всех к спавну!"); }
            case 3 -> { for (ServerPlayer p : ctx.players()) { BlockPos pos = randomNearby(level, p.blockPosition(), 10 + (i % 10)); p.teleportTo(level, pos.getX()+0.5, pos.getY(), pos.getZ()+0.5, p.getYRot(), p.getXRot()); } broadcast(ctx, "Маленький хаос-телепорт."); }
            case 4 -> { level.setDayTime(i % 2 == 0 ? 18000 : 1000); level.setWeatherParameters(0, 20 * 60 * 2, i % 2 == 0, false); addEffectAll(ctx, MobEffects.MOVEMENT_SPEED, 20 * 45, 0); broadcast(ctx, "Хаос-смена мира."); }
            case 5 -> { level.setWeatherParameters(0, 20 * 60 * 3, true, false); giveAll(ctx, new ItemStack(Items.GOLD_INGOT, 4)); broadcast(ctx, "Дождь и золото."); }
            case 6 -> { level.setWeatherParameters(20 * 60 * 10, 0, false, false); addEffectAll(ctx, MobEffects.REGENERATION, 20 * 10, 0); broadcast(ctx, "Солнечный бафф."); }
            default -> { level.setDayTime(18000); addEffectAll(ctx, MobEffects.DAMAGE_BOOST, 20 * 90, 0); addEffectAll(ctx, MobEffects.NIGHT_VISION, 20 * 90, 0); broadcast(ctx, "Ночь. Риск. Сила."); }
        }
    }

    private static void registerMobMayhem() {
        EntityType<?>[] mobs = {
                EntityType.ZOMBIE, EntityType.SKELETON, EntityType.SPIDER, EntityType.CREEPER, EntityType.WITCH,
                EntityType.SLIME, EntityType.PHANTOM, EntityType.DROWNED, EntityType.HUSK, EntityType.STRAY,
                EntityType.ENDERMAN, EntityType.PILLAGER, EntityType.CAVE_SPIDER, EntityType.MAGMA_CUBE, EntityType.BLAZE,
                EntityType.SILVERFISH, EntityType.VEX, EntityType.GUARDIAN
        };
        String[] names = {"зомби","скелеты","пауки","криперы","ведьма","слизни","фантомы","утопленники","хаски","зимогоры","эндермен","пилладжер","пещерные пауки","магмовые кубы","блейз","чешуйницы","вексы","страж"};
        for (int i = 0; i < 80; i++) {
            final int mi = i % mobs.length;
            final int count = 1 + (i % 3);
            String id = "mega_mob_" + i;
            FateMode min = (i % 4 == 0) ? FateMode.CHAOS : FateMode.ADVENTURE;
            reg(ChoiceScope.GLOBAL, id, "Моб-рулетка #" + (i + 1) + ": " + names[mi], "Сражайся или откупиcь.",
                    ChoiceCategory.EVENT, min, 0, List.of(
                            opt("mob_fight_" + i, "Принять бой", "Спавн: " + names[mi] + " x" + count + ", но и награда.", ChoiceRarity.UNCOMMON, ctx -> {
                                for (ServerPlayer p : ctx.players()) {
                                    for (int k = 0; k < count; k++) spawnOne(ctx.level(), mobs[mi], p.blockPosition(), 5);
                                    p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 20 * 45, 0));
                                }
                                giveAll(ctx, new ItemStack(Items.IRON_INGOT, 3));
                                broadcast(ctx, "Волна: " + names[mi] + "!");
                            }),
                            opt("mob_pay_" + i, "Откупиться", "Без боя, но даёшь судьбе немного своего (голод/слабость) и получаешь хлеб.", ChoiceRarity.COMMON, ctx -> {
                                addEffectAll(ctx, MobEffects.HUNGER, 20 * 20, 0);
                                giveAll(ctx, new ItemStack(Items.BREAD, 8));
                                broadcast(ctx, "Откуп принят. " + capitalize(names[mi]) + " сегодня отдыхают.");
                            })
                    ));
        }
    }

    private static void registerPermanentTemptations() {
        String[][] mobs = {
                {"minecraft:cat","КОТ"}, {"minecraft:fox","ЛИСА"}, {"minecraft:pig","СВИНЬЯ"}, {"minecraft:frog","ЛЯГУШКА"},
                {"minecraft:chicken","КУРИЦА"}, {"minecraft:bee","ПЧЕЛА"}, {"minecraft:rabbit","КРОЛИК"}, {"minecraft:axolotl","АКСОЛОТЛЬ"},
                {"minecraft:goat","КОЗЁЛ"}, {"minecraft:parrot","ПОПУГАЙ"}
        };
        for (int i = 0; i < 80; i++) {
            final int mi = i % mobs.length;
            final int ii = i;
            String id = "mega_perm_" + i;
            FateMode min = (i % 3 == 0) ? FateMode.CHAOS : FateMode.ADVENTURE;
            reg(ChoiceScope.PERSONAL, id, "Вечный выбор #" + (i + 1), "Иногда судьба ставит метку надолго.",
                    (i % 2 == 0) ? ChoiceCategory.MEME : ChoiceCategory.CHAOS, min, 0, List.of(
                            opt("perm_yes_" + i, "Принять метку", "Постоянный эффект/форма: " + mobs[mi][1] + " (откат потом возможен).", ChoiceRarity.RARE, ctx -> {
                                for (ServerPlayer p : ctx.players()) {
                                    if (ii % 2 == 0) {
                                        PermanentEffectManager.applyPermanentMorph(p.serverLevel(), p, mobs[mi][0], mobs[mi][1]);
                                    } else {
                                        BodyModifierManager.BodyMod mod = BodyModifierManager.BodyMod.values()[ii % BodyModifierManager.BodyMod.values().length];
                                        PermanentEffectManager.applyPermanentBody(p.serverLevel(), p, mod);
                                    }
                                }
                                broadcast(ctx, "Постоянная метка судьбы наложена.");
                            }),
                            opt("perm_no_" + i, "Отказаться", "Отказ от метки + временный бафф.", ChoiceRarity.COMMON, ctx -> {
                                addEffectAll(ctx, MobEffects.LUCK, 20 * 120, 0);
                                addEffectAll(ctx, MobEffects.REGENERATION, 20 * 10, 0);
                                broadcast(ctx, "Метка отклонена. Удача на твоей стороне.");
                            })
                    ));
        }
    }

    private static void registerMemeGifts() {
        ItemStack[] gifts = {
                new ItemStack(Items.SLIME_BALL, 8), new ItemStack(Items.BELL, 1), new ItemStack(Items.HONEY_BOTTLE, 3),
                new ItemStack(Items.GOAT_HORN, 1), new ItemStack(Items.FIREWORK_ROCKET, 12), new ItemStack(Items.DIRT, 32),
                new ItemStack(Items.COBBLESTONE, 32), new ItemStack(Items.BREAD, 10), new ItemStack(Items.SNOWBALL, 16),
                new ItemStack(Items.EGG, 16), new ItemStack(Items.GOLD_NUGGET, 16), new ItemStack(Items.IRON_NUGGET, 32),
                new ItemStack(Items.STICK, 32), new ItemStack(Items.POPPY, 8), new ItemStack(Items.DEAD_BUSH, 8),
                new ItemStack(Items.FEATHER, 16), new ItemStack(Items.LEATHER, 8), new ItemStack(Items.MILK_BUCKET, 1),
                new ItemStack(Items.CARROT, 16), new ItemStack(Items.BAKED_POTATO, 16)
        };
        String[] names = {"слизь","колокол","мёд","рог","фейерверки","грязь","булыжник","хлеб","снежки","яйца","золотые кусочки","железные кусочки","палки","маки","сухие кусты","перья","кожа","молоко","морковь","картошка"};
        for (int i = 0; i < 120; i++) {
            final int gi = i % gifts.length;
            final int ii = i;
            String id = "mega_meme_" + i;
            FateMode min = (i % 5 == 0) ? FateMode.CHAOS : FateMode.CLASSIC;
            ChoiceScope scope = (i % 2 == 0) ? ChoiceScope.PERSONAL : ChoiceScope.GLOBAL;
            reg(scope, id, "Мем-подарок #" + (i + 1), "Судьба дарит странное, но с характером.",
                    ChoiceCategory.FUN, min, 0, List.of(
                            opt("meme_take_" + i, "Взять " + names[gi], "Получишь " + names[gi] + " и случайный мелкий эффект.", ChoiceRarity.COMMON, ctx -> {
                                giveAll(ctx, gifts[gi].copy());
                                MobEffect[] e = {MobEffects.MOVEMENT_SPEED, MobEffects.JUMP, MobEffects.LUCK, MobEffects.HUNGER, MobEffects.GLOWING, MobEffects.WEAKNESS};
                                addEffectAll(ctx, e[ii % e.length], 20 * (20 + (ii % 4) * 10), 0);
                                broadcast(ctx, "Мем-подарок: " + names[gi] + ".");
                            }),
                            opt("meme_swap_" + i, "Обменять на хаос", "Нет подарка, зато маленькое случайное событие.", ChoiceRarity.UNCOMMON, ctx -> {
                                int roll = ii % 4;
                                if (roll == 0) { for (ServerPlayer p : ctx.players()) p.push(0, 0.8, 0); pHurt(ctx); addEffectAll(ctx, MobEffects.SLOW_FALLING, 20*10, 0); broadcast(ctx, "Обмен на хаос: подброс!"); }
                                else if (roll == 1) { addEffectAll(ctx, MobEffects.MOVEMENT_SPEED, 20*45, 1); broadcast(ctx, "Обмен на хаос: скорость!"); }
                                else if (roll == 2) { for (ServerPlayer p : ctx.players()) spawnOne(ctx.level(), EntityType.CHICKEN, p.blockPosition(), 3); broadcast(ctx, "Обмен на хаос: куры!"); }
                                else { giveAll(ctx, new ItemStack(Items.IRON_INGOT, 2)); broadcast(ctx, "Обмен на хаос... а выпало железо. Ладно."); }
                            })
                    ));
        }
    }

    private static void registerRiskyContracts() {
        for (int i = 0; i < 100; i++) {
            final int idx = i;
            String id = "mega_contract_" + i;
            FateMode min = (i % 3 == 0) ? FateMode.CHAOS : FateMode.ADVENTURE;
            reg(ChoiceScope.GLOBAL, id, "Риск-контракт #" + (i + 1), "Большая награда или большая проблема.",
                    ChoiceCategory.CHAOS, min, 0, List.of(
                            opt("contract_risk_" + i, "Рискнуть", "Шанс/эффект случайный: награда или наказание.", ChoiceRarity.RARE, ctx -> {
                                int roll = (idx + (int)(ctx.level().getGameTime() % 7)) % 5;
                                switch (roll) {
                                    case 0 -> { giveAll(ctx, new ItemStack(Items.DIAMOND, 2)); broadcast(ctx, "Контракт выигран: алмазы!"); soundAll(ctx, SoundEvents.PLAYER_LEVELUP, 0.8f, 1.2f); }
                                    case 1 -> { addEffectAll(ctx, MobEffects.REGENERATION, 20*15, 1); addEffectAll(ctx, MobEffects.ABSORPTION, 20*60, 1); broadcast(ctx, "Контракт выигран: баффы!"); }
                                    case 2 -> { for (ServerPlayer p : ctx.players()) { p.addEffect(new MobEffectInstance(MobEffects.POISON, 20*10, 0)); } giveAll(ctx, new ItemStack(Items.GOLD_INGOT, 8)); broadcast(ctx, "Контракт спорный: золото, но яд."); }
                                    case 3 -> { for (ServerPlayer p : ctx.players()) spawnOne(ctx.level(), EntityType.ZOMBIE, p.blockPosition(), 4); broadcast(ctx, "Контракт проигран: зомби!"); }
                                    default -> { for (ServerPlayer p : ctx.players()) { p.addEffect(new MobEffectInstance(MobEffects.LEVITATION, 20*4, 0)); p.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 20*15, 0)); } broadcast(ctx, "Контракт странный: полёт!"); }
                                }
                            }),
                            opt("contract_safe_" + i, "Не рисковать", "Стабильная награда без хаоса.", ChoiceRarity.COMMON, ctx -> {
                                giveAll(ctx, new ItemStack(Items.COOKED_BEEF, 6), new ItemStack(Items.IRON_INGOT, 2));
                                broadcast(ctx, "Без риска. Но и без легенды.");
                            })
                    ));
        }
    }

    // ----------------- helpers -----------------
    private static void reg(ChoiceScope scope, String id, String title, String desc, ChoiceCategory cat, FateMode minMode, int minMinutes, List<ChoiceOption> options) {
        ChoiceRegistry.register(new ChoiceEvent(id, title, desc, cat, minMode, minMinutes, options, scope));
    }

    private static ChoiceOption opt(String id, String title, String desc, ChoiceRarity rarity, ChoiceEffect effect) {
        return new ChoiceOption(id, title, desc, rarity, effect);
    }

    private static void addEffectAll(ChoiceContext ctx, MobEffect effect, int ticks, int amp) {
        for (ServerPlayer p : ctx.players()) p.addEffect(new MobEffectInstance(effect, ticks, amp));
    }

    private static void giveAll(ChoiceContext ctx, ItemStack... stacks) {
        for (ServerPlayer p : ctx.players()) {
            for (ItemStack stack : stacks) {
                ItemStack copy = stack.copy();
                boolean added = p.getInventory().add(copy);
                if (!added || !copy.isEmpty()) {
                    p.drop(copy, false);
                }
            }
        }
    }

    private static void broadcast(ChoiceContext ctx, String msg) {
        Component c = Component.literal("§d[Судьба] §f" + msg);
        for (ServerPlayer p : ctx.players()) p.displayClientMessage(c, false);
    }

    private static void soundAll(ChoiceContext ctx, net.minecraft.sounds.SoundEvent sound, float vol, float pitch) {
        for (ServerPlayer p : ctx.players()) p.playNotifySound(sound, SoundSource.MASTER, vol, pitch);
    }

    private static void pHurt(ChoiceContext ctx) {
        for (ServerPlayer p : ctx.players()) p.hurtMarked = true;
    }

    private static void spawnOne(ServerLevel level, EntityType<?> type, BlockPos origin, int radius) {
        var e = type.create(level);
        if (e == null) return;
        BlockPos pos = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, origin.offset(level.random.nextInt(radius * 2 + 1) - radius, 0, level.random.nextInt(radius * 2 + 1) - radius));
        e.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, level.random.nextFloat() * 360f, 0);
        if (e instanceof Mob mob) {
            // no-op, but keeps type usable
        }
        level.addFreshEntity(e);
    }

    private static BlockPos randomNearby(ServerLevel level, BlockPos origin, int radius) {
        int dx = level.random.nextInt(radius * 2 + 1) - radius;
        int dz = level.random.nextInt(radius * 2 + 1) - radius;
        BlockPos target = origin.offset(dx, 0, dz);
        return level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, target);
    }

    private static String capitalize(String s) {
        if (s == null || s.isEmpty()) return s;
        return s.substring(0, 1).toUpperCase() + s.substring(1);
    }
}
