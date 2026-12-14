package com.fatecraft.choice;

import com.fatecraft.compat.ModIntegrations;
import com.fatecraft.core.FateMode;
import com.fatecraft.donkey.DonkeyCurseManager;
import com.fatecraft.voice.SpeechChallengeManager;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.Random;

/**
 * Meme-pack choices requested by the squad + extra chaos.
 */
public final class MemeChoices {
    private static final Random R = new Random();

    private MemeChoices() {}

    public static void registerAll() {
        // === User-requested memes ===
        reg(ChoiceScope.GLOBAL, new ChoiceEvent(
                "meme_droid_scissors",
                "Дроид и ножницы",
                "Легендарный мем заезжает в мир. Кто-то явно взял ножницы не по назначению.",
                ChoiceCategory.CHAOS, FateMode.ADVENTURE, 0,
                List.of(
                        new ChoiceOption("droid_buff", "Режим дроида", "Скорость и хаст, но ты теперь \"механический\" (звуки наковальни при ходьбе).", ChoiceRarity.UNCOMMON, ctx -> {
                            for (ServerPlayer p : ctx.players()) {
                                p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 20 * 60 * 3, 1));
                                p.addEffect(new MobEffectInstance(MobEffects.DIG_SPEED, 20 * 60 * 3, 1));
                            }
                            ctx.broadcast("§7[МЕМ] §fДроид активирован. Ножницы убраны подальше... наверное.");
                        }),
                        new ChoiceOption("scissors_chaos", "Ножницы судьбы", "Всем ножницы, но случайный дебафф. Стрижка будет нервной.", ChoiceRarity.RARE, ctx -> {
                            for (ServerPlayer p : ctx.players()) {
                                p.addItem(new ItemStack(Items.SHEARS));
                                p.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 20 * 60, 0));
                            }
                            ctx.broadcast("§7[МЕМ] §cНожницы выданы. Никому не доверяй.");
                        })
                )
        ));

        reg(ChoiceScope.PERSONAL, new ChoiceEvent(
                "meme_vaster_gay",
                "Секрет Вастера",
                "Судьба раскрывает \"страшную\" правду Вастера. Это просто мем, расслабьтесь.",
                ChoiceCategory.FUN, FateMode.CLASSIC, 0,
                List.of(
                        new ChoiceOption("vaster_pride", "Принять судьбу", "Радужный бафф: скорость, прыжок и свечение. Вастер прекрасен.", ChoiceRarity.UNCOMMON, ctx -> {
                            for (ServerPlayer p : ctx.players()) {
                                p.addEffect(new MobEffectInstance(MobEffects.GLOWING, 20 * 60 * 2, 0));
                                p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 20 * 60 * 2, 1));
                                p.addEffect(new MobEffectInstance(MobEffects.JUMP, 20 * 60 * 2, 0));
                                p.getServer().getPlayerList().broadcastSystemMessage(Component.literal("§d[WTFate] §fВастер официально слишком харизматичен. §dЭто факт."), false);
                            }
                        }),
                        new ChoiceOption("vaster_denial", "Отрицать", "Отрицание даёт силу, но и неловкость: сопротивление + тошнота.", ChoiceRarity.COMMON, ctx -> {
                            for (ServerPlayer p : ctx.players()) {
                                p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 20 * 45, 0));
                                p.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 20 * 10, 0));
                            }
                            ctx.broadcast("§e[МЕМ] §fВастер попытался отрицать. Получилось смешно.");
                        }),
                        new ChoiceOption("vaster_kiss", "Подарить цветок", "Получаешь цветок и геройский бафф. Можно подарить \"Вастеру\".", ChoiceRarity.RARE, ctx -> {
                            for (ServerPlayer p : ctx.players()) {
                                p.addItem(new ItemStack(Items.POPPY));
                                p.addEffect(new MobEffectInstance(MobEffects.HERO_OF_THE_VILLAGE, 20 * 60, 0));
                                p.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 20 * 20, 0));
                            }
                            ctx.broadcast("§d[МЕМ] §fЦветок получен. Романтика уровня серверного чата.");
                        })
                )
        ));

        reg(ChoiceScope.GLOBAL, new ChoiceEvent(
                "meme_qstreq_solo",
                "qstreq соло плеер",
                "Судьба напоминает легенду: qstreq снова пытается тащить соло.",
                ChoiceCategory.FUN, FateMode.CLASSIC, 0,
                List.of(
                        new ChoiceOption("solo_buff", "Режим соло-носителя", "Все получают силу одиночки: скорость + сила, но голод.", ChoiceRarity.UNCOMMON, ctx -> {
                            for (ServerPlayer p : ctx.players()) {
                                p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 20 * 90, 0));
                                p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 20 * 90, 0));
                                p.addEffect(new MobEffectInstance(MobEffects.HUNGER, 20 * 30, 0));
                            }
                            ctx.broadcast("§6[МЕМ] §fqstreq активировал режим соло-плеера. Команда в шоке.");
                        }),
                        new ChoiceOption("solo_nerf", "Тиммейты нужны", "Соло отменяется: всем реген и сопротивление рядом друг с другом.", ChoiceRarity.COMMON, ctx -> {
                            for (ServerPlayer p : ctx.players()) {
                                p.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 20 * 45, 0));
                                p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 20 * 45, 0));
                            }
                            ctx.broadcast("§a[МЕМ] §fqstreq признал, что тиммейты тоже люди.");
                        }),
                        new ChoiceOption("solo_loot", "Соло-лут", "Случайному игроку (или тебе) выпадает лут соло-легенды.", ChoiceRarity.RARE, ctx -> {
                            ServerPlayer target = ctx.randomPlayer();
                            if (target != null) {
                                target.addItem(new ItemStack(Items.DIAMOND, 2));
                                target.addItem(new ItemStack(Items.COOKED_BEEF, 16));
                                ctx.broadcast("§e[МЕМ] §fСоло-лут достался §e" + target.getGameProfile().getName() + "§f. qstreq одобряет.");
                            }
                        })
                )
        ));

        // === The user's donkey example ===
        reg(ChoiceScope.PERSONAL, new ChoiceEvent(
                "donkey_netherite_sword",
                "Меч ценой достоинства",
                "Ты получаешь незеритовый меч... но становишься ослом. На тебе можно кататься.",
                ChoiceCategory.CHAOS, FateMode.CHAOS, 0,
                List.of(
                        new ChoiceOption("accept_donkey_sword", "Взять меч и стать ослом", "Незеритовый меч + проклятие осла на 3 минуты (другие могут ездить).", ChoiceRarity.LEGENDARY, ctx -> {
                            for (ServerPlayer p : ctx.players()) {
                                p.addItem(new ItemStack(Items.NETHERITE_SWORD));
                                DonkeyCurseManager.cursePlayer(p.serverLevel(), p, 180);
                            }
                            ctx.broadcast("§6[WTFate] §fКто-то продал достоинство за незеритовый меч. Уважительно.");
                        }),
                        new ChoiceOption("refuse_donkey", "Остаться человеком", "Никакого меча. Зато гордость и немного хлеба.", ChoiceRarity.COMMON, ctx -> {
                            for (ServerPlayer p : ctx.players()) {
                                p.addItem(new ItemStack(Items.BREAD, 3));
                            }
                            ctx.broadcast("§7[WTFate] §fИгрок выбрал человеческое достоинство. Скучно, но стабильно.");
                        })
                )
        ));

        // === Voice challenge (literal speech detection) ===
        reg(ChoiceScope.PERSONAL, new ChoiceEvent(
                "voice_poem_diamond_chest",
                "Стих за алмазную нагрудку",
                "Расскажи стих в голосовой чат — и получишь награду. Мод слушает буквально.",
                ChoiceCategory.CHAOS, FateMode.ADVENTURE, 0,
                List.of(
                        new ChoiceOption("poem_challenge", "Читать стих", "Получи алмазный нагрудник, но сначала скажи стих в войс (распознаётся голосом).", ChoiceRarity.RARE, ctx -> {
                            for (ServerPlayer p : ctx.players()) {
                                String poem = "Судьба дала мне нагрудник, но сначала стих";
                                SpeechChallengeManager.startChallenge(p,
                                        "«Я прочитал стих, судьба, дай нагрудник» (можно своими словами, главное ключевые слова)",
                                        List.of("стих", "судьба", "нагрудник", "прочитал", "дай"),
                                        60,
                                        () -> {
                                            p.addItem(new ItemStack(Items.DIAMOND_CHESTPLATE));
                                            p.displayClientMessage(Component.literal("§a[WTFate] §fСтих принят! Держи алмазный нагрудник."), false);
                                            p.level().playSound(null, p.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 1f, 1.2f);
                                        },
                                        () -> {
                                            p.addItem(new ItemStack(Items.LEATHER_CHESTPLATE));
                                            p.displayClientMessage(Component.literal("§c[WTFate] §fСтих не засчитан. Держи кожанку за попытку."), false);
                                        });
                            }
                        }),
                        new ChoiceOption("skip_poem", "Я стесняюсь", "Без стиха, но и награда скромная.", ChoiceRarity.COMMON, ctx -> {
                            give(ctx, new ItemStack(Items.IRON_CHESTPLATE));
                            ctx.broadcast("§7[WTFate] §fКто-то застеснялся читать стих. Железная нагрудка тоже норм.");
                        })
                )
        ));

        reg(ChoiceScope.PERSONAL, new ChoiceEvent(
                "voice_rap_for_loot",
                "Рэп за лут",
                "Судьба требует барс. Зачитай хоть что-то в голосовой чат!",
                ChoiceCategory.FUN, FateMode.ADVENTURE, 0,
                List.of(
                        new ChoiceOption("do_rap", "Зачитать", "Скажи фразу в войс — получишь золотые яблоки.", ChoiceRarity.UNCOMMON, ctx -> {
                            for (ServerPlayer p : ctx.players()) {
                                SpeechChallengeManager.startChallenge(p,
                                        "«Йо судьба дай лут» (или любые слова: судьба/лут/йо)",
                                        List.of("йо", "судьба", "лут", "дай", "реп", "рэп"),
                                        45,
                                        () -> {
                                            p.addItem(new ItemStack(Items.GOLDEN_APPLE, 2));
                                            p.displayClientMessage(Component.literal("§a[WTFate] §fБарс засчитан. Лут твой."), false);
                                        },
                                        () -> {
                                            p.displayClientMessage(Component.literal("§c[WTFate] §fРэп не прозвучал. Судьба разочарована."), false);
                                        });
                            }
                        }),
                        new ChoiceOption("no_rap", "Я не рэпер", "Ничего не получишь, но сохранишь самооценку.", ChoiceRarity.COMMON, ctx -> {
                            ctx.broadcast("§7[WTFate] §fИгрок отказался читать рэп. Позор? Нет. Да.");
                        })
                )
        ));

        // === More meme/chaos content ===
        reg(ChoiceScope.GLOBAL, new ChoiceEvent(
                "donkey_party",
                "Ослиная вечеринка",
                "Весь сервер превращается в цирк. Кто сегодня осёл?",
                ChoiceCategory.CHAOS, FateMode.CHAOS, 0,
                List.of(
                        new ChoiceOption("all_donkeys", "Все ослы", "Каждый становится ослом на 60 секунд. Катайтесь друг на друге.", ChoiceRarity.LEGENDARY, ctx -> {
                            for (ServerPlayer p : ctx.players()) {
                                DonkeyCurseManager.cursePlayer(p.serverLevel(), p, 60);
                            }
                            ctx.broadcast("§6[WTFate] §fОСЛИНАЯ ВЕЧЕРИНКА! Все стали ослами на минуту.");
                        }),
                        new ChoiceOption("one_donkey", "Один случайный осёл", "Случайный игрок становится ослом на 2 минуты.", ChoiceRarity.RARE, ctx -> {
                            ServerPlayer target = ctx.randomPlayer();
                            if (target != null) {
                                DonkeyCurseManager.cursePlayer(target.serverLevel(), target, 120);
                                ctx.broadcast("§6[WTFate] §fСлучайный осёл дня: §e" + target.getGameProfile().getName());
                            }
                        }),
                        new ChoiceOption("no_donkeys", "Никаких ослов", "Отмена цирка. Скучно.", ChoiceRarity.COMMON, ctx -> {
                            ctx.broadcast("§7[WTFate] §fОслиная вечеринка отменена. Ослы расстроены.");
                        })
                )
        ));

        reg(ChoiceScope.PERSONAL, new ChoiceEvent(
                "meme_inventory_roulette",
                "Рулетка инвентаря",
                "Судьба играет с твоим инвентарём. Мемы неизбежны.",
                ChoiceCategory.INVENTORY, FateMode.ADVENTURE, 0,
                List.of(
                        new ChoiceOption("pocket_sand", "Карманный песок", "Получаешь песок и слепоту врагам вокруг (ну, почти).", ChoiceRarity.COMMON, ctx -> {
                            for (ServerPlayer p : ctx.players()) {
                                p.addItem(new ItemStack(Items.SAND, 16));
                                p.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 20 * 5, 0));
                            }
                            ctx.broadcast("§e[МЕМ] §fКАРМАННЫЙ ПЕСОК!");
                        }),
                        new ChoiceOption("totem_or_totally_not", "Тотем... наверное", "Либо тотем, либо палка. Судьба любит приколы.", ChoiceRarity.RARE, ctx -> {
                            for (ServerPlayer p : ctx.players()) {
                                if (R.nextBoolean()) p.addItem(new ItemStack(Items.TOTEM_OF_UNDYING));
                                else p.addItem(new ItemStack(Items.STICK));
                            }
                            ctx.broadcast("§d[МЕМ] §fКто-то получил тотем. Кто-то палку. Жизнь честна.");
                        }),
                        new ChoiceOption("tnt_friendship", "Подарок дружбы", "TNT другу... то есть себе. С любовью.", ChoiceRarity.UNCOMMON, ctx -> {
                            for (ServerPlayer p : ctx.players()) {
                                p.addItem(new ItemStack(Items.TNT, 3));
                                p.addItem(new ItemStack(Items.FLINT_AND_STEEL));
                            }
                            ctx.broadcast("§c[МЕМ] §fДружеский TNT доставлен.");
                        })
                )
        ));

        reg(ChoiceScope.PERSONAL, new ChoiceEvent(
                "meme_speedrun_brain",
                "Мозг спидранера",
                "Твой мозг переключился в режим спидрана.",
                ChoiceCategory.BUFF_DEBUFF, FateMode.CLASSIC, 0,
                List.of(
                        new ChoiceOption("speedrun_mode", "Спидранить", "Скорость II + спешка, но максимум 4 сердца.", ChoiceRarity.RARE, ctx -> {
                            for (ServerPlayer p : ctx.players()) {
                                p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 20 * 120, 1));
                                p.addEffect(new MobEffectInstance(MobEffects.DIG_SPEED, 20 * 120, 1));
                                p.setHealth(Math.min(p.getHealth(), 8.0f));
                            }
                            ctx.broadcast("§e[МЕМ] §fРежим спидрана: быстро, страшно, на 4 сердцах.");
                        }),
                        new ChoiceOption("casual_mode", "Казуал", "Медленно, зато сытно и безопасно.", ChoiceRarity.COMMON, ctx -> {
                            for (ServerPlayer p : ctx.players()) {
                                p.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 20 * 60, 0));
                                p.addEffect(new MobEffectInstance(MobEffects.SATURATION, 20 * 10, 0));
                            }
                            ctx.broadcast("§a[МЕМ] §fКазуальный режим. Чай, печеньки, никакого стресса.");
                        })
                )
        ));

        reg(ChoiceScope.GLOBAL, new ChoiceEvent(
                "meme_world_troll",
                "Троллинг мира",
                "Мир решил подшутить над всеми сразу.",
                CategoryFallback(), FateMode.CHAOS, 0,
                List.of(
                        new ChoiceOption("floor_is_lava", "Пол это лава (почти)", "Всем огнестойкость, но вокруг огонь настроения.", ChoiceRarity.RARE, ctx -> {
                            for (ServerPlayer p : ctx.players()) {
                                p.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 20 * 90, 0));
                                p.setSecondsOnFire(2);
                            }
                            ctx.broadcast("§c[МЕМ] §fПол как бы лава. Но вам повезло... наверное.");
                        }),
                        new ChoiceOption("gravity_joke", "Шутка гравитации", "Прыгучесть и медленное падение всем.", ChoiceRarity.UNCOMMON, ctx -> {
                            for (ServerPlayer p : ctx.players()) {
                                p.addEffect(new MobEffectInstance(MobEffects.JUMP, 20 * 60, 4));
                                p.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 20 * 60, 0));
                            }
                            ctx.broadcast("§b[МЕМ] §fГравитация ушла на перекур.");
                        }),
                        new ChoiceOption("fake_peace", "Фальшивый мир", "Тишина... и вдруг подарок.", ChoiceRarity.COMMON, ctx -> {
                            give(ctx, new ItemStack(Items.COOKIE, 8));
                            ctx.broadcast("§a[МЕМ] §fМир дал печеньки. Подозрительно мирно.");
                        })
                )
        ));

        // More quick funny personal picks
        reg(ChoiceScope.PERSONAL, new ChoiceEvent(
                "meme_animal_sound", "Звериный вайб", "Судьба выдаёт тебе животное настроение.",
                ChoiceCategory.FUN, FateMode.CLASSIC, 0,
                List.of(
                        new ChoiceOption("cat_vibes", "Кот", "Ночное зрение и прыжок. Мяу.", ChoiceRarity.COMMON, ctx -> {
                            for (ServerPlayer p : ctx.players()) { p.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 20*120,0)); p.addEffect(new MobEffectInstance(MobEffects.JUMP,20*120,1)); }
                            ctx.broadcast("§d[МЕМ] §fКто-то стал котом. Мяу.");
                        }),
                        new ChoiceOption("frog_vibes", "Лягушка", "Прыжок + медленное падение. Ква.", ChoiceRarity.COMMON, ctx -> {
                            for (ServerPlayer p : ctx.players()) { p.addEffect(new MobEffectInstance(MobEffects.JUMP,20*120,2)); p.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING,20*120,0)); }
                            ctx.broadcast("§a[МЕМ] §fЛягушачий вайб активирован.");
                        }),
                        new ChoiceOption("goat_vibes", "Козёл", "Сопротивление отбрасыванию и сила. Бее.", ChoiceRarity.UNCOMMON, ctx -> {
                            for (ServerPlayer p : ctx.players()) { p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST,20*90,0)); p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE,20*90,0)); }
                            ctx.broadcast("§e[МЕМ] §fКозлиная энергия в чате.");
                        })
                )));

        reg(ChoiceScope.GLOBAL, new ChoiceEvent(
                "meme_social_experiment", "Социальный эксперимент", "Судьба проверяет вашу дружбу.",
                ChoiceCategory.CHAOS, FateMode.ADVENTURE, 0,
                List.of(
                        new ChoiceOption("share_food", "Поделиться едой", "Всем еда. Мир, дружба, жвачка.", ChoiceRarity.COMMON, ctx -> { give(ctx, new ItemStack(Items.COOKED_BEEF, 8)); ctx.broadcast("§a[МЕМ] §fСоцэксперимент пройден: все поели."); }),
                        new ChoiceOption("one_rich", "Один богатый", "Случайный игрок получает алмазы.", ChoiceRarity.RARE, ctx -> { ServerPlayer t = ctx.randomPlayer(); if (t!=null){ t.addItem(new ItemStack(Items.DIAMOND, 3)); ctx.broadcast("§b[МЕМ] §fБогатым стал §e"+t.getGameProfile().getName()); }}),
                        new ChoiceOption("everyone_suffers", "Все страдают", "Всем слабость, но зато смешно.", ChoiceRarity.UNCOMMON, ctx -> { for(ServerPlayer p:ctx.players()) p.addEffect(new MobEffectInstance(MobEffects.WEAKNESS,20*45,0)); ctx.broadcast("§c[МЕМ] §fСоцэксперимент провален. Все страдают."); })
                )));

        // Donkey + strong punishment/reward combos
        reg(ChoiceScope.PERSONAL, new ChoiceEvent(
                "donkey_diamond_pick", "Кирка осла", "Алмазная кирка... но ты осёл на 2 минуты.",
                ChoiceCategory.CHAOS, FateMode.ADVENTURE, 0,
                List.of(
                        new ChoiceOption("take_pick", "Взять кирку", "Алмазная кирка + ослиное проклятие (120с).", ChoiceRarity.RARE, ctx -> { for(ServerPlayer p:ctx.players()){ p.addItem(new ItemStack(Items.DIAMOND_PICKAXE)); DonkeyCurseManager.cursePlayer(p.serverLevel(), p, 120);} ctx.broadcast("§6[WTFate] §fКопать будет осёл. Но кирка алмазная."); }),
                        new ChoiceOption("no_pick", "Не брать", "Останешься человеком без кирки.", ChoiceRarity.COMMON, ctx -> { give(ctx,new ItemStack(Items.IRON_PICKAXE)); ctx.broadcast("§7[WTFate] §fКомпромисс: железная кирка, без ослиного позора."); })
                )));

        reg(ChoiceScope.PERSONAL, new ChoiceEvent(
                "donkey_elytra_dream", "Крылья осла", "Хочешь полетать? Сначала поосли.",
                ChoiceCategory.CHAOS, FateMode.CHAOS, 0,
                List.of(
                        new ChoiceOption("fake_elytra", "Почти элитры", "Фейерверки + левитация, но ты осёл.", ChoiceRarity.LEGENDARY, ctx -> { for(ServerPlayer p:ctx.players()){ p.addItem(new ItemStack(Items.FIREWORK_ROCKET, 16)); p.addEffect(new MobEffectInstance(MobEffects.LEVITATION, 20*8, 1)); DonkeyCurseManager.cursePlayer(p.serverLevel(), p, 90);} ctx.broadcast("§d[WTFate] §fОсёл почти полетел. Это было красиво."); }),
                        new ChoiceOption("safe_ground", "Остаться на земле", "Параплан не выдан. Зато безопасно.", ChoiceRarity.COMMON, ctx -> { give(ctx,new ItemStack(Items.FEATHER, 8)); ctx.broadcast("§7[WTFate] §fЗемля победила."); })
                )));

        // Target-player troll/help style event (global vote target by effect on randoms)
        reg(ChoiceScope.GLOBAL, new ChoiceEvent(
                "meme_random_target", "Случайная жертва судьбы", "Судьба выбирает жертву. Или героя.",
                ChoiceCategory.CHAOS, FateMode.ADVENTURE, 0,
                List.of(
                        new ChoiceOption("target_bless", "Случайного — в герои", "Случайный игрок получает мощные баффы и лут.", ChoiceRarity.RARE, ctx -> { ServerPlayer t=ctx.randomPlayer(); if(t!=null){ t.addItem(new ItemStack(Items.GOLDEN_APPLE,2)); t.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST,20*120,1)); t.addEffect(new MobEffectInstance(MobEffects.REGENERATION,20*30,1)); ctx.broadcast("§a[WTFate] §fСудьба выбрала героя: §e"+t.getGameProfile().getName()); }}),
                        new ChoiceOption("target_troll", "Случайного — в ослы", "Случайный игрок становится ослом на 90 секунд.", ChoiceRarity.RARE, ctx -> { ServerPlayer t=ctx.randomPlayer(); if(t!=null){ DonkeyCurseManager.cursePlayer(t.serverLevel(), t, 90); ctx.broadcast("§c[WTFate] §fСудьба выбрала жертву: §e"+t.getGameProfile().getName()); }}),
                        new ChoiceOption("target_all", "Всех поровну", "Никто не избран. Всем по конфете.", ChoiceRarity.COMMON, ctx -> { give(ctx,new ItemStack(Items.COOKIE,2)); ctx.broadcast("§7[WTFate] §fСудьба сегодня добрая. Всем печеньки."); })
                )));

        // more meme options
        reg(ChoiceScope.PERSONAL, new ChoiceEvent(
                "meme_hotbar_chaos", "Хотбар-челлендж", "Твоя судьба зависит от хотбара.",
                ChoiceCategory.INVENTORY, FateMode.CHAOS, 0,
                List.of(
                        new ChoiceOption("junk_gift", "Подарок хлама", "Получаешь ведро рыбы и всякую фигню.", ChoiceRarity.COMMON, ctx -> { give(ctx,new ItemStack(Items.PUFFERFISH_BUCKET), new ItemStack(Items.POISONOUS_POTATO,3), new ItemStack(Items.STICK,7)); ctx.broadcast("§e[МЕМ] §fХлам-лут доставлен."); }),
                        new ChoiceOption("golden_chaos", "Золотой хаос", "Золотая еда, но минус половина HP.", ChoiceRarity.RARE, ctx -> { for(ServerPlayer p:ctx.players()){ p.addItem(new ItemStack(Items.GOLDEN_CARROT,4)); p.setHealth(Math.max(2.0f, p.getHealth()/2)); } ctx.broadcast("§6[МЕМ] §fЗолото есть, HP нет."); }),
                        new ChoiceOption("bedrock_mind", "Майнкрафт-мозг", "Получаешь блоки и желание строить фигню.", ChoiceRarity.COMMON, ctx -> { give(ctx,new ItemStack(Items.DIRT,64), new ItemStack(Items.OAK_PLANKS,64)); ctx.broadcast("§7[МЕМ] §fСтроительный мусор получен."); })
                )));

        // Voice challenge with Wildfire gender meme
        reg(ChoiceScope.PERSONAL, new ChoiceEvent(
                "voice_gender_oath", "Клятва судьбе", "Хочешь бафф? Произнеси клятву в голосовой чат.",
                ChoiceCategory.CHAOS, FateMode.ADVENTURE, 0,
                List.of(
                        new ChoiceOption("swear_oath", "Произнести клятву", "Скажи \"клянусь судьбе\" в войс — получишь бафф и небольшой мем.", ChoiceRarity.RARE, ctx -> {
                            for (ServerPlayer p: ctx.players()) {
                                SpeechChallengeManager.startChallenge(p,
                                        "«Клянусь судьбе»",
                                        List.of("клянусь", "судьбе", "судьба", "клятва"),
                                        45,
                                        () -> {
                                            p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 20*120, 1));
                                            p.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 20*20, 1));
                                            ModIntegrations.cycleWildfireGender(p);
                                            p.displayClientMessage(Component.literal("§a[WTFate] §fКлятва принята. Бафф выдан, судьба усмехнулась."), false);
                                        },
                                        () -> {
                                            p.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 20*60, 0));
                                            p.displayClientMessage(Component.literal("§c[WTFate] §fКлятва не услышана. Судьба обиделась."), false);
                                        });
                            }
                        }),
                        new ChoiceOption("silent", "Промолчать", "Молчание — золото. Но лута нет.", ChoiceRarity.COMMON, ctx -> { ctx.broadcast("§7[WTFate] §fМолчание тоже выбор."); })
                )));

        // === More qstreq / vaster / local memes ===
        reg(ChoiceScope.GLOBAL, new ChoiceEvent(
                "meme_qstreq_solo_boss", "qstreq vs мир", "qstreq сказал, что затащит соло. Мир ответил.",
                ChoiceCategory.EVENT, FateMode.ADVENTURE, 0,
                List.of(
                        new ChoiceOption("qstreq_carry", "Дать ему шанс", "Всем скорость и сила — якобы для соло-керри.", ChoiceRarity.UNCOMMON, ctx -> { for(ServerPlayer p:ctx.players()){ p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED,20*120,1)); p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST,20*120,0)); } ctx.broadcast("§6[WTFate] §fqstreq пошёл соло-керрить. Пожелаем удачи... наверное."); }),
                        new ChoiceOption("qstreq_troll", "Подставить", "Вокруг qstreq-духа спавнятся курицы и шум.", ChoiceRarity.RARE, ctx -> { for(ServerPlayer p:ctx.players()){ for(int i=0;i<3;i++){ var c=EntityType.CHICKEN.create(p.serverLevel()); if(c!=null){ c.moveTo(p.getX()+R.nextInt(3)-1,p.getY(),p.getZ()+R.nextInt(3)-1,p.getYRot(),0); p.serverLevel().addFreshEntity(c);} } p.addItem(new ItemStack(Items.FEATHER,8)); } ctx.broadcast("§e[WTFate] §fqstreq хотел соло... получил куриный отряд."); }),
                        new ChoiceOption("qstreq_loot", "Соло-награда", "Случайному игроку незеритовый лом. Qstreq плачет.", ChoiceRarity.LEGENDARY, ctx -> { ServerPlayer t=ctx.randomPlayer(); if(t!=null){ t.addItem(new ItemStack(Items.NETHERITE_SCRAP)); t.addItem(new ItemStack(Items.GOLD_INGOT,4)); ctx.broadcast("§b[WTFate] §fСоло-награда ушла к §e"+t.getGameProfile().getName()+"§f. qstreq: \"Я ЖЕ СОЛО...\""); } })
                )));

        reg(ChoiceScope.PERSONAL, new ChoiceEvent(
                "meme_vaster_glowup", "Вастерский глоу-ап", "Вастер опять в центре внимания. Судьба это любит.",
                ChoiceCategory.FUN, FateMode.CLASSIC, 0,
                List.of(
                        new ChoiceOption("pink_power", "Розовая мощь", "Розовые баффы: реген + удача + свечение.", ChoiceRarity.UNCOMMON, ctx -> { for(ServerPlayer p:ctx.players()){ p.addEffect(new MobEffectInstance(MobEffects.REGENERATION,20*30,0)); p.addEffect(new MobEffectInstance(MobEffects.LUCK,20*120,0)); p.addEffect(new MobEffectInstance(MobEffects.GLOWING,20*60,0)); p.addItem(new ItemStack(Items.PINK_WOOL,1)); } ctx.broadcast("§d[WTFate] §fВастерский глоу-ап произошёл. Сервер ослеплён харизмой."); }),
                        new ChoiceOption("drama", "Драма", "Слабость всем врагам в твоём сердце, но и тебе минус еда.", ChoiceRarity.COMMON, ctx -> { for(ServerPlayer p:ctx.players()){ p.addEffect(new MobEffectInstance(MobEffects.HUNGER,20*20,0)); p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST,20*60,0)); } ctx.broadcast("§c[WTFate] §fДрама-режим: Вастер пострадал красиво."); })
                )));

        reg(ChoiceScope.GLOBAL, new ChoiceEvent(
                "meme_droid_vs_scissors_final", "Финал: Дроид vs Ножницы", "Эпичная битва мемов. Дроид снова встретил ножницы.",
                ChoiceCategory.CHAOS, FateMode.ADVENTURE, 0,
                List.of(
                        new ChoiceOption("team_droid", "Команда Дроида", "Железные големы? Нет. Зато железо и защита.", ChoiceRarity.UNCOMMON, ctx -> { give(ctx,new ItemStack(Items.IRON_INGOT,12), new ItemStack(Items.SHIELD,1)); for(ServerPlayer p:ctx.players()) p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE,20*60,0)); ctx.broadcast("§7[WTFate] §fКоманда Дроида победила. Ножницы конфискованы."); }),
                        new ChoiceOption("team_scissors", "Команда Ножниц", "Ножницы всем! И немного хаоса.", ChoiceRarity.UNCOMMON, ctx -> { give(ctx,new ItemStack(Items.SHEARS,1)); for(ServerPlayer p:ctx.players()) p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED,20*60,1)); ctx.broadcast("§e[WTFate] §fКоманда Ножниц победила. Волосы в опасности."); }),
                        new ChoiceOption("both_lose", "Оба проиграли", "Судьба смеётся: всем торт.", ChoiceRarity.COMMON, ctx -> { give(ctx,new ItemStack(Items.CAKE,1)); ctx.broadcast("§d[WTFate] §fДроид и Ножницы подружились. Торт всем."); })
                )));

        // === Even more chaos ===
        reg(ChoiceScope.PERSONAL, new ChoiceEvent(
                "meme_awkward_tp", "Неловкий телепорт", "Судьба телепортирует тебя чуть-чуть. Просто чтобы было неловко.",
                ChoiceCategory.TELEPORT, FateMode.CLASSIC, 0,
                List.of(
                        new ChoiceOption("tp_up", "Вверх", "Телепорт на 20 блоков вверх. Удачи.", ChoiceRarity.RARE, ctx -> { for(ServerPlayer p:ctx.players()){ p.teleportTo(p.getX(), p.getY()+20, p.getZ()); p.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING,20*10,0)); } ctx.broadcast("§b[WTFate] §fНеловкий подъём."); }),
                        new ChoiceOption("tp_random", "Куда-нибудь", "Случайный короткий телепорт.", ChoiceRarity.UNCOMMON, ctx -> { for(ServerPlayer p:ctx.players()){ double dx=(R.nextInt(40)-20); double dz=(R.nextInt(40)-20); p.teleportTo(p.getX()+dx, p.getY()+2, p.getZ()+dz); } ctx.broadcast("§d[WTFate] §fКороткий телепорт-рандом."); }),
                        new ChoiceOption("no_tp", "Не надо", "Остаёшься на месте. Судьба пожала плечами.", ChoiceRarity.COMMON, ctx -> { ctx.broadcast("§7[WTFate] §fТелепорт отменён. Стабильность — миф."); })
                )));

        reg(ChoiceScope.GLOBAL, new ChoiceEvent(
                "meme_chat_or_die", "Болтай или страдай", "Судьба требует социализации. В реальности это войс-ивент.",
                ChoiceCategory.FUN, FateMode.ADVENTURE, 0,
                List.of(
                        new ChoiceOption("social_buff", "Соц-бафф", "Всем скорость если вы общаетесь. В любом случае скорость.", ChoiceRarity.COMMON, ctx -> { for(ServerPlayer p:ctx.players()) p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED,20*60,0)); ctx.broadcast("§a[WTFate] §fСоциализация засчитана. Всем скорость."); }),
                        new ChoiceOption("awkward_silence", "Неловкое молчание", "Всем свечение. Теперь вас видно.", ChoiceRarity.UNCOMMON, ctx -> { for(ServerPlayer p:ctx.players()) p.addEffect(new MobEffectInstance(MobEffects.GLOWING,20*60,0)); ctx.broadcast("§e[WTFate] §fНеловкое молчание... зато все светитесь."); })
                )));

        // ensure MassChoices has been bootstrapped; this class is called from it.
    }

    private static void reg(ChoiceScope scope, ChoiceEvent event) {
        // Register with explicit scope by wrapping.
        ChoiceRegistry.register(new ChoiceEvent(
                event.getId(), event.getTitle(), event.getDescription(), event.getCategory(), event.getMinMode(), event.getMinGameMinutes(), event.getOptions(), scope
        ));
    }

    private static ChoiceCategory CategoryFallback() {
        return ChoiceCategory.CHAOS;
    }

    private static void give(ChoiceContext ctx, ItemStack... stacks) {
        for (ServerPlayer p : ctx.players()) {
            for (ItemStack s : stacks) p.addItem(s.copy());
        }
    }
}
