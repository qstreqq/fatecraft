package com.fatecraft.choice;

import com.fatecraft.core.FateMode;
import com.fatecraft.donkey.DonkeyCurseManager;
import com.fatecraft.state.GamblerManager;
import com.fatecraft.state.PlayerStateManager;
import com.fatecraft.state.SuperToolManager;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.entity.projectile.LargeFireball;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.Random;

public final class MoreChaosChoices {
    private static final Random R = new Random();

    private MoreChaosChoices() {}

    public static void registerAll() {
        // 1. Russian roulette social
        regP("roulette_social", "Социальная рулетка", "Кто-то сейчас станет главным героем... или мемом.", ChoiceCategory.CHAOS, FateMode.CHAOS, 0, List.of(
                opt("hero", "Сделать героя", "Случайный игрок получает силу, скорость и тотем.", ChoiceRarity.RARE, ctx -> {
                    ServerPlayer p = ctx.randomPlayer();
                    if (p == null) return;
                    p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 20 * 120, 1));
                    p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 20 * 120, 1));
                    p.addEffect(new MobEffectInstance(MobEffects.GLOWING, 20 * 120, 0));
                    p.getInventory().add(new ItemStack(Items.TOTEM_OF_UNDYING));
                    broadcast(ctx, "§e" + p.getGameProfile().getName() + "§f выбран героем этого эпизода. Не облажайся.");
                    title(ctx, "ГЕРОЙ: " + p.getGameProfile().getName());
                    sound(ctx, SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 0.9f, 1.0f);
                }),
                opt("clown", "Сделать клоуна", "Случайный игрок становится маленьким, громким и очень заметным.", ChoiceRarity.UNCOMMON, ctx -> {
                    ServerPlayer p = ctx.randomPlayer();
                    if (p == null) return;
                    com.fatecraft.body.BodyModifierManager.apply(ctx.level(), p, com.fatecraft.body.BodyModifierManager.BodyMod.TINY, 120);
                    p.addEffect(new MobEffectInstance(MobEffects.GLOWING, 20 * 120, 0));
                    p.addEffect(new MobEffectInstance(MobEffects.JUMP, 20 * 120, 2));
                    give(ctx, p, new ItemStack(Items.SLIME_BALL, 16));
                    give(ctx, p, new ItemStack(Items.BELL, 1));
                    broadcast(ctx, "§e" + p.getGameProfile().getName() + "§f теперь клоун судьбы. Уважайте профессию.");
                    title(ctx, "КЛОУН: " + p.getGameProfile().getName());
                    sound(ctx, SoundEvents.NOTE_BLOCK_PLING.value(), 1.0f, 1.8f);
                })
        ));

        // 2. Big storm
        reg("storm_10", "10 ВЫБОРОВ ПОДРЯД", "Судьба разогналась. Кто-то нажал на газ.", ChoiceCategory.MEGA, FateMode.CHAOS, 10, List.of(
                opt("do_it", "ПРИНЯТЬ СУДЬБУ", "Запускает 10 быстрых выборов подряд.", ChoiceRarity.LEGENDARY, ctx -> {
                    ChoiceManager.startBurst(ctx.level(), 10, 12);
                    broadcast(ctx, "§c§l10 ВЫБОРОВ ПОДРЯД. ДЕРЖИТЕСЬ.");
                    sound(ctx, SoundEvents.RAID_HORN.value(), 1.0f, 1.0f);
                }),
                opt("coward", "Попросить пощады", "Не 10... а всего 5. Судьба милостива (нет).", ChoiceRarity.CURSED, ctx -> {
                    ChoiceManager.startBurst(ctx.level(), 5, 15);
                    broadcast(ctx, "Ладно, только 5 быстрых выборов. Слабачки.");
                    sound(ctx, SoundEvents.VILLAGER_NO, 1.0f, 0.8f);
                })
        ));

        // 3. Floor lava panic
        regP("floor_hot", "Пол подозрительно тёплый", "Это не лава. Пока не лава.", ChoiceCategory.CHAOS, FateMode.ADVENTURE, 0, List.of(
                opt("parkour", "Паркур-тест", "Всем скорость и прыгучесть на 90 сек.", ChoiceRarity.UNCOMMON, ctx -> {
                    addEffectAll(ctx, MobEffects.MOVEMENT_SPEED, 20 * 90, 1);
                    addEffectAll(ctx, MobEffects.JUMP, 20 * 90, 1);
                    broadcast(ctx, "Пол горячий в переносном смысле. БЕГОМ.");
                    sound(ctx, SoundEvents.BLAZE_SHOOT, 0.8f, 1.0f);
                }),
                opt("fakeout", "Фейк-лава", "Никакой лавы. Но 5 TNT сверху для атмосферы.", ChoiceRarity.RARE, ctx -> {
                    for (ServerPlayer p : ctx.players()) {
                        for (int i = 0; i < 3; i++) {
                            PrimedTnt tnt = EntityType.TNT.create(ctx.level());
                            if (tnt == null) continue;
                            tnt.moveTo(p.getX() + (R.nextInt(5) - 2), p.getY() + 12 + i * 2, p.getZ() + (R.nextInt(5) - 2));
                            tnt.setFuse(60 + R.nextInt(40));
                            ctx.level().addFreshEntity(tnt);
                        }
                    }
                    broadcast(ctx, "ХАХА. НЕ ЛАВА. ПРОСТО ТНТ.");
                    sound(ctx, SoundEvents.TNT_PRIMED, 1.0f, 0.7f);
                })
        ));

        // 4. Swap brains/body modes
        regP("body_roulette", "Рулетка тела", "Тело сегодня — сюрприз.", ChoiceCategory.COOP, FateMode.ADVENTURE, 0, List.of(
                opt("tiny_all", "Все мелкие", "Все становятся мелкими на 2 минуты.", ChoiceRarity.UNCOMMON, ctx -> {
                    for (ServerPlayer p : ctx.players()) {
                        com.fatecraft.body.BodyModifierManager.apply(ctx.level(), p, com.fatecraft.body.BodyModifierManager.BodyMod.TINY, 120);
                    }
                    broadcast(ctx, "Теперь вы все карманные.");
                    sound(ctx, SoundEvents.CHICKEN_EGG, 0.8f, 0.6f);
                }),
                opt("giant_all", "Все огромные", "Все становятся огромными на 2 минуты.", ChoiceRarity.RARE, ctx -> {
                    for (ServerPlayer p : ctx.players()) {
                        com.fatecraft.body.BodyModifierManager.apply(ctx.level(), p, com.fatecraft.body.BodyModifierManager.BodyMod.GIANT, 120);
                    }
                    broadcast(ctx, "БОЛЬШИЕ ПРОБЛЕМЫ.");
                    sound(ctx, SoundEvents.IRON_GOLEM_STEP, 1.0f, 0.6f);
                }),
                opt("random_mix", "Микс", "Каждому случайный размер.", ChoiceRarity.RARE, ctx -> {
                    com.fatecraft.body.BodyModifierManager.BodyMod[] modes = com.fatecraft.body.BodyModifierManager.BodyMod.values();
                    for (ServerPlayer p : ctx.players()) {
                        com.fatecraft.body.BodyModifierManager.BodyMod m = modes[R.nextInt(modes.length)];
                        com.fatecraft.body.BodyModifierManager.apply(ctx.level(), p, m, 120);
                    }
                    broadcast(ctx, "Каждому свой размер. Это честно? Нет.");
                })
        ));

        // 5. Meme animal parade
        regP("animal_parade", "Зоопарад", "Мир превращается в мемный зоопарк.", ChoiceCategory.MOBS, FateMode.ADVENTURE, 0, List.of(
                opt("cute", "Милый парад", "Куры, свиньи, коровы, овцы вокруг всех.", ChoiceRarity.COMMON, ctx -> {
                    for (ServerPlayer p : ctx.players()) {
                        spawnAt(ctx.level(), EntityType.CHICKEN, around(p, 2), 6);
                        spawnAt(ctx.level(), EntityType.PIG, around(p, 2), 3);
                        spawnAt(ctx.level(), EntityType.SHEEP, around(p, 2), 3);
                    }
                    broadcast(ctx, "Зоопарк приехал. Погладь кого-нибудь.");
                    sound(ctx, SoundEvents.CHICKEN_AMBIENT, 0.9f, 1.0f);
                }),
                opt("cursed", "Проклятый парад", "Жабы, пчёлы, панды и странная энергия.", ChoiceRarity.UNCOMMON, ctx -> {
                    for (ServerPlayer p : ctx.players()) {
                        spawnAt(ctx.level(), EntityType.FROG, around(p, 2), 4);
                        spawnAt(ctx.level(), EntityType.BEE, around(p, 2), 4);
                        spawnAt(ctx.level(), EntityType.PANDA, around(p, 3), 2);
                        p.addEffect(new MobEffectInstance(MobEffects.JUMP, 20 * 45, 2));
                    }
                    broadcast(ctx, "Проклятый зоопарк открыт. Билеты не возвращаются.");
                    sound(ctx, SoundEvents.FROG_AMBIENT, 0.9f, 1.0f);
                })
        ));

        // 6. Inventory dare
        regP("inventory_dare", "Смелость инвентаря", "Судьба смотрит на твой инвентарь и смеётся.", ChoiceCategory.INVENTORY, FateMode.CHAOS, 0, List.of(
                opt("gift_trash", "Подарок-мусор", "Всем случайную кучу бесполезного.", ChoiceRarity.COMMON, ctx -> {
                    ItemStack[] junk = {new ItemStack(Items.DEAD_BUSH, 16), new ItemStack(Items.SNOWBALL, 16), new ItemStack(Items.EGG, 8), new ItemStack(Items.PUFFERFISH, 2), new ItemStack(Items.STICK, 32)};
                    for (ServerPlayer p : ctx.players()) {
                        p.getInventory().add(junk[R.nextInt(junk.length)].copy());
                        p.getInventory().add(junk[R.nextInt(junk.length)].copy());
                    }
                    broadcast(ctx, "Подарки от судьбы! ...это мусор.");
                    sound(ctx, SoundEvents.ITEM_PICKUP, 0.8f, 0.5f);
                }),
                opt("golden_moment", "Золотой момент", "Всем золотое яблоко, но и голод.", ChoiceRarity.UNCOMMON, ctx -> {
                    for (ServerPlayer p : ctx.players()) {
                        p.getInventory().add(new ItemStack(Items.GOLDEN_APPLE));
                        p.addEffect(new MobEffectInstance(MobEffects.HUNGER, 20 * 20, 1));
                    }
                    broadcast(ctx, "Золотое яблоко есть. Сытость — нет.");
                    sound(ctx, SoundEvents.PLAYER_BURP, 0.8f, 0.6f);
                })
        ));

        // 7. Sky gift
        regP("sky_gift", "Подарок с неба", "Смотри вверх. Или не смотри.", ChoiceCategory.EVENT, FateMode.ADVENTURE, 0, List.of(
                opt("loot_drop", "Лут-дроп", "Над каждым игроком падает сундуковая добыча (железо/еда).", ChoiceRarity.UNCOMMON, ctx -> {
                    for (ServerPlayer p : ctx.players()) {
                        drop(ctx.level(), p.getX(), p.getY() + 15, p.getZ(), new ItemStack(Items.IRON_INGOT, 6));
                        drop(ctx.level(), p.getX() + 0.5, p.getY() + 16, p.getZ(), new ItemStack(Items.COOKED_BEEF, 4));
                    }
                    broadcast(ctx, "С неба падает лут! Почти как аирдроп.");
                    sound(ctx, SoundEvents.FIREWORK_ROCKET_LAUNCH, 0.8f, 1.0f);
                }),
                opt("anvil_drop", "Тяжёлый дроп", "Над каждым игроком падает наковальня (осторожно!).", ChoiceRarity.RARE, ctx -> {
                    for (ServerPlayer p : ctx.players()) {
                        BlockPos top = p.blockPosition().above(12);
                        if (ctx.level().isEmptyBlock(top)) {
                            ctx.level().setBlock(top, net.minecraft.world.level.block.Blocks.ANVIL.defaultBlockState(), 3);
                        }
                    }
                    broadcast(ctx, "С неба падает... НАКОВАЛЬНЯ. БЕГИ.");
                    sound(ctx, SoundEvents.ANVIL_FALL, 1.0f, 0.8f);
                })
        ));

        // 8. Everyone becomes donkey meme
        regP("donkey_party", "Ослиная вечеринка", "Ясно. Без вопросов.", ChoiceCategory.MEME, FateMode.CHAOS, 0, List.of(
                opt("one_donkey", "Один осёл", "Случайный игрок становится ослом на 90 сек.", ChoiceRarity.UNCOMMON, ctx -> {
                    ServerPlayer p = ctx.randomPlayer();
                    if (p == null) return;
                    DonkeyCurseManager.cursePlayer(p.serverLevel(), p, 90);
                    broadcast(ctx, "§e" + p.getGameProfile().getName() + "§f — осёл вечера. Классика.");
                    sound(ctx, SoundEvents.DONKEY_AMBIENT, 1.0f, 1.0f);
                }),
                opt("all_donkeys", "ВСЕ ОСЛЫ", "Все становятся ослами на 45 сек. Цирк.", ChoiceRarity.RARE, ctx -> {
                    for (ServerPlayer p : ctx.players()) {
                        DonkeyCurseManager.cursePlayer(p.serverLevel(), p, 45);
                    }
                    broadcast(ctx, "ВСЕ В ОСЛОВ. ЭТО НЕ УЧЕБНАЯ ТРЕВОГА.");
                    sound(ctx, SoundEvents.DONKEY_ANGRY, 1.0f, 0.8f);
                })
        ));

        // 9. Voice/meme challenge lite (no STT required)
        regP("shout_meme", "Мемный выкрик", "Скажи это вслух. Или просто прочитай и покрасься.", ChoiceCategory.MEME, FateMode.ADVENTURE, 0, List.of(
                opt("gromko", "ГРОМКО", "Скажи 'СУДЬБА' вслух. Получи силу и скорость.", ChoiceRarity.COMMON, ctx -> {
                    addEffectAll(ctx, MobEffects.DAMAGE_BOOST, 20 * 45, 0);
                    addEffectAll(ctx, MobEffects.MOVEMENT_SPEED, 20 * 45, 0);
                    broadcast(ctx, "Кто не крикнул 'СУДЬБА' — всё равно получил бафф. Но стыдно.");
                    sound(ctx, SoundEvents.PLAYER_LEVELUP, 0.7f, 1.3f);
                }),
                opt("tihonko", "тихонко", "Скажи 'я боюсь' шёпотом. Получи невидимость.", ChoiceRarity.COMMON, ctx -> {
                    addEffectAll(ctx, MobEffects.INVISIBILITY, 20 * 45, 0);
                    addEffectAll(ctx, MobEffects.MOVEMENT_SPEED, 20 * 45, 0);
                    broadcast(ctx, "Тихо... страшно... но быстро.");
                    sound(ctx, SoundEvents.AMBIENT_CAVE.value(), 0.4f, 1.8f);
                })
        ));

        // 10. Ultra chaos: random bad+good
        regP("chaos_coin", "Монетка хаоса", "50/50. Но оба варианта странные.", ChoiceCategory.CHAOS, FateMode.CHAOS, 0, List.of(
                opt("lucky", "Повезло", "Сила II, реген, сытость.", ChoiceRarity.RARE, ctx -> {
                    addEffectAll(ctx, MobEffects.DAMAGE_BOOST, 20 * 90, 1);
                    addEffectAll(ctx, MobEffects.REGENERATION, 20 * 20, 1);
                    addEffectAll(ctx, MobEffects.SATURATION, 20 * 5, 0);
                    broadcast(ctx, "Монетка сказала: ПОВЕЗЛО. Редкий момент.");
                    sound(ctx, SoundEvents.PLAYER_LEVELUP, 0.9f, 1.1f);
                }),
                opt("unlucky", "Не повезло", "Тошнота, тьма, но зато сопротивление.", ChoiceRarity.CURSED, ctx -> {
                    addEffectAll(ctx, MobEffects.CONFUSION, 20 * 15, 0);
                    addEffectAll(ctx, MobEffects.DARKNESS, 20 * 10, 0);
                    addEffectAll(ctx, MobEffects.DAMAGE_RESISTANCE, 20 * 60, 1);
                    broadcast(ctx, "Монетка сказала: НЕ ПОВЕЗЛО. Но ты живучий.");
                    sound(ctx, SoundEvents.WITCH_CELEBRATE, 0.8f, 1.0f);
                })
        ));

        // 11. Speedrun pressure
        reg("speedrun_mode", "Скоростной режим", "Судьба хочет контент.", ChoiceCategory.EVENT, FateMode.ADVENTURE, 5, List.of(
                opt("go_fast", "ГОУ ФАСТ", "Всем скорость III и спешка II на 2 минуты.", ChoiceRarity.RARE, ctx -> {
                    addEffectAll(ctx, MobEffects.MOVEMENT_SPEED, 20 * 120, 2);
                    addEffectAll(ctx, MobEffects.DIG_SPEED, 20 * 120, 1);
                    broadcast(ctx, "СПИДРАН НАЧАЛСЯ. НОГИ В РУКИ.");
                    sound(ctx, SoundEvents.FIREWORK_ROCKET_LARGE_BLAST, 0.8f, 1.3f);
                }),
                opt("go_slow", "ГОУ СЛОУ", "Всем медлительность, но сила и сопротивление.", ChoiceRarity.UNCOMMON, ctx -> {
                    addEffectAll(ctx, MobEffects.MOVEMENT_SLOWDOWN, 20 * 90, 1);
                    addEffectAll(ctx, MobEffects.DAMAGE_BOOST, 20 * 90, 1);
                    addEffectAll(ctx, MobEffects.DAMAGE_RESISTANCE, 20 * 90, 0);
                    broadcast(ctx, "Медленно... но опасно.");
                    sound(ctx, SoundEvents.ANVIL_LAND, 0.4f, 0.7f);
                })
        ));

        // 12. Brainrot storm combo
        reg("brainrot_storm", "Брейнрот-шторм", "Судьба выбрала формат контента.", ChoiceCategory.MEME, FateMode.CHAOS, 0, List.of(
                opt("adhd_all", "СДВГ ВСЕМ", "Всем СДВГ-режим на 45 сек.", ChoiceRarity.CURSED, ctx -> {
                    for (ServerPlayer p : ctx.players()) {
                        PlayerStateManager.setMode(p.serverLevel(), p, PlayerStateManager.Mode.ADHD, 45);
                    }
                    broadcast(ctx, "ВНИМАНИЕ ВСЕХ... ой, что это там блестит?");
                    sound(ctx, SoundEvents.NOTE_BLOCK_PLING.value(), 1.0f, 1.9f);
                }),
                opt("bhop_all", "BHOP ВСЕМ", "Всем BHOP-режим на 45 сек.", ChoiceRarity.RARE, ctx -> {
                    for (ServerPlayer p : ctx.players()) {
                        PlayerStateManager.setMode(p.serverLevel(), p, PlayerStateManager.Mode.BHOP, 45);
                    }
                    broadcast(ctx, "ВСЕ НА БХОП. ПОЛ — ЛАВА (в душе).");
                    sound(ctx, SoundEvents.FIREWORK_ROCKET_LAUNCH, 0.8f, 1.2f);
                }),
                opt("mix", "Микс", "Половине СДВГ, половине BHOP.", ChoiceRarity.RARE, ctx -> {
                    List<ServerPlayer> players = ctx.players();
                    for (int i = 0; i < players.size(); i++) {
                        ServerPlayer p = players.get(i);
                        if (i % 2 == 0) PlayerStateManager.setMode(p.serverLevel(), p, PlayerStateManager.Mode.ADHD, 45);
                        else PlayerStateManager.setMode(p.serverLevel(), p, PlayerStateManager.Mode.BHOP, 45);
                    }
                    broadcast(ctx, "Контент-разделение: СДВГ vs BHOP. Красиво.");
                })
        ));

        // 13. Super pickaxe
        regP("super_pickaxe", "Супер-инструмент судьбы", "Копать по-старому слишком скучно.", ChoiceCategory.INVENTORY, FateMode.ADVENTURE, 0, List.of(
                opt("pick_10x10", "Супер-кирка 10x10", "Выдаёт кирку, которая ломает область 10x10.", ChoiceRarity.LEGENDARY, ctx -> {
                    ItemStack pick = SuperToolManager.createSuperPickaxe10x10();
                    for (ServerPlayer p : ctx.players()) {
                        give(ctx, p, pick.copy());
                    }
                    broadcast(ctx, "§dСУПЕР-КИРКА! §fКопай красиво. Или страшно.");
                    sound(ctx, SoundEvents.ANVIL_USE, 0.8f, 1.2f);
                }),
                opt("normal_pick", "Скучная кирка", "Обычная незеритовая кирка. Зато честно.", ChoiceRarity.UNCOMMON, ctx -> {
                    for (ServerPlayer p : ctx.players()) {
                        ItemStack pick = new ItemStack(Items.NETHERITE_PICKAXE);
                        pick.enchant(Enchantments.BLOCK_EFFICIENCY, 3);
                        pick.enchant(Enchantments.UNBREAKING, 2);
                        give(ctx, p, pick);
                    }
                    broadcast(ctx, "Ладно, вот нормальная кирка. Без магии 10x10.");
                    sound(ctx, SoundEvents.ITEM_PICKUP, 0.8f, 1.0f);
                })
        ));

        // 14. Upgrader gift
        regP("upgrader_gift", "Подарок от инженера", "Апгрейдер — штука редкая. Обычно только в креативе.", ChoiceCategory.EVENT, FateMode.ADVENTURE, 0, List.of(
                opt("give_upgrader", "Выдать апгрейдер", "Даёт апгрейдер (если мод установлен).", ChoiceRarity.RARE, ctx -> {
                    boolean any = false;
                    for (ServerPlayer p : ctx.players()) {
                        ItemStack up = SuperToolManager.createUpgraderItem();
                        if (!up.isEmpty()) {
                            give(ctx, p, up);
                            any = true;
                        } else {
                            // fallback: give a netherite scrap as consolation
                            give(ctx, p, new ItemStack(Items.NETHERITE_SCRAP, 2));
                        }
                    }
                    if (any) {
                        broadcast(ctx, "Апгрейдер выдан! Теперь улучшайте всё подряд.");
                        sound(ctx, SoundEvents.SMITHING_TABLE_USE, 0.9f, 1.0f);
                    } else {
                        broadcast(ctx, "Апгрейдер не найден (мод не установлен?) — держите утешительный лом.");
                        sound(ctx, SoundEvents.VILLAGER_NO, 0.8f, 1.0f);
                    }
                }),
                opt("give_two", "Два апгрейдера", "Два апгрейдера! Хаос удваивается.", ChoiceRarity.LEGENDARY, ctx -> {
                    boolean any = false;
                    for (ServerPlayer p : ctx.players()) {
                        ItemStack up = SuperToolManager.createUpgraderItem();
                        if (!up.isEmpty()) {
                            give(ctx, p, up.copy());
                            give(ctx, p, up.copy());
                            any = true;
                        } else {
                            give(ctx, p, new ItemStack(Items.DIAMOND, 4));
                        }
                    }
                    if (any) {
                        broadcast(ctx, "§6ДВА АПГРЕЙДЕРА! §fИнженерия пошла не по плану.");
                        sound(ctx, SoundEvents.ANVIL_USE, 0.9f, 1.3f);
                    } else {
                        broadcast(ctx, "Апгрейдера нет в сборке, зато есть алмазы.");
                    }
                })
        ));

        // 15. Gambler
        regP("ludoman", "ЛУДОМАН", "Азарт — это страшная сила.", ChoiceCategory.MEME, FateMode.CHAOS, 0, List.of(
                opt("become_gambler", "Стать лудоманом", "На 2 минуты нельзя ломать/ставить блоки. Только апгрейдер (выдаётся).", ChoiceRarity.CURSED, ctx -> {
                    for (ServerPlayer p : ctx.players()) {
                        ItemStack up = SuperToolManager.createUpgraderItem();
                        if (!up.isEmpty()) {
                            give(ctx, p, up);
                        } else {
                            // if no upgrader mod, give a funny substitute
                            give(ctx, p, new ItemStack(Items.GOLDEN_HOE));
                            p.displayClientMessage(Component.literal("§7(Апгрейдер не найден — лудомань золотой мотыгой)"), false);
                        }
                        GamblerManager.apply(ctx.level(), p, 120);
                    }
                    broadcast(ctx, "§6ЛУДОМАНИЯ! §fРуки чешутся... но блоки трогать нельзя.");
                    sound(ctx, SoundEvents.VILLAGER_TRADE, 0.9f, 0.8f);
                }),
                opt("resist", "Сопротивляться азарту", "Нет лудомании. Просто +удача на минуту.", ChoiceRarity.COMMON, ctx -> {
                    addEffectAll(ctx, MobEffects.LUCK, 20 * 60, 1);
                    broadcast(ctx, "Ты победил азарт. Пока что.");
                    sound(ctx, SoundEvents.PLAYER_LEVELUP, 0.7f, 1.0f);
                })
        ));
    }

    // ---- helpers ----
    private static void reg(String id, String title, String desc, ChoiceCategory cat, FateMode minMode, int minMinutes, List<ChoiceOption> options) {
        ChoiceRegistry.register(new ChoiceEvent(id, title, desc, cat, minMode, minMinutes, options, ChoiceScope.GLOBAL));
    }

    private static void regP(String id, String title, String desc, ChoiceCategory cat, FateMode minMode, int minMinutes, List<ChoiceOption> options) {
        ChoiceRegistry.register(new ChoiceEvent(id, title, desc, cat, minMode, minMinutes, options, ChoiceScope.PERSONAL));
    }

    private static ChoiceOption opt(String id, String title, String desc, ChoiceRarity rarity, ChoiceEffect effect) {
        return new ChoiceOption(id, title, desc, rarity, effect);
    }

    private static void give(ChoiceContext ctx, ServerPlayer p, ItemStack stack) {
        ItemStack copy = stack.copy();
        boolean added = p.getInventory().add(copy);
        if (!added || !copy.isEmpty()) {
            p.drop(copy, false);
        }
    }

    private static void giveAll(ChoiceContext ctx, ItemStack... stacks) {
        for (ServerPlayer p : ctx.players()) {
            for (ItemStack stack : stacks) give(ctx, p, stack);
        }
    }

    private static void broadcast(ChoiceContext ctx, String msg) {
        Component text = Component.literal("§d[Судьба] §f" + msg);
        for (ServerPlayer p : ctx.players()) p.displayClientMessage(text, false);
    }

    private static void title(ChoiceContext ctx, String msg) {
        for (ServerPlayer p : ctx.players()) {
            p.connection.send(new net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket(5, 40, 10));
            p.connection.send(new net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket(Component.literal("§6§l" + msg)));
        }
    }

    private static void sound(ChoiceContext ctx, net.minecraft.sounds.SoundEvent s, float vol, float pitch) {
        for (ServerPlayer p : ctx.players()) p.playNotifySound(s, SoundSource.MASTER, vol, pitch);
    }

    private static void addEffectAll(ChoiceContext ctx, net.minecraft.world.effect.MobEffect effect, int ticks, int amp) {
        for (ServerPlayer p : ctx.players()) p.addEffect(new MobEffectInstance(effect, ticks, amp));
    }

    private static BlockPos around(ServerPlayer p) {
        return p.blockPosition().offset(R.nextInt(7) - 3, 0, R.nextInt(7) - 3);
    }

    private static BlockPos around(ServerPlayer p, int r) {
        return p.blockPosition().offset(R.nextInt(r * 2 + 1) - r, 0, R.nextInt(r * 2 + 1) - r);
    }

    private static void spawnAt(ServerLevel level, EntityType<?> type, BlockPos pos, int count) {
        for (int i = 0; i < count; i++) {
            var e = type.create(level);
            if (e == null) continue;
            BlockPos p = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, pos.offset(R.nextInt(5) - 2, 0, R.nextInt(5) - 2));
            e.moveTo(p.getX() + 0.5, p.getY(), p.getZ() + 0.5, R.nextFloat() * 360f, 0);
            level.addFreshEntity(e);
        }
    }

    private static void drop(ServerLevel level, double x, double y, double z, ItemStack stack) {
        level.addFreshEntity(new net.minecraft.world.entity.item.ItemEntity(level, x, y, z, stack));
    }
}
