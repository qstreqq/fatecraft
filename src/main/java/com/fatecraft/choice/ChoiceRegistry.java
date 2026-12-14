package com.fatecraft.choice;

import com.fatecraft.core.FateMode;
import com.fatecraft.compat.ModIntegrations;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

public final class ChoiceRegistry {
    static final List<ChoiceEvent> EVENTS = new ArrayList<>();

    public static void register(ChoiceEvent event) {
        EVENTS.add(event);
    }
    private static final UUID MAX_HEALTH_BUFF_ID = UUID.fromString("d8f3b2a1-6d8a-4d2b-9a11-111111111111");
    private static final UUID MAX_HEALTH_DEBUFF_ID = UUID.fromString("d8f3b2a1-6d8a-4d2b-9a11-222222222222");
    private static final UUID MOVE_SPEED_ID = UUID.fromString("d8f3b2a1-6d8a-4d2b-9a11-333333333333");

    private ChoiceRegistry() {}

    public static void bootstrap() {
        if (!EVENTS.isEmpty()) return;

        // 1) Classic: safe starter choices
        EVENTS.add(new ChoiceEvent(
                "snack_or_shield",
                "Небольшая передышка",
                "Судьба даёт небольшой подарок. Что пригодится прямо сейчас?",
                ChoiceCategory.BUFF_DEBUFF,
                FateMode.CLASSIC,
                0,
                List.of(
                        new ChoiceOption(
                                "snack_pack",
                                "Запас еды",
                                "Каждый игрок получает по 8 стейков и 2 золотые моркови.",
                                ChoiceRarity.COMMON,
                                ctx -> giveToAll(ctx, new ItemStack(Items.COOKED_BEEF, 8), new ItemStack(Items.GOLDEN_CARROT, 2))
                        ),
                        new ChoiceOption(
                                "shield_pack",
                                "Запас защиты",
                                "Каждый игрок получает щит и 8 железных слитков.",
                                ChoiceRarity.COMMON,
                                ctx -> giveToAll(ctx, new ItemStack(Items.SHIELD, 1), new ItemStack(Items.IRON_INGOT, 8))
                        )
                )
        ));

        // 2) Risk/reward
        EVENTS.add(new ChoiceEvent(
                "glass_cannon",
                "Стеклянная пушка",
                "Сила всегда имеет цену. Какой путь выберешь?",
                ChoiceCategory.BUFF_DEBUFF,
                FateMode.CLASSIC,
                0,
                List.of(
                        new ChoiceOption(
                                "power_up",
                                "Сила",
                                "Сила II на 5 минут, но голод усиливается.",
                                ChoiceRarity.UNCOMMON,
                                ctx -> {
                                    for (ServerPlayer p : ctx.players()) {
                                        p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 20 * 60 * 5, 1));
                                        p.addEffect(new MobEffectInstance(MobEffects.HUNGER, 20 * 60 * 2, 0));
                                    }
                                    broadcast(ctx, "Вы выбрали силу. Бей сильно, но не забывай поесть.");
                                }
                        ),
                        new ChoiceOption(
                                "tank_up",
                                "Стойкость",
                                "Сопротивление и регенерация на 3 минуты.",
                                ChoiceRarity.UNCOMMON,
                                ctx -> {
                                    for (ServerPlayer p : ctx.players()) {
                                        p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 20 * 60 * 3, 0));
                                        p.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 20 * 60 * 3, 0));
                                    }
                                    broadcast(ctx, "Вы выбрали стойкость. Теперь можно рискнуть.");
                                }
                        ),
                        new ChoiceOption(
                                "speed_up",
                                "Скорость",
                                "Скорость II и Прыгучесть II на 5 минут.",
                                ChoiceRarity.COMMON,
                                ctx -> {
                                    for (ServerPlayer p : ctx.players()) {
                                        p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 20 * 60 * 5, 1));
                                        p.addEffect(new MobEffectInstance(MobEffects.JUMP, 20 * 60 * 5, 1));
                                    }
                                    broadcast(ctx, "Вы выбрали скорость. Мир стал паркур-площадкой.");
                                }
                        )
                )
        ));

        // 3) Event
        EVENTS.add(new ChoiceEvent(
                "unexpected_guests",
                "Нежданные гости",
                "К вам уже кто-то идёт. Но судьба даёт выбрать, кто именно.",
                ChoiceCategory.EVENT,
                FateMode.CLASSIC,
                0,
                List.of(
                        new ChoiceOption(
                                "zombie_party",
                                "Зомби-вечеринка",
                                "Рядом спавнятся зомби, но за это каждый получит железо.",
                                ChoiceRarity.UNCOMMON,
                                ctx -> {
                                    spawnAroundPlayers(ctx, EntityType.ZOMBIE, 4);
                                    giveToAll(ctx, new ItemStack(Items.IRON_INGOT, 6));
                                    broadcast(ctx, "Зомби пришли... зато с железным подарком.");
                                }
                        ),
                        new ChoiceOption(
                                "skeleton_ambush",
                                "Засада скелетов",
                                "Спавнятся скелеты. Зато каждый получит лук и стрелы.",
                                ChoiceRarity.UNCOMMON,
                                ctx -> {
                                    spawnAroundPlayers(ctx, EntityType.SKELETON, 3);
                                    giveToAll(ctx, new ItemStack(Items.BOW, 1), new ItemStack(Items.ARROW, 32));
                                    broadcast(ctx, "Скелеты уже натягивают тетиву. Удачи.");
                                }
                        ),
                        new ChoiceOption(
                                "creeper_gift",
                                "Подарок криперов",
                                "Один крипер рядом с каждым игроком. Но и порох тоже будет.",
                                ChoiceRarity.RARE,
                                ctx -> {
                                    spawnAroundPlayers(ctx, EntityType.CREEPER, 1);
                                    giveToAll(ctx, new ItemStack(Items.GUNPOWDER, 8), new ItemStack(Items.TNT, 1));
                                    broadcast(ctx, "Тс-с-с... это был крипер. Но подарок неплохой.");
                                }
                        )
                )
        ));

        // 4) World rule
        EVENTS.add(new ChoiceEvent(
                "weather_deal",
                "Погода на заказ",
                "Можно договориться с небом. На что меняем?",
                ChoiceCategory.WORLD_RULE,
                FateMode.CLASSIC,
                0,
                List.of(
                        new ChoiceOption(
                                "clear_skies",
                                "Ясное небо",
                                "Погода очищается. Наступает спокойное время.",
                                ChoiceRarity.COMMON,
                                ctx -> {
                                    ctx.level().setWeatherParameters(20 * 60 * 10, 0, false, false);
                                    broadcast(ctx, "Небо прояснилось.");
                                }
                        ),
                        new ChoiceOption(
                                "storm_power",
                                "Гроза",
                                "Начинается гроза. Опасно, но эпично.",
                                ChoiceRarity.UNCOMMON,
                                ctx -> {
                                    ctx.level().setWeatherParameters(0, 20 * 60 * 5, true, true);
                                    giveToAll(ctx, new ItemStack(Items.LIGHTNING_ROD, 1));
                                    broadcast(ctx, "Гроза начинается. Держите громоотвод.");
                                }
                        )
                )
        ));

        // 5) Loot dilemma
        EVENTS.add(new ChoiceEvent(
                "miners_dilemma",
                "Дилемма шахтёра",
                "Что важнее в подземелье: ресурсы или безопасность?",
                ChoiceCategory.BUFF_DEBUFF,
                FateMode.CLASSIC,
                0,
                List.of(
                        new ChoiceOption(
                                "miners_luck",
                                "Удача шахтёра",
                                "Ночное зрение и спешка на 6 минут + факелы.",
                                ChoiceRarity.COMMON,
                                ctx -> {
                                    for (ServerPlayer p : ctx.players()) {
                                        p.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 20 * 60 * 6, 0));
                                        p.addEffect(new MobEffectInstance(MobEffects.DIG_SPEED, 20 * 60 * 6, 1));
                                    }
                                    giveToAll(ctx, new ItemStack(Items.TORCH, 32));
                                    broadcast(ctx, "Шахта зовёт. Видно далеко, копается быстро.");
                                }
                        ),
                        new ChoiceOption(
                                "cave_escape",
                                "Аварийный набор",
                                "Жемчуг эндера, ведро воды и лестницы.",
                                ChoiceRarity.COMMON,
                                ctx -> {
                                    giveToAll(ctx,
                                            new ItemStack(Items.ENDER_PEARL, 2),
                                            new ItemStack(Items.WATER_BUCKET, 1),
                                            new ItemStack(Items.LADDER, 32));
                                    broadcast(ctx, "Безопасность прежде всего. Теперь есть план отхода.");
                                }
                        )
                )
        ));

        // 6) Adventure+
        EVENTS.add(new ChoiceEvent(
                "gravity_games",
                "Игры с гравитацией",
                "Законы физики сегодня договариваются.",
                ChoiceCategory.WORLD_RULE,
                FateMode.ADVENTURE,
                0,
                List.of(
                        new ChoiceOption(
                                "moon_gravity",
                                "Лунная гравитация",
                                "Прыгучесть V и медленное падение на 4 минуты.",
                                ChoiceRarity.RARE,
                                ctx -> {
                                    for (ServerPlayer p : ctx.players()) {
                                        p.addEffect(new MobEffectInstance(MobEffects.JUMP, 20 * 60 * 4, 4));
                                        p.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 20 * 60 * 4, 0));
                                    }
                                    broadcast(ctx, "Гравитация ослабла. Не улетите слишком далеко.");
                                }
                        ),
                        new ChoiceOption(
                                "heavy_boots",
                                "Тяжёлые ботинки",
                                "Сопротивление урону от падения ощущается как безопасность: Resistance II, но медлительность.",
                                ChoiceRarity.UNCOMMON,
                                ctx -> {
                                    for (ServerPlayer p : ctx.players()) {
                                        p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 20 * 60 * 4, 1));
                                        p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 20 * 60 * 4, 0));
                                    }
                                    broadcast(ctx, "Вы стали тяжелее. Зато устойчивее.");
                                }
                        )
                )
        ));

        // 7) Adventure
        EVENTS.add(new ChoiceEvent(
                "blood_moon_echo",
                "Эхо кровавой луны",
                "Ночь становится опаснее. Но награда тоже растёт.",
                ChoiceCategory.EVENT,
                FateMode.ADVENTURE,
                0,
                List.of(
                        new ChoiceOption(
                                "face_it",
                                "Принять вызов",
                                "Спавн монстров вокруг + хороший лут после выбора.",
                                ChoiceRarity.RARE,
                                ctx -> {
                                    spawnAroundPlayers(ctx, EntityType.ZOMBIE, 3);
                                    spawnAroundPlayers(ctx, EntityType.SPIDER, 2);
                                    giveToAll(ctx, new ItemStack(Items.GOLDEN_APPLE, 1), new ItemStack(Items.IRON_SWORD, 1));
                                    broadcast(ctx, "Вызов принят. Ночь отвечает рыком.");
                                }
                        ),
                        new ChoiceOption(
                                "hide",
                                "Переждать",
                                "Невидимость на 2 минуты и слабость на 2 минуты.",
                                ChoiceRarity.UNCOMMON,
                                ctx -> {
                                    for (ServerPlayer p : ctx.players()) {
                                        p.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 20 * 60 * 2, 0));
                                        p.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 20 * 60 * 2, 0));
                                    }
                                    broadcast(ctx, "Вы растворились в тенях. Лучше не драться сейчас.");
                                }
                        )
                )
        ));

        // 8) Coop flavor / general
        EVENTS.add(new ChoiceEvent(
                "team_supply",
                "Снабжение отряда",
                "На всех ресурсов не хватит... или хватит?",
                ChoiceCategory.COOP,
                FateMode.CLASSIC,
                0,
                List.of(
                        new ChoiceOption(
                                "share_food",
                                "Еда на всех",
                                "Всем немного еды и регенерации.",
                                ChoiceRarity.COMMON,
                                ctx -> {
                                    giveToAll(ctx, new ItemStack(Items.BREAD, 8));
                                    for (ServerPlayer p : ctx.players()) {
                                        p.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 20 * 20, 0));
                                    }
                                    broadcast(ctx, "Команда сыта. Это уже победа.");
                                }
                        ),
                        new ChoiceOption(
                                "one_hero",
                                "Ставка на героя",
                                "Случайный игрок получает мощный набор, остальные — утешительный приз.",
                                ChoiceRarity.RARE,
                                ctx -> {
                                    ServerPlayer hero = ctx.randomPlayer();
                                    for (ServerPlayer p : ctx.players()) {
                                        if (p == hero) {
                                            p.getInventory().add(new ItemStack(Items.DIAMOND, 2));
                                            p.getInventory().add(new ItemStack(Items.GOLDEN_APPLE, 1));
                                            p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 20 * 60 * 5, 0));
                                            p.displayClientMessage(Component.literal("§6[Судьба] Ты — выбранный герой этого выбора!"), false);
                                        } else {
                                            p.getInventory().add(new ItemStack(Items.COOKED_BEEF, 2));
                                            p.displayClientMessage(Component.literal("§7[Судьба] Герой сегодня другой. Держи утешительный приз."), false);
                                        }
                                    }
                                    if (hero != null) {
                                        broadcast(ctx, "Судьба выбрала героя: " + hero.getGameProfile().getName());
                                    }
                                }
                        )
                )
        ));

        // 9) Story / delayed
        EVENTS.add(new ChoiceEvent(
                "strange_contract",
                "Странный контракт",
                "Судьба предлагает сделку. Цена будет позже.",
                ChoiceCategory.STORY,
                FateMode.ADVENTURE,
                5,
                List.of(
                        new ChoiceOption(
                                "sign_contract",
                                "Подписать",
                                "Сейчас: алмаз и золотое яблоко. Через 10 минут: волна врагов.",
                                ChoiceRarity.RARE,
                                ctx -> {
                                    giveToAll(ctx, new ItemStack(Items.DIAMOND, 1), new ItemStack(Items.GOLDEN_APPLE, 1));
                                    ctx.data().scheduleDelayedEvent("contract_debt", 20 * 60 * 10);
                                    broadcast(ctx, "Контракт подписан. Вы получили подарок... но долг придётся вернуть.");
                                }
                        ),
                        new ChoiceOption(
                                "refuse_contract",
                                "Отказаться",
                                "Ничего не получаете сейчас, но получаете стабильность: насыщение и немного опыта.",
                                ChoiceRarity.COMMON,
                                ctx -> {
                                    for (ServerPlayer p : ctx.players()) {
                                        p.addEffect(new MobEffectInstance(MobEffects.SATURATION, 20 * 10, 0));
                                        p.giveExperiencePoints(50);
                                    }
                                    broadcast(ctx, "Вы отказались от сделки. Иногда скучный выбор — мудрый.");
                                }
                        )
                )
        ));

        // 10) Chaos
        EVENTS.add(new ChoiceEvent(
                "chaos_inventory",
                "Хаос в карманах",
                "Реальность слегка перекосилась. Что выпадет на этот раз?",
                ChoiceCategory.EVENT,
                FateMode.CHAOS,
                0,
                List.of(
                        new ChoiceOption(
                                "random_gifts",
                                "Случайные подарки",
                                "Каждый игрок получает случайный набор полезных предметов.",
                                ChoiceRarity.RARE,
                                ctx -> {
                                    for (ServerPlayer p : ctx.players()) {
                                        p.getInventory().add(randomLoot(ctx));
                                        p.getInventory().add(randomLoot(ctx));
                                    }
                                    broadcast(ctx, "Карманная реальность выдала лут.");
                                }
                        ),
                        new ChoiceOption(
                                "mystery_mobs",
                                "Случайные гости",
                                "Вокруг появляются случайные существа. Может быть смешно. Может быть больно.",
                                ChoiceRarity.CURSED,
                                ctx -> {
                                    EntityType<?>[] types = new EntityType<?>[]{EntityType.SLIME, EntityType.PHANTOM, EntityType.WITCH, EntityType.CAVE_SPIDER, EntityType.SILVERFISH};
                                    EntityType<?> pick = (EntityType<?>) types[ctx.random().nextInt(types.length)];
                                    spawnAroundPlayersAny(ctx, pick, 2);
                                    giveToAll(ctx, new ItemStack(Items.GOLDEN_CARROT, 2));
                                    broadcast(ctx, "Судьба открыла случайную дверь. Кто вышел — уже ваша проблема.");
                                }
                        )
                )
        ));

        // 11) Chaos
        EVENTS.add(new ChoiceEvent(
                "world_rules_flip",
                "Переключатель правил",
                "Судьба играет с правилами мира.",
                ChoiceCategory.WORLD_RULE,
                FateMode.CHAOS,
                0,
                List.of(
                        new ChoiceOption(
                                "fast_day",
                                "Ускоренный мир",
                                "Случайный множитель: игроки получают Скорость и Спешку на 5 минут.",
                                ChoiceRarity.RARE,
                                ctx -> {
                                    for (ServerPlayer p : ctx.players()) {
                                        p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 20 * 60 * 5, 1));
                                        p.addEffect(new MobEffectInstance(MobEffects.DIG_SPEED, 20 * 60 * 5, 1));
                                    }
                                    broadcast(ctx, "Мир ускорился. Делайте всё быстро.");
                                }
                        ),
                        new ChoiceOption(
                                "dark_world",
                                "Тёмный мир",
                                "Слепота на 20 секунд, затем Ночное зрение на 6 минут. Атмосферно.",
                                ChoiceRarity.RARE,
                                ctx -> {
                                    for (ServerPlayer p : ctx.players()) {
                                        p.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 20 * 20, 0));
                                        p.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 20 * 60 * 6, 0));
                                    }
                                    broadcast(ctx, "Темнота накрыла мир... но глаза привыкнут.");
                                }
                        ),
                        new ChoiceOption(
                                "fire_rain",
                                "Огненная тревога",
                                "Огнестойкость на 3 минуты и вокруг спавнятся блейзы (Chaos!).",
                                ChoiceRarity.CURSED,
                                ctx -> {
                                    for (ServerPlayer p : ctx.players()) {
                                        p.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 20 * 60 * 3, 0));
                                    }
                                    spawnAroundPlayers(ctx, EntityType.BLAZE, 1);
                                    broadcast(ctx, "Стало жарко. Очень жарко.");
                                }
                        )
                )
        ));

        // 12) Legendary
        EVENTS.add(new ChoiceEvent(
                "fate_gift",
                "Дар судьбы",
                "Редкий момент. Судьба действительно благосклонна.",
                ChoiceCategory.LEGENDARY,
                FateMode.ADVENTURE,
                10,
                List.of(
                        new ChoiceOption(
                                "second_wind",
                                "Второе дыхание",
                                "Полное восстановление здоровья + поглощение на 5 минут.",
                                ChoiceRarity.LEGENDARY,
                                ctx -> {
                                    for (ServerPlayer p : ctx.players()) {
                                        p.setHealth(p.getMaxHealth());
                                        p.getFoodData().setFoodLevel(20);
                                        p.getFoodData().setSaturation(10f);
                                        p.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 20 * 60 * 5, 1));
                                    }
                                    broadcast(ctx, "Судьба подарила второе дыхание.");
                                }
                        ),
                        new ChoiceOption(
                                "treasure",
                                "Сокровище",
                                "Алмазы, изумруды и тотем.",
                                ChoiceRarity.LEGENDARY,
                                ctx -> {
                                    giveToAll(ctx,
                                            new ItemStack(Items.DIAMOND, 3),
                                            new ItemStack(Items.EMERALD, 8),
                                            new ItemStack(Items.TOTEM_OF_UNDYING, 1));
                                    broadcast(ctx, "Сокровище судьбы нашло своих владельцев.");
                                }
                        )
                )
        ));

        // 13) Simple but fun
        EVENTS.add(new ChoiceEvent(
                "pet_or_power",
                "Друг или сила",
                "Маленький выбор с большим настроением.",
                ChoiceCategory.EVENT,
                FateMode.CLASSIC,
                0,
                List.of(
                        new ChoiceOption(
                                "wolf_friend",
                                "Верный друг",
                                "Рядом появляется прирученный волк (если есть место) и кости.",
                                ChoiceRarity.COMMON,
                                ctx -> {
                                    for (ServerPlayer p : ctx.players()) {
                                        var wolf = EntityType.WOLF.create(ctx.level());
                                        if (wolf != null) {
                                            wolf.moveTo(p.getX(), p.getY(), p.getZ(), p.getYRot(), 0.0F);
                                            wolf.tame(p);
                                            wolf.setOwnerUUID(p.getUUID());
                                            ctx.level().addFreshEntity(wolf);
                                        }
                                        p.getInventory().add(new ItemStack(Items.BONE, 8));
                                    }
                                    broadcast(ctx, "Теперь у вас есть хвостатая поддержка.");
                                }
                        ),
                        new ChoiceOption(
                                "iron_gear",
                                "Железный набор",
                                "Железные инструменты для быстрого старта.",
                                ChoiceRarity.COMMON,
                                ctx -> giveToAll(ctx,
                                        new ItemStack(Items.IRON_PICKAXE, 1),
                                        new ItemStack(Items.IRON_AXE, 1),
                                        new ItemStack(Items.IRON_SHOVEL, 1))
                        )
                )
        ));

        // 14) Chaos hard
        EVENTS.add(new ChoiceEvent(
                "hardcore_moment",
                "Момент истины",
                "Безумие любит риск.",
                ChoiceCategory.EVENT,
                FateMode.CHAOS,
                0,
                List.of(
                        new ChoiceOption(
                                "all_in",
                                "Ва-банк",
                                "Здоровье падает до 2 сердец, но вы получаете алмазную экипировку.",
                                ChoiceRarity.CURSED,
                                ctx -> {
                                    for (ServerPlayer p : ctx.players()) {
                                        p.setHealth(4.0F);
                                        p.getInventory().add(new ItemStack(Items.DIAMOND_SWORD, 1));
                                        p.getInventory().add(new ItemStack(Items.DIAMOND_CHESTPLATE, 1));
                                    }
                                    broadcast(ctx, "Ва-банк. Жить осталось на два сердца, зато красиво.");
                                }
                        ),
                        new ChoiceOption(
                                "safe_but_boring",
                                "Скучно, но живо",
                                "Полное лечение и еда.",
                                ChoiceRarity.COMMON,
                                ctx -> {
                                    for (ServerPlayer p : ctx.players()) {
                                        p.setHealth(p.getMaxHealth());
                                        p.getFoodData().setFoodLevel(20);
                                        p.getFoodData().setSaturation(8f);
                                    }
                                    broadcast(ctx, "Вы выбрали выживание. Иногда это самый дерзкий выбор.");
                                }
                        )
                )
        ));

        // 15) Adventure midgame
        EVENTS.add(new ChoiceEvent(
                "nether_call",
                "Зов ада",
                "Незер манит. Подготовиться или рискнуть?",
                ChoiceCategory.STORY,
                FateMode.ADVENTURE,
                10,
                List.of(
                        new ChoiceOption(
                                "nether_kit",
                                "Подготовка к Незеру",
                                "Обсидиан, огниво и золотые яблоки.",
                                ChoiceRarity.UNCOMMON,
                                ctx -> giveToAll(ctx,
                                        new ItemStack(Items.OBSIDIAN, 10),
                                        new ItemStack(Items.FLINT_AND_STEEL, 1),
                                        new ItemStack(Items.GOLDEN_APPLE, 1))
                        ),
                        new ChoiceOption(
                                "overworld_riches",
                                "Остаться в верхнем мире",
                                "Железо, изумруды и кровать.",
                                ChoiceRarity.COMMON,
                                ctx -> giveToAll(ctx,
                                        new ItemStack(Items.IRON_INGOT, 16),
                                        new ItemStack(Items.EMERALD, 4),
                                        new ItemStack(Items.WHITE_BED, 1))
                        )
                )
        ));


        // ===== Mod integrations (pack) =====

        if (ModIntegrations.hasTacz()) {
            EVENTS.add(new ChoiceEvent(
                    "tacz_arms_deal",
                    "Арсенал судьбы",
                    "TACZ откликается на ваш путь. Какое снаряжение выберете?",
                    ChoiceCategory.EVENT,
                    FateMode.CLASSIC,
                    0,
                    List.of(
                            new ChoiceOption(
                                    "tacz_gun",
                                    "Пистолет судьбы",
                                    "Получить Glock 17 (TACZ) и немного 9mm патронов.",
                                    ChoiceRarity.RARE,
                                    ctx -> {
                                        for (ServerPlayer p : ctx.players()) {
                                            ModIntegrations.giveTaczGun(p, "tacz:glock_17");
                                            ModIntegrations.giveTaczAmmo(p, "tacz:9mm", 30);
                                        }
                                        broadcast(ctx, "Судьба выдала оружие. Используй его мудро.");
                                    }
                            ),
                            new ChoiceOption(
                                    "tacz_ammo_box",
                                    "Ящик боеприпасов",
                                    "Получить ammo box и мишень TACZ для тренировки.",
                                    ChoiceRarity.UNCOMMON,
                                    ctx -> {
                                        for (ServerPlayer p : ctx.players()) {
                                            ModIntegrations.giveItemById(p, "tacz:ammo_box", 1);
                                            ModIntegrations.giveItemById(p, "tacz:target", 1);
                                        }
                                        broadcast(ctx, "Снаряга прибыла. Время потренироваться.");
                                    }
                            ),
                            new ChoiceOption(
                                    "tacz_workbench",
                                    "Оружейная мастерская",
                                    "Получить Gun Smith Table (TACZ) для крафта оружия.",
                                    ChoiceRarity.UNCOMMON,
                                    ctx -> {
                                        for (ServerPlayer p : ctx.players()) {
                                            ModIntegrations.giveItemById(p, "tacz:gun_smith_table", 1);
                                        }
                                        broadcast(ctx, "Оружейный стол установлен. Теперь вы — кузнец войны.");
                                    }
                            )
                    )
            ));

            EVENTS.add(new ChoiceEvent(
                    "tacz_risky_shot",
                    "Рискованный выстрел",
                    "TACZ-момент: награда за смелость или безопасный путь.",
                    ChoiceCategory.BUFF_DEBUFF,
                    FateMode.ADVENTURE,
                    5,
                    List.of(
                            new ChoiceOption(
                                    "tacz_sniper_pack",
                                    "Ставка на дальний бой",
                                    "Выдать M107 (TACZ) и .50 BMG патроны. Но здоровье падает до 6 сердец.",
                                    ChoiceRarity.LEGENDARY,
                                    ctx -> {
                                        for (ServerPlayer p : ctx.players()) {
                                            ModIntegrations.giveTaczGun(p, "tacz:m107");
                                            ModIntegrations.giveTaczAmmo(p, "tacz:50bmg", 10);
                                            p.setHealth(12.0F);
                                        }
                                        broadcast(ctx, "Дальняя дистанция выбрана. Один выстрел — одна история.");
                                    }
                            ),
                            new ChoiceOption(
                                    "tacz_safe_pack",
                                    "Тактическая осторожность",
                                    "Выдать AK47 (TACZ), патроны 7.62x39 и золотое яблоко.",
                                    ChoiceRarity.RARE,
                                    ctx -> {
                                        for (ServerPlayer p : ctx.players()) {
                                            ModIntegrations.giveTaczGun(p, "tacz:ak47");
                                            ModIntegrations.giveTaczAmmo(p, "tacz:762x39", 60);
                                            p.getInventory().add(new ItemStack(Items.GOLDEN_APPLE, 1));
                                        }
                                        broadcast(ctx, "Надёжный выбор. Классика всегда в моде.");
                                    }
                            )
                    )
            ));
        }

        if (ModIntegrations.hasLrTactical()) {
            EVENTS.add(new ChoiceEvent(
                    "lrtactical_gear",
                    "Тактическая экипировка",
                    "LRTactical предлагает снаряжение для ближнего боя и спецситуаций.",
                    ChoiceCategory.EVENT,
                    FateMode.CLASSIC,
                    0,
                    List.of(
                            new ChoiceOption(
                                    "lrt_melee",
                                    "Холодное оружие",
                                    "Получить тактическое холодное оружие (LRTactical) и щит.",
                                    ChoiceRarity.UNCOMMON,
                                    ctx -> {
                                        for (ServerPlayer p : ctx.players()) {
                                            boolean ok = ModIntegrations.giveItemById(p, "lrtactical:melee", 1);
                                            if (!ok) ModIntegrations.giveItemById(p, "lrtactical:flash_shield", 1);
                                            p.getInventory().add(new ItemStack(Items.SHIELD, 1));
                                        }
                                        broadcast(ctx, "Ближний бой — тоже искусство.");
                                    }
                            ),
                            new ChoiceOption(
                                    "lrt_throwable",
                                    "Тактический бросок",
                                    "Получить метательное снаряжение LRTactical и детонатор.",
                                    ChoiceRarity.RARE,
                                    ctx -> {
                                        for (ServerPlayer p : ctx.players()) {
                                            ModIntegrations.giveItemById(p, "lrtactical:throwable", 2);
                                            ModIntegrations.giveItemById(p, "lrtactical:detonator", 1);
                                        }
                                        broadcast(ctx, "Тактика — это когда всё взрывается по плану.");
                                    }
                            ),
                            new ChoiceOption(
                                    "lrt_flash_shield",
                                    "Щит и контроль",
                                    "Получить Flash Shield (LRTactical) для агрессивной защиты.",
                                    ChoiceRarity.RARE,
                                    ctx -> {
                                        for (ServerPlayer p : ctx.players()) {
                                            ModIntegrations.giveItemById(p, "lrtactical:flash_shield", 1);
                                        }
                                        broadcast(ctx, "Щит поднят. Кто первый?");
                                    }
                            )
                    )
            ));
        }

        if (ModIntegrations.hasUpgrader()) {
            EVENTS.add(new ChoiceEvent(
                    "upgrader_gamble",
                    "Азарт судьбы",
                    "Upgrader шепчет: рискни предметом — и получи нечто большее.",
                    ChoiceCategory.STORY,
                    FateMode.ADVENTURE,
                    0,
                    List.of(
                            new ChoiceOption(
                                    "take_upgrader",
                                    "Взять апгрейдер",
                                    "Получить Upgrader и немного железа для ставки.",
                                    ChoiceRarity.UNCOMMON,
                                    ctx -> {
                                        for (ServerPlayer p : ctx.players()) {
                                            ModIntegrations.giveItemById(p, "upgrader:upgrader", 1);
                                            p.getInventory().add(new ItemStack(Items.IRON_INGOT, 8));
                                        }
                                        broadcast(ctx, "Азартный инструмент в руках. Не забудь: судьба любит смелых.");
                                    }
                            ),
                            new ChoiceOption(
                                    "safe_gold",
                                    "Не рисковать",
                                    "Забрать гарантированное золото вместо азартной игры.",
                                    ChoiceRarity.COMMON,
                                    ctx -> {
                                        giveToAll(ctx, new ItemStack(Items.GOLD_INGOT, 6), new ItemStack(Items.GOLDEN_APPLE, 1));
                                        broadcast(ctx, "Стабильность тоже стратегия.");
                                    }
                            )
                    )
            ));
        }

        if (ModIntegrations.hasPlasmoVoice()) {
            EVENTS.add(new ChoiceEvent(
                    "voice_council",
                    "Совет голосов",
                    "Plasmo Voice слышит вас. Время командного решения.",
                    ChoiceCategory.COOP,
                    FateMode.CLASSIC,
                    0,
                    List.of(
                            new ChoiceOption(
                                    "rally",
                                    "Боевой клич",
                                    "Все рядом получают Силу и Скорость на 2 минуты. Обсудите план голосом!",
                                    ChoiceRarity.UNCOMMON,
                                    ctx -> {
                                        for (ServerPlayer p : ctx.players()) {
                                            p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 20 * 60 * 2, 0));
                                            p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 20 * 60 * 2, 0));
                                        }
                                        broadcast(ctx, "Совет завершён. Координация — ваша сила (Plasmo Voice).");
                                    }
                            ),
                            new ChoiceOption(
                                    "silent_plan",
                                    "Тихая операция",
                                    "Все получают Невидимость на 90 секунд и ночное зрение.",
                                    ChoiceRarity.RARE,
                                    ctx -> {
                                        for (ServerPlayer p : ctx.players()) {
                                            p.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 20 * 90, 0));
                                            p.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 20 * 90, 0));
                                        }
                                        broadcast(ctx, "Тихий план принят. Действуйте синхронно.");
                                    }
                            )
                    )
            ));
        }

        if (ModIntegrations.hasWildfireGender() || ModIntegrations.hasSkinLayers()) {
            EVENTS.add(new ChoiceEvent(
                    "style_and_identity",
                    "Стиль и харизма",
                    "В мире, где важен образ героя, судьба награждает харизму.",
                    ChoiceCategory.BUFF_DEBUFF,
                    FateMode.CLASSIC,
                    0,
                    List.of(
                            new ChoiceOption(
                                    "charisma",
                                    "Харизма",
                                    "Герой деревни и удача: скидки ждут, а дроп радует.",
                                    ChoiceRarity.UNCOMMON,
                                    ctx -> {
                                        for (ServerPlayer p : ctx.players()) {
                                            p.addEffect(new MobEffectInstance(MobEffects.HERO_OF_THE_VILLAGE, 20 * 60 * 5, 0));
                                            p.addEffect(new MobEffectInstance(MobEffects.LUCK, 20 * 60 * 5, 0));
                                        }
                                        broadcast(ctx, "Стиль — тоже оружие. Даже жители это чувствуют.");
                                    }
                            ),
                            new ChoiceOption(
                                    "mystery_style",
                                    "Таинственный образ",
                                    "Невидимость на 45 секунд и скорость.",
                                    ChoiceRarity.COMMON,
                                    ctx -> {
                                        for (ServerPlayer p : ctx.players()) {
                                            p.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 20 * 45, 0));
                                            p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 20 * 60 * 2, 0));
                                        }
                                        broadcast(ctx, "Таинственный силуэт скрылся в тенях...");
                                    }
                            )
                    )
            ));
        }

        if (ModIntegrations.hasTaczTweaks() || ModIntegrations.hasYacl() || ModIntegrations.hasKotlinForForge()) {
            EVENTS.add(new ChoiceEvent(
                    "tech_pack_sync",
                    "Синхронизация модпака",
                    "Техническая магия сборки вмешивается в судьбу.",
                    ChoiceCategory.WORLD_RULE,
                    FateMode.ADVENTURE,
                    0,
                    List.of(
                            new ChoiceOption(
                                    "overclock",
                                    "Оверклок",
                                    "Спешка II и скорость I на 4 минуты — мир работает быстрее.",
                                    ChoiceRarity.UNCOMMON,
                                    ctx -> {
                                        for (ServerPlayer p : ctx.players()) {
                                            p.addEffect(new MobEffectInstance(MobEffects.DIG_SPEED, 20 * 60 * 4, 1));
                                            p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 20 * 60 * 4, 0));
                                        }
                                        broadcast(ctx, "Сборка синхронизирована. Темп повышен.");
                                    }
                            ),
                            new ChoiceOption(
                                    "stability_patch",
                                    "Патч стабильности",
                                    "Регенерация и сопротивление на 2 минуты.",
                                    ChoiceRarity.COMMON,
                                    ctx -> {
                                        for (ServerPlayer p : ctx.players()) {
                                            p.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 20 * 60 * 2, 0));
                                            p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 20 * 60 * 2, 0));
                                        }
                                        broadcast(ctx, "Стабильность восстановлена. Можно продолжать прохождение.");
                                    }
                            )
                    )
            ));
        }
        MassChoices.registerAll();
        MemeChoices.registerAll();
        TransformChoices.registerAll();
        CoopBodyChoices.registerAll();
        MemeModeChoices.registerAll();
        ChaosFunChoices.registerAll();
        MoreChaosChoices.registerAll();
        ChainChoices.registerAll();
        PermanentFateChoices.registerAll();
        ProceduralMegaChoices.registerAll();
    }

    public static List<ChoiceEvent> getEvents() {
        bootstrap();
        return Collections.unmodifiableList(EVENTS);
    }

    public static ChoiceEvent getById(String id) {
        bootstrap();
        for (ChoiceEvent e : EVENTS) {
            if (e.getId().equals(id)) return e;
        }
        return null;
    }

    public static List<ChoiceEvent> getEligible(FateMode mode, int gameMinutes) {
        bootstrap();
        List<ChoiceEvent> out = new ArrayList<>();
        for (ChoiceEvent e : EVENTS) {
            if (e.isAllowedFor(mode, gameMinutes)) out.add(e);
        }
        return out;
    }

    // -------- helpers --------

    private static void giveToAll(ChoiceContext ctx, ItemStack... stacks) {
        for (ServerPlayer p : ctx.players()) {
            for (ItemStack stack : stacks) {
                ItemStack copy = stack.copy();
                boolean added = p.getInventory().add(copy);
                if (!added || !copy.isEmpty()) {
                    ItemEntity it = new ItemEntity(p.level(), p.getX(), p.getY() + 0.5, p.getZ(), copy);
                    p.level().addFreshEntity(it);
                }
            }
        }
    }

    private static void broadcast(ChoiceContext ctx, String message) {
        Component text = Component.literal("§d[Судьба] §f" + message);
        for (ServerPlayer p : ctx.players()) {
            p.displayClientMessage(text, false);
        }
    }

    private static void spawnAroundPlayers(ChoiceContext ctx, EntityType<? extends Mob> type, int countPerPlayer) {
        for (ServerPlayer p : ctx.players()) {
            for (int i = 0; i < countPerPlayer; i++) {
                Mob mob = type.create(ctx.level());
                if (mob == null) continue;
                BlockPos pos = findSpawnPos(ctx.level(), p.blockPosition(), 4 + ctx.random().nextInt(4));
                mob.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, ctx.random().nextFloat() * 360f, 0);
                ctx.level().addFreshEntity(mob);
            }
        }
    }

    private static void spawnAroundPlayersAny(ChoiceContext ctx, EntityType<?> type, int countPerPlayer) {
        for (ServerPlayer p : ctx.players()) {
            for (int i = 0; i < countPerPlayer; i++) {
                var entity = type.create(ctx.level());
                if (entity == null) continue;
                BlockPos pos = findSpawnPos(ctx.level(), p.blockPosition(), 4 + ctx.random().nextInt(4));
                entity.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, ctx.random().nextFloat() * 360f, 0);
                ctx.level().addFreshEntity(entity);
            }
        }
    }

    private static BlockPos findSpawnPos(ServerLevel level, BlockPos origin, int radius) {
        for (int i = 0; i < 10; i++) {
            int dx = Mth.nextInt(level.random, -radius, radius);
            int dz = Mth.nextInt(level.random, -radius, radius);
            BlockPos pos = origin.offset(dx, 0, dz);
            BlockPos top = level.getHeightmapPos(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, pos);
            if (top.distSqr(origin) >= 4.0) {
                return top;
            }
        }
        return level.getHeightmapPos(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, origin.offset(radius, 0, 0));
    }

    private static ItemStack randomLoot(ChoiceContext ctx) {
        ItemStack[] pool = new ItemStack[]{
                new ItemStack(Items.IRON_INGOT, 6),
                new ItemStack(Items.GOLD_INGOT, 4),
                new ItemStack(Items.DIAMOND, 1),
                new ItemStack(Items.ENDER_PEARL, 2),
                new ItemStack(Items.EXPERIENCE_BOTTLE, 8),
                new ItemStack(Items.GOLDEN_APPLE, 1),
                new ItemStack(Items.TNT, 2),
                new ItemStack(Items.FIREWORK_ROCKET, 8),
                new ItemStack(Items.CAKE, 1),
                new ItemStack(Items.EMERALD, 5)
        };
        return pool[ctx.random().nextInt(pool.length)].copy();
    }
}
