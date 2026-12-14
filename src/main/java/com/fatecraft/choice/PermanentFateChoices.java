package com.fatecraft.choice;

import com.fatecraft.body.BodyModifierManager;
import com.fatecraft.compat.ModIntegrations;
import com.fatecraft.core.FateMode;
import com.fatecraft.donkey.DonkeyCurseManager;
import com.fatecraft.state.PermanentEffectManager;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.List;
import java.util.Random;

public final class PermanentFateChoices {
    private static final Random R = new Random();
    private PermanentFateChoices() {}

    public static void registerAll() {
        // Permanent morph choice
        regP("perm_morph", "Постоянная трансформация", "Это уже не на минутку. Судьба закрепляет эффект.", ChoiceCategory.CHAOS, FateMode.ADVENTURE, 0, List.of(
                opt("perm_animal", "Постоянный зверь", "Случайный зверь навсегда (пока не откатишь).", ChoiceRarity.RARE, ctx -> {
                    String[][] mobs = {
                            {"minecraft:pig","СВИНЬЯ"}, {"minecraft:cow","КОРОВА"}, {"minecraft:sheep","ОВЦА"},
                            {"minecraft:chicken","КУРИЦА"}, {"minecraft:goat","КОЗЁЛ"}, {"minecraft:wolf","ВОЛК"},
                            {"minecraft:cat","КОТ"}, {"minecraft:frog","ЛЯГУШКА"}, {"minecraft:bee","ПЧЕЛА"}
                    };
                    for (ServerPlayer p : ctx.players()) {
                        String[] m = mobs[R.nextInt(mobs.length)];
                        PermanentEffectManager.applyPermanentMorph(p.serverLevel(), p, m[0], m[1]);
                    }
                    ctx.broadcast("§d[WTFate] §fСудьба выдала постоянную трансформацию. Привыкай.");
                }),
                opt("perm_donkey", "Постоянный осёл", "Ты осёл. Надолго. Да.", ChoiceRarity.CURSED, ctx -> {
                    for (ServerPlayer p : ctx.players()) {
                        PermanentEffectManager.applyPermanentMorph(p.serverLevel(), p, "minecraft:donkey", "ОСЁЛ");
                    }
                    ctx.broadcast("§e[WTFate] §fКто-то стал ослом на постоянке. Это судьба.");
                }),
                opt("no_perm", "Я пас", "Не сейчас. Дай компенсацию.", ChoiceRarity.COMMON, ctx -> {
                    for (ServerPlayer p : ctx.players()) {
                        p.addItem(new ItemStack(Items.BREAD, 6));
                        p.addEffect(new MobEffectInstance(MobEffects.LUCK, 20*120, 0));
                    }
                    ctx.broadcast("§7[WTFate] §fПостоянка отменена. Выдан хлеб утешения.");
                })
        ));

        // Permanent body
        regP("perm_body", "Постоянное тело", "Тело меняется не на таймер, а на судьбу.", ChoiceCategory.CHAOS, FateMode.ADVENTURE, 0, List.of(
                opt("perm_tiny", "Маленький навсегда", "Постоянно маленький (откат выбором).", ChoiceRarity.UNCOMMON, ctx -> {
                    for (ServerPlayer p : ctx.players()) PermanentEffectManager.applyPermanentBody(p.serverLevel(), p, BodyModifierManager.BodyMod.TINY);
                    ctx.broadcast("§b[WTFate] §fМаленький размер закреплён. Осторожно с курицами.");
                }),
                opt("perm_giant", "Большой навсегда", "Постоянно гигант (откат выбором).", ChoiceRarity.UNCOMMON, ctx -> {
                    for (ServerPlayer p : ctx.players()) PermanentEffectManager.applyPermanentBody(p.serverLevel(), p, BodyModifierManager.BodyMod.GIANT);
                    ctx.broadcast("§c[WTFate] §fГигантский режим закреплён.");
                }),
                opt("perm_fat", "Толстый навсегда", "Постоянно толстый (ломает блоки при прыжке).", ChoiceRarity.RARE, ctx -> {
                    for (ServerPlayer p : ctx.players()) PermanentEffectManager.applyPermanentBody(p.serverLevel(), p, BodyModifierManager.BodyMod.FAT);
                    ctx.broadcast("§6[WTFate] §fТолстый режим закреплён. Полы в опасности.");
                })
        ));

        // Gender meme (explicit, always registered)
        regP("gender_meme", "Смена пола судьбой", "Судьба нажала кнопку.", ChoiceCategory.MEME, FateMode.ADVENTURE, 0, List.of(
                opt("become_girl", "Стать девушкой", "Постоянно (до отката): ты девушка. Мем засчитан.", ChoiceRarity.RARE, ctx -> {
                    for (ServerPlayer p : ctx.players()) {
                        PermanentEffectManager.applyPermanentGender(p.serverLevel(), p, "FEMALE");
                        p.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 20*30, 0));
                        p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 20*60, 0));
                    }
                    ctx.broadcast("§d[WTFate] §fСудьба выбрала: теперь ты §dдевушка§f. (можно откатить)");
                }),
                opt("become_boy", "Стать парнем", "Постоянно (до отката): ты парень. Мем засчитан.", ChoiceRarity.RARE, ctx -> {
                    for (ServerPlayer p : ctx.players()) {
                        PermanentEffectManager.applyPermanentGender(p.serverLevel(), p, "MALE");
                        p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 20*30, 0));
                        p.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 20*60, 0));
                    }
                    ctx.broadcast("§b[WTFate] §fСудьба выбрала: теперь ты §bпарень§f. (можно откатить)");
                }),
                opt("swap_random", "Случайно", "Судьба сама решит.", ChoiceRarity.UNCOMMON, ctx -> {
                    for (ServerPlayer p : ctx.players()) {
                        String g = R.nextBoolean() ? "FEMALE" : "MALE";
                        PermanentEffectManager.applyPermanentGender(p.serverLevel(), p, g);
                    }
                    ctx.broadcast("§5[WTFate] §fСудьба сама выбрала пол. Спорить бесполезно.");
                })
        ));

        // Trap choice: "choose buff but become girl/boy"
        regP("gender_trap", "Подозрительный бафф", "Бесплатного не бывает.", ChoiceCategory.MEME, FateMode.CHAOS, 0, List.of(
                opt("power", "Взять силу", "Сила и скорость... но ты становишься девушкой.", ChoiceRarity.RARE, ctx -> {
                    for (ServerPlayer p : ctx.players()) {
                        p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 20*120, 1));
                        p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 20*120, 0));
                        PermanentEffectManager.applyPermanentGender(p.serverLevel(), p, "FEMALE");
                    }
                    ctx.broadcast("§d[WTFate] §fБафф получен. Заодно ты теперь §dдевушка§f. Что?");
                }),
                opt("defense", "Взять защиту", "Сопротивление и сердца... но ты становишься парнем.", ChoiceRarity.RARE, ctx -> {
                    for (ServerPlayer p : ctx.players()) {
                        p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 20*120, 0));
                        p.addEffect(new MobEffectInstance(MobEffects.HEALTH_BOOST, 20*120, 2));
                        PermanentEffectManager.applyPermanentGender(p.serverLevel(), p, "MALE");
                    }
                    ctx.broadcast("§b[WTFate] §fБафф получен. Заодно ты теперь §bпарень§f. Вот так вот.");
                })
        ));

        // Rollback choices
        regP("perm_undo", "Откат судьбы", "Можно отменить последнее изменение.", ChoiceCategory.EVENT, FateMode.CLASSIC, 0, List.of(
                opt("undo_last", "Откатить последнее", "Снимает последнее постоянное изменение (морф/тело/пол).", ChoiceRarity.UNCOMMON, ctx -> {
                    int ok = 0;
                    for (ServerPlayer p : ctx.players()) {
                        if (PermanentEffectManager.undoLast(p.serverLevel(), p)) ok++;
                    }
                    if (ok > 0) ctx.broadcast("§a[WTFate] §fОткат применён к " + ok + " игрок(ам).");
                    else ctx.broadcast("§7[WTFate] §fОткатывать нечего. Ты и так чист.");
                }),
                opt("keep", "Оставить как есть", "Ничего не откатываем. Прими себя.", ChoiceRarity.COMMON, ctx -> {
                    for (ServerPlayer p : ctx.players()) p.addEffect(new MobEffectInstance(MobEffects.LUCK, 20*60, 0));
                    ctx.broadcast("§7[WTFate] §fСудьба оставила всё как есть.");
                })
        ));

        regP("perm_full_cleanse", "Полный сброс", "Снять вообще всё, что на тебе висит.", ChoiceCategory.EVENT, FateMode.CLASSIC, 0, List.of(
                opt("cleanse", "Полный сброс", "Снимает постоянные морфы/тело/пол и режимы.", ChoiceRarity.RARE, ctx -> {
                    for (ServerPlayer p : ctx.players()) {
                        PermanentEffectManager.clearAll(p.serverLevel(), p);
                    }
                    ctx.broadcast("§a[WTFate] §fПолный сброс! Все снова относительно нормальные.");
                }),
                opt("not_now", "Не сейчас", "Оставить всё как есть и получить компенсацию.", ChoiceRarity.COMMON, ctx -> {
                    for (ServerPlayer p : ctx.players()) p.addItem(new ItemStack(Items.COOKIE, 8));
                    ctx.broadcast("§7[WTFate] §fСброс отменён. Печеньки вместо чистилища.");
                })
        ));

        // Permanent meme combo
        regP("perm_chaos_combo", "Постоянный хаос-микс", "Судьба закрепляет сразу штуку.", ChoiceCategory.MEGA, FateMode.CHAOS, 5, List.of(
                opt("perm_chaos", "Навсегда и страшно", "Постоянный случайный морф + случайный эффект тела (потом откатишь... может быть).", ChoiceRarity.LEGENDARY, ctx -> {
                    String[][] mobs = {
                            {"minecraft:frog","ЛЯГУШКА"}, {"minecraft:bee","ПЧЕЛА"}, {"minecraft:donkey","ОСЁЛ"},
                            {"minecraft:pig","СВИНЬЯ"}, {"minecraft:allay","ЭЛЛЕЙ"}, {"minecraft:axolotl","АКСОЛОТЛЬ"}
                    };
                    BodyModifierManager.BodyMod[] mods = BodyModifierManager.BodyMod.values();
                    for (ServerPlayer p : ctx.players()) {
                        String[] m = mobs[R.nextInt(mobs.length)];
                        PermanentEffectManager.applyPermanentMorph(p.serverLevel(), p, m[0], m[1]);
                        PermanentEffectManager.applyPermanentBody(p.serverLevel(), p, mods[R.nextInt(mods.length)]);
                    }
                    ctx.broadcast("§5§l[WTFate] §dПостоянный хаос закреплён! Откат ищи в судьбе...");
                }),
                opt("perm_light", "Только одно", "Закрепляет только постоянный морф (без тела).", ChoiceRarity.RARE, ctx -> {
                    String[][] mobs = {{"minecraft:cat","КОТ"}, {"minecraft:fox","ЛИСА"}, {"minecraft:rabbit","КРОЛИК"}, {"minecraft:parrot","ПОПУГАЙ"}};
                    for (ServerPlayer p : ctx.players()) {
                        String[] m = mobs[R.nextInt(mobs.length)];
                        PermanentEffectManager.applyPermanentMorph(p.serverLevel(), p, m[0], m[1]);
                    }
                    ctx.broadcast("§d[WTFate] §fПостоянный морф выдан. Миленько? Миленько.");
                })
        ));

        // Permanent potion-ish effect
        regP("perm_effect", "Постоянный эффект", "Не морф и не тело. Просто вечный бафф/дебафф.", ChoiceCategory.BUFF_DEBUFF, FateMode.ADVENTURE, 0, List.of(
                opt("perm_luck", "Постоянная удача", "Удача на очень долго (почти навсегда).", ChoiceRarity.UNCOMMON, ctx -> {
                    for (ServerPlayer p : ctx.players()) p.addEffect(new MobEffectInstance(MobEffects.LUCK, 20*60*60*6, 0, false, false, true));
                    ctx.broadcast("§a[WTFate] §fВам выдали постоянную удачу. Не потрать сразу.");
                }),
                opt("perm_badluck", "Постоянная неудача", "Неудача на очень долго. Смешно (не тебе).", ChoiceRarity.CURSED, ctx -> {
                    for (ServerPlayer p : ctx.players()) p.addEffect(new MobEffectInstance(MobEffects.UNLUCK, 20*60*60*6, 0, false, false, true));
                    ctx.broadcast("§c[WTFate] §fКому-то досталась постоянная неудача. Ха.");
                }),
                opt("perm_hero", "Постоянный герой", "Сопротивление и сила (долго).", ChoiceRarity.RARE, ctx -> {
                    for (ServerPlayer p : ctx.players()) {
                        p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 20*60*60*2, 0, false, false, true));
                        p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 20*60*60*2, 0, false, false, true));
                    }
                    ctx.broadcast("§6[WTFate] §fПостоянный режим героя включён.");
                })
        ));
    }

    private static void regP(String id, String title, String desc, ChoiceCategory cat, FateMode minMode, int minMinutes, List<ChoiceOption> options) {
        ChoiceRegistry.register(new ChoiceEvent(id, title, desc, cat, minMode, minMinutes, options, ChoiceScope.PERSONAL));
    }

    private static ChoiceOption opt(String id, String title, String desc, ChoiceRarity rarity, ChoiceEffect effect) {
        return new ChoiceOption(id, title, desc, rarity, effect);
    }
}
