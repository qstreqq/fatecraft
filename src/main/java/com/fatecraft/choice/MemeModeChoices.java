package com.fatecraft.choice;

import com.fatecraft.core.FateMode;
import com.fatecraft.choice.ChoiceManager;
import com.fatecraft.state.PlayerStateManager;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.List;

public final class MemeModeChoices {
    private MemeModeChoices() {}

    public static void registerAll() {
        // 3 Богатыря
        reg(ChoiceScope.PERSONAL, new ChoiceEvent(
                "bogatyrs_chase", "Три богатыря", "За тобой выезжают три богатыря. Беги или принимай бой.",
                ChoiceCategory.CHAOS, FateMode.ADVENTURE, 0, List.of(
                        new ChoiceOption("run_bogatyrs", "Пусть едут", "За тобой гонятся 3 богатыря (60 секунд режима охоты).", ChoiceRarity.RARE, ctx -> {
                            for (ServerPlayer p : ctx.players()) {
                                PlayerStateManager.setMode(p.serverLevel(), p, PlayerStateManager.Mode.BOGATYR_HUNT, 60);
                            }
                            ctx.broadcast("§c[WTFate] §fТри богатыря выехали в поле!");
                        }),
                        new ChoiceOption("bless_bogatyrs", "Получить защиту", "Без богатырей, но дадут железо и сопротивление.", ChoiceRarity.UNCOMMON, ctx -> {
                            for (ServerPlayer p : ctx.players()) {
                                p.addItem(new ItemStack(Items.IRON_CHESTPLATE));
                                p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 20 * 120, 0));
                            }
                            ctx.broadcast("§a[WTFate] §fБогатыри передумали. Оставили броню.");
                        })
                ), ChoiceScope.PERSONAL));

        reg(ChoiceScope.GLOBAL, new ChoiceEvent(
                "bogatyrs_random", "Богатыри за случайным", "Судьба отправляет трёх богатырей за случайным игроком.",
                ChoiceCategory.CHAOS, FateMode.CHAOS, 0, List.of(
                        new ChoiceOption("send_bogatyrs", "Отправить", "Случайный игрок получает погоню богатырей.", ChoiceRarity.RARE, ctx -> {
                            ServerPlayer t = ctx.randomPlayer();
                            if (t != null) {
                                PlayerStateManager.setMode(t.serverLevel(), t, PlayerStateManager.Mode.BOGATYR_HUNT, 75);
                                ctx.broadcast("§c[WTFate] §fБогатыри поехали за §e" + t.getGameProfile().getName() + "§f!");
                            }
                        }),
                        new ChoiceOption("cancel_bogatyrs", "Пощадить", "Все получают хлеб и мир.", ChoiceRarity.COMMON, ctx -> {
                            for (ServerPlayer p : ctx.players()) p.addItem(new ItemStack(Items.BREAD, 3));
                            ctx.broadcast("§7[WTFate] §fБогатыри ушли пить чай.");
                        })
                ), ChoiceScope.GLOBAL));

        // СДВГ режим
        reg(ChoiceScope.PERSONAL, new ChoiceEvent(
                "adhd_mode", "СДВГ режим", "Экран заполняется \"очень важным\" контентом: мыло, ковры, Subway Surfers...",
                ChoiceCategory.CHAOS, FateMode.ADVENTURE, 0, List.of(
                        new ChoiceOption("adhd_on", "Включить СДВГ", "На 45 секунд включается СДВГ-оверлей на экране + небольшой бафф скорости.", ChoiceRarity.RARE, ctx -> {
                            for (ServerPlayer p : ctx.players()) {
                                PlayerStateManager.setMode(p.serverLevel(), p, PlayerStateManager.Mode.ADHD, 45);
                            }
                            ctx.broadcast("§d[WTFate] §fСДВГ режим включён. Фокус потерян.");
                        }),
                        new ChoiceOption("adhd_no", "Я и так не фокусируюсь", "Без режима, но даёт кофе (сахар+какао = нет, дадим cookie).", ChoiceRarity.COMMON, ctx -> {
                            for (ServerPlayer p : ctx.players()) p.addItem(new ItemStack(Items.COOKIE, 4));
                            ctx.broadcast("§7[WTFate] §fСДВГ отменён. Печенька выдана.");
                        })
                ), ChoiceScope.PERSONAL));

        reg(ChoiceScope.GLOBAL, new ChoiceEvent(
                "adhd_mass", "Массовый СДВГ", "Всем на экран летит \"полезный\" контент.",
                ChoiceCategory.CHAOS, FateMode.CHAOS, 0, List.of(
                        new ChoiceOption("adhd_all", "Всем включить", "Все игроки получают СДВГ-режим на 30 секунд.", ChoiceRarity.LEGENDARY, ctx -> {
                            for (ServerPlayer p : ctx.players()) {
                                PlayerStateManager.setMode(p.serverLevel(), p, PlayerStateManager.Mode.ADHD, 30);
                            }
                            ctx.broadcast("§d[WTFate] §fМАССОВЫЙ СДВГ. Никто не фокусируется.");
                        }),
                        new ChoiceOption("adhd_one", "Только случайному", "Случайный игрок получает СДВГ-режим.", ChoiceRarity.UNCOMMON, ctx -> {
                            ServerPlayer t = ctx.randomPlayer();
                            if (t != null) {
                                PlayerStateManager.setMode(t.serverLevel(), t, PlayerStateManager.Mode.ADHD, 45);
                                ctx.broadcast("§d[WTFate] §fСДВГ достался §e" + t.getGameProfile().getName());
                            }
                        })
                ), ChoiceScope.GLOBAL));

        // BHOP режим
        reg(ChoiceScope.PERSONAL, new ChoiceEvent(
                "bhop_mode", "BHOP MODE", "Старый CS-вайб: нож, скорость, спидометр. Прыгай как легенда.",
                ChoiceCategory.CHAOS, FateMode.ADVENTURE, 0, List.of(
                        new ChoiceOption("bhop_on", "Врубить BHOP", "Даёт нож, скорость, спидометр и BHOP-режим на 60 секунд.", ChoiceRarity.RARE, ctx -> {
                            for (ServerPlayer p : ctx.players()) {
                                PlayerStateManager.setMode(p.serverLevel(), p, PlayerStateManager.Mode.BHOP, 60);
                            }
                            ctx.broadcast("§b[WTFate] §fBHOP MODE ON! Где моя de_dust2?");
                        }),
                        new ChoiceOption("bhop_no", "Я не умею бхопить", "Без бхопа, просто кроссовки (скорость).", ChoiceRarity.COMMON, ctx -> {
                            for (ServerPlayer p : ctx.players()) p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 20 * 60, 0));
                            ctx.broadcast("§7[WTFate] §fБхоп отменён. Просто побежали.");
                        })
                ), ChoiceScope.PERSONAL));

        reg(ChoiceScope.GLOBAL, new ChoiceEvent(
                "bhop_race", "BHOP-гонка", "Кто станет легендой бхопа? Всем режим на 45 секунд.",
                ChoiceCategory.CHAOS, FateMode.CHAOS, 0, List.of(
                        new ChoiceOption("bhop_all", "Всем BHOP", "Все получают BHOP-режим и нож.", ChoiceRarity.RARE, ctx -> {
                            for (ServerPlayer p : ctx.players()) {
                                PlayerStateManager.setMode(p.serverLevel(), p, PlayerStateManager.Mode.BHOP, 45);
                            }
                            ctx.broadcast("§b[WTFate] §fМАССОВЫЙ BHOP! Прыгайте все!");
                        }),
                        new ChoiceOption("bhop_random", "Один бхопер", "Случайный игрок получает BHOP-режим.", ChoiceRarity.UNCOMMON, ctx -> {
                            ServerPlayer t = ctx.randomPlayer();
                            if (t != null) {
                                PlayerStateManager.setMode(t.serverLevel(), t, PlayerStateManager.Mode.BHOP, 60);
                                ctx.broadcast("§b[WTFate] §fБхопер дня: §e" + t.getGameProfile().getName());
                            }
                        })
                ), ChoiceScope.GLOBAL));

        // Extra silly modes/events
        reg(ChoiceScope.PERSONAL, new ChoiceEvent(
                "floor_is_lava_personal", "Пол — лава (лично)", "Тебе лучше не стоять на месте.",
                ChoiceCategory.CHAOS, FateMode.CHAOS, 0, List.of(
                        new ChoiceOption("hot_feet", "Горячие ноги", "Огнестойкость, но под тобой иногда появляется огонь настроения (эффект).", ChoiceRarity.UNCOMMON, ctx -> {
                            for (ServerPlayer p : ctx.players()) { p.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 20*90, 0)); p.setSecondsOnFire(1); }
                            ctx.broadcast("§c[WTFate] §fПол это лава (почти).");
                        }),
                        new ChoiceOption("ice_feet", "Ледяные ноги", "Медленное падение и скорость.", ChoiceRarity.COMMON, ctx -> {
                            for (ServerPlayer p : ctx.players()) { p.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 20*60, 0)); p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 20*60, 0)); }
                            ctx.broadcast("§b[WTFate] §fПол стал льдом. Почти.");
                        })
                ), ChoiceScope.PERSONAL));

        reg(ChoiceScope.PERSONAL, new ChoiceEvent(
                "brainrot_zoom", "Зумер-режим", "Скорость, прыжок и полная потеря концентрации.",
                ChoiceCategory.FUN, FateMode.CHAOS, 0, List.of(
                        new ChoiceOption("zoom", "Врубай", "СДВГ + скорость на 30 секунд.", ChoiceRarity.RARE, ctx -> {
                            for (ServerPlayer p : ctx.players()) { PlayerStateManager.setMode(p.serverLevel(), p, PlayerStateManager.Mode.ADHD, 30); p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 20*30, 2)); }
                            ctx.broadcast("§d[WTFate] §fЗумер-режим активирован.");
                        }),
                        new ChoiceOption("calm", "Дышать", "Медлительность и регенерация. Спокойствие.", ChoiceRarity.COMMON, ctx -> {
                            for (ServerPlayer p : ctx.players()) { p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 20*20, 0)); p.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 20*10, 1)); }
                            ctx.broadcast("§a[WTFate] §fГлубокий вдох... выдох...");
                        })
                ), ChoiceScope.PERSONAL));

        // ===== Choice storms / rapid-fire =====
        reg(ChoiceScope.GLOBAL, new ChoiceEvent(
                "storm_10_choices", "ШТОРМ СУДЬБЫ: 10 выборов", "Судьба вошла во вкус. 10 выборов подряд. Без передышки.",
                ChoiceCategory.MEGA, FateMode.ADVENTURE, 0, List.of(
                        new ChoiceOption("storm_10", "ПРИНЯТЬ ШТОРМ", "Запускает 10 быстрых выборов подряд.", ChoiceRarity.LEGENDARY, ctx -> {
                            ChoiceManager.startBurst(ctx.level(), 10, 20);
                            ctx.broadcast("§5§l[WTFate] §d10 выборов подряд! Держитесь.");
                        }),
                        new ChoiceOption("storm_5", "Помягче: 5", "Только 5 быстрых выборов.", ChoiceRarity.RARE, ctx -> {
                            ChoiceManager.startBurst(ctx.level(), 5, 25);
                            ctx.broadcast("§d[WTFate] §fЛадно, только 5 выборов подряд.");
                        })
                ), ChoiceScope.GLOBAL));

        reg(ChoiceScope.GLOBAL, new ChoiceEvent(
                "storm_3_choices", "Мини-шторм", "Судьба разогревается: 3 выбора подряд.",
                ChoiceCategory.CHAOS, FateMode.CLASSIC, 0, List.of(
                        new ChoiceOption("storm_3", "Давай 3", "3 быстрых выбора подряд.", ChoiceRarity.UNCOMMON, ctx -> {
                            ChoiceManager.startBurst(ctx.level(), 3, 20);
                            ctx.broadcast("§d[WTFate] §fМини-шторм: 3 выбора подряд!");
                        }),
                        new ChoiceOption("storm_1", "Один и хватит", "Просто дать всем маленький подарок.", ChoiceRarity.COMMON, ctx -> {
                            for (ServerPlayer p : ctx.players()) p.addItem(new ItemStack(Items.COOKIE, 2));
                            ctx.broadcast("§7[WTFate] §fШторм отменён. Печеньки вместо хаоса.");
                        })
                ), ChoiceScope.GLOBAL));

        reg(ChoiceScope.GLOBAL, new ChoiceEvent(
                "storm_7_cursed", "Проклятый марафон", "7 выборов подряд. Это уже личное.",
                ChoiceCategory.MEGA, FateMode.CHAOS, 0, List.of(
                        new ChoiceOption("storm_7", "7 выборов", "Запускает 7 быстрых выборов подряд (каждые ~15 сек).", ChoiceRarity.LEGENDARY, ctx -> {
                            ChoiceManager.startBurst(ctx.level(), 7, 15);
                            ctx.broadcast("§4[WTFate] §cПроклятый марафон: 7 выборов подряд!");
                        }),
                        new ChoiceOption("storm_10_insane", "Сразу 10!", "Ты сам попросил. 10 выборов каждые 15 секунд.", ChoiceRarity.LEGENDARY, ctx -> {
                            ChoiceManager.startBurst(ctx.level(), 10, 15);
                            ctx.broadcast("§4[WTFate] §cБЕЗУМИЕ: 10 выборов каждые 15 секунд!");
                        })
                ), ChoiceScope.GLOBAL));

        reg(ChoiceScope.GLOBAL, new ChoiceEvent(
                "storm_chaos_combo", "Комбо судьбы", "Выборы + режимы + хаос. Всё сразу.",
                ChoiceCategory.MEGA, FateMode.CHAOS, 0, List.of(
                        new ChoiceOption("combo_storm_bogatyrs", "Богатыри + шторм", "5 быстрых выборов и случайному игроку — богатырей.", ChoiceRarity.LEGENDARY, ctx -> {
                            ChoiceManager.startBurst(ctx.level(), 5, 20);
                            ServerPlayer t = ctx.randomPlayer();
                            if (t != null) PlayerStateManager.setMode(t.serverLevel(), t, PlayerStateManager.Mode.BOGATYR_HUNT, 60);
                            ctx.broadcast("§c[WTFate] §fКомбо: шторм выборов + богатыри!");
                        }),
                        new ChoiceOption("combo_storm_bhop", "BHOP + шторм", "5 быстрых выборов и всем BHOP.", ChoiceRarity.LEGENDARY, ctx -> {
                            ChoiceManager.startBurst(ctx.level(), 5, 20);
                            for (ServerPlayer p : ctx.players()) PlayerStateManager.setMode(p.serverLevel(), p, PlayerStateManager.Mode.BHOP, 45);
                            ctx.broadcast("§b[WTFate] §fКомбо: BHOP + шторм выборов!");
                        })
                ), ChoiceScope.GLOBAL));
    }

    private static void reg(ChoiceScope scope, ChoiceEvent event) {
        ChoiceRegistry.register(new ChoiceEvent(
                event.getId(), event.getTitle(), event.getDescription(), event.getCategory(), event.getMinMode(), event.getMinGameMinutes(), event.getOptions(), scope
        ));
    }
}
