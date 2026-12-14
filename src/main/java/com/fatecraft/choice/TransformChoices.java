package com.fatecraft.choice;

import com.fatecraft.core.FateMode;
import com.fatecraft.donkey.DonkeyCurseManager;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.List;
import java.util.Random;

public final class TransformChoices {
    private static final Random R = new Random();

    private TransformChoices() {}

    public static void registerAll() {
        // ===== TRANSFORMATIONS (literal visual morph + ride + effects) =====
        morphCurse("morph_pig", "Свинячья судьба", "На 2 минуты ты свинья. Буквально. Хрюкай и терпи.", "minecraft:pig", "СВИНЬЯ", 120, FateMode.CLASSIC,
                new ChoiceOption("accept_pig", "Принять свинство", "Стань свиньёй на 2 минуты (визуально + эффекты). Зато морковка.", ChoiceRarity.UNCOMMON, ctx -> {
                    for (ServerPlayer p : ctx.players()) {
                        DonkeyCurseManager.cursePlayerAs(p.serverLevel(), p, 120, "minecraft:pig", "СВИНЬЯ");
                        p.addItem(new ItemStack(Items.CARROT, 8));
                    }
                    ctx.broadcast("§d[WTFate] §fКто-то стал свиньёй. Хрю.");
                }),
                new ChoiceOption("refuse_pig", "Не хрюкать", "Отказ от превращения. Получишь просто картошку.", ChoiceRarity.COMMON, ctx -> {
                    give(ctx, new ItemStack(Items.POTATO, 8));
                    ctx.broadcast("§7[WTFate] §fСвинство отменено. Скучно.");
                }));

        morphCurse("morph_chicken", "Куриный обряд", "Ты превращаешься в курицу. Яйца не обещаем, но хаос да.", "minecraft:chicken", "КУРИЦА", 120, FateMode.CLASSIC,
                new ChoiceOption("be_chicken", "Стать курицей", "Курица на 2 минуты + медленное падение.", ChoiceRarity.UNCOMMON, ctx -> {
                    for (ServerPlayer p : ctx.players()) {
                        DonkeyCurseManager.cursePlayerAs(p.serverLevel(), p, 120, "minecraft:chicken", "КУРИЦА");
                        p.addItem(new ItemStack(Items.FEATHER, 4));
                        p.addItem(new ItemStack(Items.EGG, 2));
                    }
                    ctx.broadcast("§e[WTFate] §fКо-ко-ко! Кто-то теперь курица.");
                }),
                new ChoiceOption("chicken_friend", "Призвать куриц", "Не превращаться, а призвать куриц вокруг.", ChoiceRarity.COMMON, ctx -> {
                    for (ServerPlayer p : ctx.players()) {
                        for (int i = 0; i < 5; i++) {
                            var c = EntityType.CHICKEN.create(p.serverLevel());
                            if (c != null) { c.moveTo(p.getX() + R.nextInt(3)-1, p.getY(), p.getZ() + R.nextInt(3)-1, p.getYRot(), 0); p.serverLevel().addFreshEntity(c); }
                        }
                    }
                    ctx.broadcast("§e[WTFate] §fКуриная армия прибыла.");
                }));

        morphCurse("morph_cow", "Коровий режим", "Стань коровой. Мууу.", "minecraft:cow", "КОРОВА", 120, FateMode.CLASSIC,
                new ChoiceOption("be_cow", "Мууу", "Коровье превращение на 2 минуты + молоко.", ChoiceRarity.COMMON, ctx -> {
                    for (ServerPlayer p : ctx.players()) {
                        DonkeyCurseManager.cursePlayerAs(p.serverLevel(), p, 120, "minecraft:cow", "КОРОВА");
                        p.addItem(new ItemStack(Items.MILK_BUCKET));
                    }
                    ctx.broadcast("§f[WTFate] §fМууу. Судьба выбрала корову.");
                }),
                new ChoiceOption("milk_party", "Молочная вечеринка", "Без превращения, но всем молоко.", ChoiceRarity.COMMON, ctx -> {
                    give(ctx, new ItemStack(Items.MILK_BUCKET));
                    ctx.broadcast("§f[WTFate] §fМолоко для всех.");
                }));

        morphCurse("morph_goat", "Козлиная энергия", "Ты теперь козёл. Бодайся судьбой.", "minecraft:goat", "КОЗЁЛ", 150, FateMode.ADVENTURE,
                new ChoiceOption("be_goat", "Стать козлом", "Козёл на 2.5 минуты + сила/скорость.", ChoiceRarity.UNCOMMON, ctx -> {
                    for (ServerPlayer p : ctx.players()) {
                        DonkeyCurseManager.cursePlayerAs(p.serverLevel(), p, 150, "minecraft:goat", "КОЗЁЛ");
                        p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 20 * 60, 0));
                    }
                    ctx.broadcast("§e[WTFate] §fКозлиная энергия захватила сервер.");
                }),
                new ChoiceOption("goat_horn", "Только рог", "Без превращения, но получишь козлиный рог.", ChoiceRarity.RARE, ctx -> {
                    give(ctx, new ItemStack(Items.GOAT_HORN));
                    ctx.broadcast("§e[WTFate] §fРог получен. Бодайся аккуратно.");
                }));

        morphCurse("morph_frog", "Лягушачий апгрейд", "Ква-ква, теперь ты лягушка.", "minecraft:frog", "ЛЯГУШКА", 120, FateMode.CLASSIC,
                new ChoiceOption("be_frog", "Ква!", "Лягушка на 2 минуты + высокий прыжок.", ChoiceRarity.UNCOMMON, ctx -> {
                    for (ServerPlayer p : ctx.players()) {
                        DonkeyCurseManager.cursePlayerAs(p.serverLevel(), p, 120, "minecraft:frog", "ЛЯГУШКА");
                        p.addEffect(new MobEffectInstance(MobEffects.JUMP, 20 * 120, 4));
                    }
                    ctx.broadcast("§a[WTFate] §fКва! Лягушка в игре.");
                }),
                new ChoiceOption("slime_gift", "Слизь вместо лягушки", "Без превращения, но слизь в подарок.", ChoiceRarity.COMMON, ctx -> {
                    give(ctx, new ItemStack(Items.SLIME_BALL, 6));
                    ctx.broadcast("§a[WTFate] §fСлизистый компромисс.");
                }));

        morphCurse("morph_villager", "Житель на минималках", "Ты превращаешься в жителя. Хрм.", "minecraft:villager", "ЖИТЕЛЬ", 150, FateMode.CLASSIC,
                new ChoiceOption("be_villager", "Хрм...", "Житель на 2.5 минуты + изумруды.", ChoiceRarity.UNCOMMON, ctx -> {
                    for (ServerPlayer p : ctx.players()) {
                        DonkeyCurseManager.cursePlayerAs(p.serverLevel(), p, 150, "minecraft:villager", "ЖИТЕЛЬ");
                        p.addItem(new ItemStack(Items.EMERALD, 3));
                    }
                    ctx.broadcast("§2[WTFate] §fХрм. Кто-то стал жителем.");
                }),
                new ChoiceOption("trade_master", "Торгаш", "Без превращения, но изумруды и хлеб.", ChoiceRarity.COMMON, ctx -> {
                    give(ctx, new ItemStack(Items.EMERALD, 2), new ItemStack(Items.BREAD, 6));
                    ctx.broadcast("§2[WTFate] §fСделка века.");
                }));

        morphCurse("morph_zombie", "Зомбификация", "Ты зомби. Не кусай друзей (или кусай, мы не судим).", "minecraft:zombie", "ЗОМБИ", 90, FateMode.ADVENTURE,
                new ChoiceOption("be_zombie", "Стать зомби", "Зомби на 90 секунд. Сила, но голод.", ChoiceRarity.RARE, ctx -> {
                    for (ServerPlayer p : ctx.players()) {
                        DonkeyCurseManager.cursePlayerAs(p.serverLevel(), p, 90, "minecraft:zombie", "ЗОМБИ");
                        p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 20 * 90, 1));
                        p.addEffect(new MobEffectInstance(MobEffects.HUNGER, 20 * 45, 0));
                    }
                    ctx.broadcast("§2[WTFate] §fЗомби-апокалипсис начался с одного игрока.");
                }),
                new ChoiceOption("zombie_hunter", "Охотник на зомби", "Без превращения, но меч и зелье.", ChoiceRarity.UNCOMMON, ctx -> {
                    give(ctx, new ItemStack(Items.IRON_SWORD));
                    for (ServerPlayer p : ctx.players()) p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 20 * 60, 0));
                    ctx.broadcast("§a[WTFate] §fОхота на зомби открыта.");
                }));

        morphCurse("morph_creeper", "Крипер-момент", "Ты превращаешься в крипера. Тссс... не взрывайся.", "minecraft:creeper", "КРИПЕР", 60, FateMode.CHAOS,
                new ChoiceOption("be_creeper", "Тссс...", "Крипер на 60 секунд + скорость. Страшно смешно.", ChoiceRarity.RARE, ctx -> {
                    for (ServerPlayer p : ctx.players()) {
                        DonkeyCurseManager.cursePlayerAs(p.serverLevel(), p, 60, "minecraft:creeper", "КРИПЕР");
                        p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 20 * 60, 2));
                    }
                    ctx.broadcast("§a[WTFate] §fТсссс... кто-то стал крипером.");
                }),
                new ChoiceOption("creeper_loot", "Лут крипера", "Без превращения, порох и TNT.", ChoiceRarity.UNCOMMON, ctx -> {
                    give(ctx, new ItemStack(Items.GUNPOWDER, 8), new ItemStack(Items.TNT, 1));
                    ctx.broadcast("§a[WTFate] §fВзрывной подарок без взрыва.");
                }));

        morphCurse("morph_cat", "Кот судьбы", "Ты кот. Мяукай. Падай красиво.", "minecraft:cat", "КОТ", 150, FateMode.CLASSIC,
                new ChoiceOption("be_cat", "Мяу", "Кот на 2.5 минуты + прыжок + ночное зрение.", ChoiceRarity.UNCOMMON, ctx -> {
                    for (ServerPlayer p : ctx.players()) {
                        DonkeyCurseManager.cursePlayerAs(p.serverLevel(), p, 150, "minecraft:cat", "КОТ");
                        p.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 20 * 150, 0));
                        p.addEffect(new MobEffectInstance(MobEffects.JUMP, 20 * 150, 2));
                    }
                    ctx.broadcast("§d[WTFate] §fМяу. Кот приземлился на 4 лапы.");
                }),
                new ChoiceOption("cat_gift", "Рыбка", "Без превращения, но рыбка.", ChoiceRarity.COMMON, ctx -> {
                    give(ctx, new ItemStack(Items.COOKED_SALMON, 6));
                    ctx.broadcast("§d[WTFate] §fРыбка для бывшего кота.");
                }));

        morphCurse("morph_iron_golem", "Голем-режим", "Сталь, мощь, медлительность. Ты голем.", "minecraft:iron_golem", "ЖЕЛЕЗНЫЙ ГОЛЕМ", 90, FateMode.ADVENTURE,
                new ChoiceOption("be_golem", "Стать големом", "Железный голем на 90 секунд: очень стойкий, но медленный.", ChoiceRarity.RARE, ctx -> {
                    for (ServerPlayer p : ctx.players()) {
                        DonkeyCurseManager.cursePlayerAs(p.serverLevel(), p, 90, "minecraft:iron_golem", "ЖЕЛЕЗНЫЙ ГОЛЕМ");
                        p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 20 * 90, 1));
                        p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 20 * 90, 1));
                    }
                    ctx.broadcast("§7[WTFate] §fЖЕЛЕЗНЫЙ ГОЛЕМ В ЧАТЕ.");
                }),
                new ChoiceOption("iron_ingots", "Просто железо", "Без превращения, но железо.", ChoiceRarity.COMMON, ctx -> {
                    give(ctx, new ItemStack(Items.IRON_INGOT, 12));
                    ctx.broadcast("§7[WTFate] §fЖелезо без голема.");
                }));

        // ===== More combo events =====
        reg(ChoiceScope.PERSONAL, new ChoiceEvent(
                "morph_random_pack", "Случайное превращение", "Судьба выберет, кем ты станешь на минуту.",
                ChoiceCategory.CHAOS, FateMode.ADVENTURE, 0, List.of(
                        new ChoiceOption("random_morph", "Прими судьбу", "Случайное превращение (визуальное) + бафф.", ChoiceRarity.RARE, ctx -> {
                            String[] types = {"minecraft:pig","minecraft:cow","minecraft:chicken","minecraft:sheep","minecraft:goat","minecraft:frog","minecraft:cat","minecraft:villager"};
                            String[] names = {"СВИНЬЯ","КОРОВА","КУРИЦА","ОВЦА","КОЗЁЛ","ЛЯГУШКА","КОТ","ЖИТЕЛЬ"};
                            String chosen = "";
                            for (ServerPlayer p : ctx.players()) {
                                int i = R.nextInt(types.length);
                                chosen = names[i];
                                DonkeyCurseManager.cursePlayerAs(p.serverLevel(), p, 90, types[i], names[i]);
                                p.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 20 * 20, 0));
                            }
                            ctx.broadcast("§d[WTFate] §fСлучайное превращение! Теперь ты " + (chosen.isEmpty() ? "КТО-ТО" : chosen) + ".");
                        }),
                        new ChoiceOption("no_morph", "Остаться собой", "Скучный, но безопасный выбор.", ChoiceRarity.COMMON, ctx -> {
                            give(ctx, new ItemStack(Items.BREAD, 2));
                            ctx.broadcast("§7[WTFate] §fИгрок отказался превращаться.");
                        })
                ), ChoiceScope.PERSONAL));

        reg(ChoiceScope.GLOBAL, new ChoiceEvent(
                "morph_mass_chaos", "Зоопарк судьбы", "Все превращаются в случайных существ! Массовый хаос.",
                ChoiceCategory.CHAOS, FateMode.CHAOS, 0, List.of(
                        new ChoiceOption("zoo", "Открыть зоопарк", "Каждый игрок превращается в случайное существо на 90 секунд.", ChoiceRarity.LEGENDARY, ctx -> {
                            String[] types = {"minecraft:pig","minecraft:cow","minecraft:chicken","minecraft:sheep","minecraft:goat","minecraft:frog","minecraft:cat","minecraft:villager","minecraft:zombie","minecraft:donkey"};
                            String[] names = {"СВИНЬЯ","КОРОВА","КУРИЦА","ОВЦА","КОЗЁЛ","ЛЯГУШКА","КОТ","ЖИТЕЛЬ","ЗОМБИ","ОСЁЛ"};
                            for (ServerPlayer p : ctx.players()) {
                                int i = R.nextInt(types.length);
                                DonkeyCurseManager.cursePlayerAs(p.serverLevel(), p, 90, types[i], names[i]);
                            }
                            ctx.broadcast("§5[WTFate] §fЗООПАРК ОТКРЫТ! Все стали кем-то.");
                        }),
                        new ChoiceOption("farm_only", "Только ферма", "Все становятся мирными животными на 60 секунд.", ChoiceRarity.RARE, ctx -> {
                            String[] types = {"minecraft:pig","minecraft:cow","minecraft:chicken","minecraft:sheep"};
                            String[] names = {"СВИНЬЯ","КОРОВА","КУРИЦА","ОВЦА"};
                            for (ServerPlayer p : ctx.players()) {
                                int i = R.nextInt(types.length);
                                DonkeyCurseManager.cursePlayerAs(p.serverLevel(), p, 60, types[i], names[i]);
                            }
                            ctx.broadcast("§a[WTFate] §fФерма судьбы открыта.");
                        }),
                        new ChoiceOption("cancel_zoo", "Не надо", "Зоопарк отменён. Животные расстроены.", ChoiceRarity.COMMON, ctx -> {
                            ctx.broadcast("§7[WTFate] §fЗоопарк отменён. Наверное, к лучшему.");
                        })
                ), ChoiceScope.GLOBAL));

        // ===== more reward+punishment combos =====
        reg(ChoiceScope.PERSONAL, new ChoiceEvent(
                "combo_diamonds_blind", "Алмазы вслепую", "Алмазы есть. Глаз нет (временно).",
                ChoiceCategory.CHAOS, FateMode.ADVENTURE, 0, List.of(
                        new ChoiceOption("take", "Беру алмазы", "2 алмаза, но слепота на 30 секунд.", ChoiceRarity.RARE, ctx -> {
                            for (ServerPlayer p : ctx.players()) { p.addItem(new ItemStack(Items.DIAMOND, 2)); p.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 20*30, 0)); }
                            ctx.broadcast("§b[WTFate] §fАлмазы получены. Зрение потеряно (временно).");
                        }),
                        new ChoiceOption("skip", "Мне нужны глаза", "Отказ. Ничего не получаешь.", ChoiceRarity.COMMON, ctx -> { ctx.broadcast("§7[WTFate] §fЗрение дороже алмазов. Иногда."); })
                ), ChoiceScope.PERSONAL));

        reg(ChoiceScope.PERSONAL, new ChoiceEvent(
                "combo_netherite_slow", "Тяжёлый незерит", "Незеритовый слиток, но ты тяжелый как танк.",
                ChoiceCategory.CHAOS, FateMode.CHAOS, 0, List.of(
                        new ChoiceOption("take_heavy", "Взять слиток", "Незеритовый слиток + медлительность 2 минуты.", ChoiceRarity.LEGENDARY, ctx -> {
                            for (ServerPlayer p : ctx.players()) { p.addItem(new ItemStack(Items.NETHERITE_SCRAP)); p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 20*120, 2)); }
                            ctx.broadcast("§8[WTFate] §fНезерит тяжёлый. Буквально.");
                        }),
                        new ChoiceOption("leave", "Оставить", "Ничего.", ChoiceRarity.COMMON, ctx -> { ctx.broadcast("§7[WTFate] §fСлишком тяжело."); })
                ), ChoiceScope.PERSONAL));

        reg(ChoiceScope.PERSONAL, new ChoiceEvent(
                "combo_gapple_nausea", "Золотое яблоко с побочкой", "Сила есть, но желудок против.",
                ChoiceCategory.BUFF_DEBUFF, FateMode.CLASSIC, 0, List.of(
                        new ChoiceOption("eat", "Съесть", "Золотое яблоко + тошнота на 15 секунд.", ChoiceRarity.UNCOMMON, ctx -> {
                            for (ServerPlayer p : ctx.players()) { p.addItem(new ItemStack(Items.GOLDEN_APPLE)); p.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 20*15, 0)); }
                            ctx.broadcast("§e[WTFate] §fЗолотое яблоко пошло не по плану.");
                        }),
                        new ChoiceOption("no", "Не рисковать", "Обычное яблоко.", ChoiceRarity.COMMON, ctx -> { give(ctx, new ItemStack(Items.APPLE)); })
                ), ChoiceScope.PERSONAL));

        reg(ChoiceScope.PERSONAL, new ChoiceEvent(
                "combo_pearl_damage", "Эндер-жертва", "Жемчуг края ценой здоровья.",
                ChoiceCategory.TELEPORT, FateMode.ADVENTURE, 0, List.of(
                        new ChoiceOption("take_pearl", "Взять жемчуг", "2 эндер-жемчуга, но потеряешь 2 сердца.", ChoiceRarity.UNCOMMON, ctx -> {
                            for (ServerPlayer p : ctx.players()) { p.addItem(new ItemStack(Items.ENDER_PEARL, 2)); p.setHealth(Math.max(2.0f, p.getHealth() - 4.0f)); }
                            ctx.broadcast("§5[WTFate] §fЖемчуг получен. Кровь тоже.");
                        }),
                        new ChoiceOption("no_pearl", "Не надо", "Никакого жемчуга.", ChoiceRarity.COMMON, ctx -> { ctx.broadcast("§7[WTFate] §fТелепортация отменена."); })
                ), ChoiceScope.PERSONAL));

        reg(ChoiceScope.GLOBAL, new ChoiceEvent(
                "world_moon_gravity", "Лунная гравитация", "Всем прыжок и медленное падение. Мир стал луной.",
                ChoiceCategory.EVENT, FateMode.ADVENTURE, 0, List.of(
                        new ChoiceOption("moon", "Включить луну", "Прыгучесть V + медленное падение на 90 секунд всем.", ChoiceRarity.RARE, ctx -> {
                            for (ServerPlayer p : ctx.players()) { p.addEffect(new MobEffectInstance(MobEffects.JUMP, 20*90, 4)); p.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 20*90, 0)); }
                            ctx.broadcast("§b[WTFate] §fЛунная гравитация активирована!");
                        }),
                        new ChoiceOption("earth", "Оставить Землю", "Никаких изменений.", ChoiceRarity.COMMON, ctx -> { ctx.broadcast("§7[WTFate] §fГравитация осталась скучной."); })
                ), ChoiceScope.GLOBAL));

        reg(ChoiceScope.GLOBAL, new ChoiceEvent(
                "world_darkness_party", "Вечеринка в темноте", "Свет выключен. Нервы включены.",
                ChoiceCategory.EVENT, FateMode.CHAOS, 0, List.of(
                        new ChoiceOption("darkness", "Выключить свет", "Слепота всем на 20 секунд + факелы в подарок.", ChoiceRarity.UNCOMMON, ctx -> {
                            for (ServerPlayer p : ctx.players()) p.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 20*20, 0));
                            give(ctx, new ItemStack(Items.TORCH, 16));
                            ctx.broadcast("§8[WTFate] §fКто выключил свет?!");
                        }),
                        new ChoiceOption("glow", "Светимся сами", "Светящийся эффект всем на 2 минуты.", ChoiceRarity.COMMON, ctx -> {
                            for (ServerPlayer p : ctx.players()) p.addEffect(new MobEffectInstance(MobEffects.GLOWING, 20*120, 0));
                            ctx.broadcast("§e[WTFate] §fТеперь вы лампочки.");
                        })
                ), ChoiceScope.GLOBAL));

        reg(ChoiceScope.PERSONAL, new ChoiceEvent(
                "personal_berserk", "Берсерк", "Сила ценой защиты.",
                ChoiceCategory.BUFF_DEBUFF, FateMode.ADVENTURE, 0, List.of(
                        new ChoiceOption("rage", "Впасть в ярость", "Сила II и скорость, но получаешь больше урона (слабая броня по ощущениям).", ChoiceRarity.RARE, ctx -> {
                            for (ServerPlayer p : ctx.players()) { p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 20*90, 1)); p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 20*90, 1)); p.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 20*10, 0)); p.setHealth(Math.max(2.0f, p.getHealth()-2.0f)); }
                            ctx.broadcast("§c[WTFate] §fБерсерк активирован.");
                        }),
                        new ChoiceOption("calm", "Остаться спокойным", "Регенерация и сопротивление.", ChoiceRarity.COMMON, ctx -> {
                            for (ServerPlayer p : ctx.players()) { p.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 20*30, 0)); p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 20*60, 0)); }
                            ctx.broadcast("§a[WTFate] §fСпокойствие — тоже сила.");
                        })
                ), ChoiceScope.PERSONAL));

        reg(ChoiceScope.PERSONAL, new ChoiceEvent(
                "personal_glass_cannon_extreme", "Стеклянная пушка 2.0", "Ещё больше урона. Ещё меньше шансов выжить.",
                ChoiceCategory.CHAOS, FateMode.CHAOS, 0, List.of(
                        new ChoiceOption("max_damage", "Максимальный урон", "Сила III на 60с, но 1 сердце здоровья.", ChoiceRarity.LEGENDARY, ctx -> {
                            for (ServerPlayer p : ctx.players()) { p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 20*60, 2)); p.setHealth(2.0f); }
                            ctx.broadcast("§4[WTFate] §fСТЕКЛЯННАЯ ПУШКА. 1 СЕРДЦЕ. УДАЧИ.");
                        }),
                        new ChoiceOption("nope", "Я люблю жизнь", "Маленькая регенерация.", ChoiceRarity.COMMON, ctx -> {
                            for (ServerPlayer p : ctx.players()) p.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 20*15, 0));
                            ctx.broadcast("§a[WTFate] §fЖизнь выбрана. Хороший выбор.");
                        })
                ), ChoiceScope.PERSONAL));

        reg(ChoiceScope.GLOBAL, new ChoiceEvent(
                "world_random_weather_curse", "Погодная рулетка", "Небо тоже играет в WTFate.",
                ChoiceCategory.WORLD_RULE, FateMode.CLASSIC, 0, List.of(
                        new ChoiceOption("sun", "Солнце", "Чистое небо на 5 минут.", ChoiceRarity.COMMON, ctx -> { ctx.level().setWeatherParameters(20*60*5, 0, false, false); ctx.broadcast("§e[WTFate] §fСолнце включено."); }),
                        new ChoiceOption("rain", "Дождь", "Дождь на 3 минуты.", ChoiceRarity.COMMON, ctx -> { ctx.level().setWeatherParameters(0, 20*60*3, true, false); ctx.broadcast("§9[WTFate] §fДождь пошёл."); }),
                        new ChoiceOption("storm", "Гроза", "Гроза на 2 минуты. Эпично.", ChoiceRarity.UNCOMMON, ctx -> { ctx.level().setWeatherParameters(0, 20*60*2, true, true); ctx.broadcast("§b[WTFate] §fГРОЗА!"); })
                ), ChoiceScope.GLOBAL));

        // ===== More transformations =====
        morphCurse("morph_sheep", "Овечья жизнь", "Ты овца. Беее.", "minecraft:sheep", "ОВЦА", 120, FateMode.CLASSIC,
                new ChoiceOption("be_sheep", "Беее", "Овца на 2 минуты + шерсть.", ChoiceRarity.COMMON, ctx -> {
                    for (ServerPlayer p : ctx.players()) { DonkeyCurseManager.cursePlayerAs(p.serverLevel(), p, 120, "minecraft:sheep", "ОВЦА"); p.addItem(new ItemStack(Items.WHITE_WOOL, 4)); }
                    ctx.broadcast("§f[WTFate] §fБеее. Овца в здании.");
                }),
                new ChoiceOption("shear", "Постричься", "Без превращения, но шерсть есть.", ChoiceRarity.COMMON, ctx -> { give(ctx, new ItemStack(Items.WHITE_WOOL, 8)); ctx.broadcast("§f[WTFate] §fСтрижка без превращения."); }));

        morphCurse("morph_bee", "Пчелиный гул", "Ты пчела. Жужжи.", "minecraft:bee", "ПЧЕЛА", 90, FateMode.CLASSIC,
                new ChoiceOption("be_bee", "Жужжать", "Пчела на 90 секунд + медленное падение.", ChoiceRarity.UNCOMMON, ctx -> {
                    for (ServerPlayer p : ctx.players()) { DonkeyCurseManager.cursePlayerAs(p.serverLevel(), p, 90, "minecraft:bee", "ПЧЕЛА"); p.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 20*90, 0)); p.addItem(new ItemStack(Items.HONEY_BOTTLE)); }
                    ctx.broadcast("§e[WTFate] §fЖ-ж-ж. Пчела активирована.");
                }),
                new ChoiceOption("honey", "Просто мёд", "Мёд без превращения.", ChoiceRarity.COMMON, ctx -> { give(ctx, new ItemStack(Items.HONEY_BOTTLE, 2)); ctx.broadcast("§e[WTFate] §fСладкая судьба."); }));

        morphCurse("morph_wolf", "Волчий вайб", "Стань волком. Аууу.", "minecraft:wolf", "ВОЛК", 120, FateMode.ADVENTURE,
                new ChoiceOption("be_wolf", "Аууу", "Волк на 2 минуты + сила.", ChoiceRarity.UNCOMMON, ctx -> {
                    for (ServerPlayer p : ctx.players()) { DonkeyCurseManager.cursePlayerAs(p.serverLevel(), p, 120, "minecraft:wolf", "ВОЛК"); p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 20*120, 0)); p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 20*120, 0)); }
                    ctx.broadcast("§7[WTFate] §fАууу! Волк в стае.");
                }),
                new ChoiceOption("bone", "Кость", "Без превращения, но кости.", ChoiceRarity.COMMON, ctx -> { give(ctx, new ItemStack(Items.BONE, 8)); ctx.broadcast("§7[WTFate] §fКости получены."); }));

        morphCurse("morph_fox", "Лисий трюк", "Ты лиса. Хитрый.", "minecraft:fox", "ЛИСА", 120, FateMode.CLASSIC,
                new ChoiceOption("be_fox", "Стать лисой", "Лиса на 2 минуты + скорость.", ChoiceRarity.UNCOMMON, ctx -> {
                    for (ServerPlayer p : ctx.players()) { DonkeyCurseManager.cursePlayerAs(p.serverLevel(), p, 120, "minecraft:fox", "ЛИСА"); p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 20*120, 1)); }
                    ctx.broadcast("§6[WTFate] §fЛиса вышла на охоту.");
                }),
                new ChoiceOption("berries", "Ягоды", "Сладкие ягоды без превращения.", ChoiceRarity.COMMON, ctx -> { give(ctx, new ItemStack(Items.SWEET_BERRIES, 16)); ctx.broadcast("§c[WTFate] §fЯгоды вместо хитрости."); }));

        morphCurse("morph_panda", "Панда-режим", "Ты панда. Лежи и ешь.", "minecraft:panda", "ПАНДА", 120, FateMode.CLASSIC,
                new ChoiceOption("be_panda", "Стать пандой", "Панда на 2 минуты + сопротивление.", ChoiceRarity.UNCOMMON, ctx -> {
                    for (ServerPlayer p : ctx.players()) { DonkeyCurseManager.cursePlayerAs(p.serverLevel(), p, 120, "minecraft:panda", "ПАНДА"); p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 20*120, 0)); p.addItem(new ItemStack(Items.BAMBOO, 8)); }
                    ctx.broadcast("§f[WTFate] §fПанда-режим: лежим, едим, существуем.");
                }),
                new ChoiceOption("bamboo", "Бамбук", "Бамбук без превращения.", ChoiceRarity.COMMON, ctx -> { give(ctx, new ItemStack(Items.BAMBOO, 16)); ctx.broadcast("§a[WTFate] §fБамбук доставлен."); }));

        morphCurse("morph_rabbit", "Кроличья паника", "Ты кролик. Прыгай от проблем.", "minecraft:rabbit", "КРОЛИК", 90, FateMode.CLASSIC,
                new ChoiceOption("be_rabbit", "Прыг-скок", "Кролик на 90 секунд + суперпрыжок.", ChoiceRarity.UNCOMMON, ctx -> {
                    for (ServerPlayer p : ctx.players()) { DonkeyCurseManager.cursePlayerAs(p.serverLevel(), p, 90, "minecraft:rabbit", "КРОЛИК"); p.addEffect(new MobEffectInstance(MobEffects.JUMP, 20*90, 5)); }
                    ctx.broadcast("§e[WTFate] §fКролик на свободе!");
                }),
                new ChoiceOption("carrot", "Морковка", "Морковка без превращения.", ChoiceRarity.COMMON, ctx -> { give(ctx, new ItemStack(Items.CARROT, 8)); ctx.broadcast("§6[WTFate] §fМорковный путь."); }));

        morphCurse("morph_slime", "Слизень", "Ты слизень. Прыгучий и странный.", "minecraft:slime", "СЛИЗЕНЬ", 90, FateMode.CHAOS,
                new ChoiceOption("be_slime", "Слизь", "Слизень на 90 секунд + прыжок.", ChoiceRarity.RARE, ctx -> {
                    for (ServerPlayer p : ctx.players()) { DonkeyCurseManager.cursePlayerAs(p.serverLevel(), p, 90, "minecraft:slime", "СЛИЗЕНЬ"); p.addEffect(new MobEffectInstance(MobEffects.JUMP, 20*90, 3)); }
                    ctx.broadcast("§a[WTFate] §fСлизень появился. Пол стал липким (в душе).");
                }),
                new ChoiceOption("slimeballs", "Слизь в карман", "Слизь без превращения.", ChoiceRarity.COMMON, ctx -> { give(ctx, new ItemStack(Items.SLIME_BALL, 8)); ctx.broadcast("§a[WTFate] §fСлизь в инвентаре."); }));

        morphCurse("morph_enderman", "Эндер-нервы", "Ты эндермен. Не смотри людям в глаза.", "minecraft:enderman", "ЭНДЕРМЕН", 75, FateMode.CHAOS,
                new ChoiceOption("be_enderman", "Стать эндерменом", "Эндермен на 75 секунд + скорость + ночное зрение.", ChoiceRarity.RARE, ctx -> {
                    for (ServerPlayer p : ctx.players()) { DonkeyCurseManager.cursePlayerAs(p.serverLevel(), p, 75, "minecraft:enderman", "ЭНДЕРМЕН"); p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 20*75, 1)); p.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 20*75, 0)); }
                    ctx.broadcast("§5[WTFate] §fЭндермен в чате. Не смотри на него.");
                }),
                new ChoiceOption("pearl", "Жемчуг", "Жемчуг без превращения.", ChoiceRarity.UNCOMMON, ctx -> { give(ctx, new ItemStack(Items.ENDER_PEARL, 2)); ctx.broadcast("§5[WTFate] §fЭндер-подарок."); }));

        morphCurse("morph_witch", "Ведьмин час", "Ты ведьма. Варить нечего, но вайб есть.", "minecraft:witch", "ВЕДЬМА", 90, FateMode.ADVENTURE,
                new ChoiceOption("be_witch", "Стать ведьмой", "Ведьма на 90 секунд + случайный эффект.", ChoiceRarity.RARE, ctx -> {
                    for (ServerPlayer p : ctx.players()) {
                        DonkeyCurseManager.cursePlayerAs(p.serverLevel(), p, 90, "minecraft:witch", "ВЕДЬМА");
                        p.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 20*30, 0));
                        p.addItem(new ItemStack(Items.POTION));
                    }
                    ctx.broadcast("§5[WTFate] §fВедьма прилетела на шабаш.");
                }),
                new ChoiceOption("potion", "Зелье", "Без превращения, просто зелье силы.", ChoiceRarity.UNCOMMON, ctx -> { for (ServerPlayer p : ctx.players()) p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 20*90, 0)); ctx.broadcast("§d[WTFate] §fЗелье выпито."); }));

        morphCurse("morph_skeleton", "Костлявый", "Ты скелет. Кости гремят.", "minecraft:skeleton", "СКЕЛЕТ", 90, FateMode.ADVENTURE,
                new ChoiceOption("be_skeleton", "Стать скелетом", "Скелет на 90 секунд + лук.", ChoiceRarity.RARE, ctx -> {
                    for (ServerPlayer p : ctx.players()) { DonkeyCurseManager.cursePlayerAs(p.serverLevel(), p, 90, "minecraft:skeleton", "СКЕЛЕТ"); p.addItem(new ItemStack(Items.BOW)); p.addItem(new ItemStack(Items.ARROW, 16)); }
                    ctx.broadcast("§f[WTFate] §fКостлявый воин в деле.");
                }),
                new ChoiceOption("bones", "Кости", "Кости без превращения.", ChoiceRarity.COMMON, ctx -> { give(ctx, new ItemStack(Items.BONE, 12), new ItemStack(Items.ARROW, 16)); ctx.broadcast("§f[WTFate] §fКости собраны."); }));

        // ===== More funny choices =====
        reg(ChoiceScope.PERSONAL, new ChoiceEvent(
                "fun_pocket_chicken", "Карманная курица", "Судьба даёт тебе куриный набор.",
                ChoiceCategory.FUN, FateMode.CLASSIC, 0, List.of(
                        new ChoiceOption("eggs", "Яйца", "16 яиц. Кидайся.", ChoiceRarity.COMMON, ctx -> { give(ctx, new ItemStack(Items.EGG, 16)); ctx.broadcast("§e[WTFate] §fЯичная атака готова."); }),
                        new ChoiceOption("feathers", "Перо", "Перья и медленное падение.", ChoiceRarity.COMMON, ctx -> { give(ctx, new ItemStack(Items.FEATHER, 16)); for(ServerPlayer p:ctx.players()) p.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING,20*60,0)); ctx.broadcast("§e[WTFate] §fПёрышки."); })
                ), ChoiceScope.PERSONAL));

        reg(ChoiceScope.GLOBAL, new ChoiceEvent(
                "fun_sky_gift", "Подарок с неба", "Небо решило что-то скинуть.",
                ChoiceCategory.EVENT, FateMode.ADVENTURE, 0, List.of(
                        new ChoiceOption("anvils_no", "Без наковален", "Просто полезный дроп: железо и еда.", ChoiceRarity.COMMON, ctx -> { give(ctx, new ItemStack(Items.IRON_INGOT, 8), new ItemStack(Items.COOKED_BEEF, 8)); ctx.broadcast("§a[WTFate] §fНебо было добрым."); }),
                        new ChoiceOption("boom_gift", "Слишком весёлый подарок", "TNT и огнестойкость всем.", ChoiceRarity.RARE, ctx -> { give(ctx, new ItemStack(Items.TNT, 2)); for(ServerPlayer p:ctx.players()) p.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE,20*60,0)); ctx.broadcast("§c[WTFate] §fНебо пошутило."); })
                ), ChoiceScope.GLOBAL));

        reg(ChoiceScope.PERSONAL, new ChoiceEvent(
                "fun_random_buff", "Бафф-рулетка", "Случайный бафф. Какой — неизвестно.",
                ChoiceCategory.BUFF_DEBUFF, FateMode.CLASSIC, 0, List.of(
                        new ChoiceOption("roll", "Крутить", "Случайный положительный эффект на 2 минуты.", ChoiceRarity.COMMON, ctx -> {
                            MobEffectInstance[] pool = {
                                    new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 20*120, 1),
                                    new MobEffectInstance(MobEffects.DAMAGE_BOOST, 20*120, 0),
                                    new MobEffectInstance(MobEffects.JUMP, 20*120, 2),
                                    new MobEffectInstance(MobEffects.DIG_SPEED, 20*120, 1),
                                    new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 20*120, 0),
                                    new MobEffectInstance(MobEffects.LUCK, 20*120, 1)
                            };
                            MobEffectInstance pick = pool[R.nextInt(pool.length)];
                            for (ServerPlayer p : ctx.players()) p.addEffect(new MobEffectInstance(pick));
                            ctx.broadcast("§d[WTFate] §fБафф-рулетка крутанулась.");
                        }),
                        new ChoiceOption("double_roll", "Рискнуть дважды", "Два случайных эффекта: один хороший, один странный.", ChoiceRarity.UNCOMMON, ctx -> {
                            MobEffectInstance[] good = { new MobEffectInstance(MobEffects.MOVEMENT_SPEED,20*120,1), new MobEffectInstance(MobEffects.DAMAGE_BOOST,20*120,0), new MobEffectInstance(MobEffects.REGENERATION,20*30,0)};
                            MobEffectInstance[] weird = { new MobEffectInstance(MobEffects.GLOWING,20*120,0), new MobEffectInstance(MobEffects.HUNGER,20*30,0), new MobEffectInstance(MobEffects.CONFUSION,20*10,0)};
                            for (ServerPlayer p : ctx.players()) { p.addEffect(new MobEffectInstance(good[R.nextInt(good.length)])); p.addEffect(new MobEffectInstance(weird[R.nextInt(weird.length)])); }
                            ctx.broadcast("§d[WTFate] §fДвойная рулетка! Повезло?..");
                        })
                ), ChoiceScope.PERSONAL));

        reg(ChoiceScope.GLOBAL, new ChoiceEvent(
                "chaos_swap_positions", "Обмен местами", "Игроки меняются позициями. Неловко.",
                ChoiceCategory.CHAOS, FateMode.ADVENTURE, 0, List.of(
                        new ChoiceOption("swap", "Поменяться", "Случайная перестановка позиций игроков.", ChoiceRarity.RARE, ctx -> {
                            java.util.List<ServerPlayer> players = new java.util.ArrayList<>(ctx.players());
                            if (players.size() < 2) { ctx.broadcast("§7[WTFate] §fМеняться не с кем."); return; }
                            java.util.Collections.shuffle(players, R);
                            double firstX=players.get(0).getX(), firstY=players.get(0).getY(), firstZ=players.get(0).getZ();
                            for (int i=0;i<players.size()-1;i++) {
                                ServerPlayer a=players.get(i); ServerPlayer b=players.get(i+1);
                                a.teleportTo(b.getX(), b.getY(), b.getZ());
                            }
                            players.get(players.size()-1).teleportTo(firstX, firstY, firstZ);
                            ctx.broadcast("§d[WTFate] §fСвоп! Вы поменялись местами.");
                        }),
                        new ChoiceOption("no_swap", "Остаться на месте", "Никаких телепортаций.", ChoiceRarity.COMMON, ctx -> { ctx.broadcast("§7[WTFate] §fВсе остались на своих местах."); })
                ), ChoiceScope.GLOBAL));
    }

    private static void morphCurse(String id, String title, String desc, String entityType, String label, int seconds, FateMode minMode, ChoiceOption... options) {
        // first option is usually the morph one; we don't auto-wrap it, caller passes prepared options
        reg(ChoiceScope.PERSONAL, new ChoiceEvent(id, title, desc, ChoiceCategory.CHAOS, minMode, 0, List.of(options), ChoiceScope.PERSONAL));
    }

    private static void reg(ChoiceScope scope, ChoiceEvent event) {
        ChoiceRegistry.register(new ChoiceEvent(
                event.getId(), event.getTitle(), event.getDescription(), event.getCategory(), event.getMinMode(), event.getMinGameMinutes(), event.getOptions(), scope
        ));
    }

    private static void give(ChoiceContext ctx, ItemStack... stacks) {
        for (ServerPlayer p : ctx.players()) {
            for (ItemStack s : stacks) p.addItem(s.copy());
        }
    }
}
