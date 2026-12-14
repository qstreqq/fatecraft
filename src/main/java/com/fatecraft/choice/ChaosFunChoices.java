package com.fatecraft.choice;

import com.fatecraft.body.BodyModifierManager;
import com.fatecraft.core.FateMode;
import com.fatecraft.donkey.DonkeyCurseManager;
import com.fatecraft.state.PlayerStateManager;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.List;
import java.util.Random;

public final class ChaosFunChoices {
    private static final Random R = new Random();
    private ChaosFunChoices() {}

    public static void registerAll() {
        reg(ChoiceScope.PERSONAL, new ChoiceEvent(
                "fun_hot_potato", "Горячая картошка", "Ты буквально горячая картошка.",
                ChoiceCategory.CHAOS, FateMode.CLASSIC, 0, List.of(
                        new ChoiceOption("hot", "Принять жар", "Огнестойкость + скорость, но ты горишь 3 секунды.", ChoiceRarity.UNCOMMON, ctx -> {
                            for (ServerPlayer p : ctx.players()) { p.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 20*90, 0)); p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 20*90, 1)); p.setSecondsOnFire(3); p.addItem(new ItemStack(Items.BAKED_POTATO, 3)); }
                            ctx.broadcast("§c[WTFate] §fГорячая картошка в игре!");
                        }),
                        new ChoiceOption("cold", "Охладиться", "Медлительность, но реген и еда.", ChoiceRarity.COMMON, ctx -> {
                            for (ServerPlayer p : ctx.players()) { p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 20*20, 0)); p.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 20*10, 1)); p.addItem(new ItemStack(Items.COOKED_BEEF, 4)); }
                            ctx.broadcast("§b[WTFate] §fОхлаждение принято.");
                        })
                ), ChoiceScope.PERSONAL));

        reg(ChoiceScope.GLOBAL, new ChoiceEvent(
                "chaos_meteor_shower", "Метеоритный дождь (безопасный?)", "Небо кидает подарки. Ну... почти подарки.",
                ChoiceCategory.CHAOS, FateMode.ADVENTURE, 0, List.of(
                        new ChoiceOption("meteors", "Лови!", "Всем огнестойкость и сверху падают файерворки/эффекты, плюс лут.", ChoiceRarity.RARE, ctx -> {
                            for (ServerPlayer p : ctx.players()) {
                                p.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 20*60, 0));
                                p.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 20*10, 0));
                                p.addItem(new ItemStack(Items.FIREWORK_ROCKET, 8));
                            }
                            ctx.broadcast("§6[WTFate] §fМЕТЕОРИТНЫЙ ДОЖДЬ! Это просто фейерверки... наверное.");
                        }),
                        new ChoiceOption("umbrella", "Зонтик", "Всем щиты, но ты медленный на 45 сек (зонтик тяжёлый).", ChoiceRarity.COMMON, ctx -> {
                            for (ServerPlayer p : ctx.players()) { p.addItem(new ItemStack(Items.SHIELD)); p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 20*45, 0)); }
                            ctx.broadcast("§7[WTFate] §fЗонтики выданы. Стильно, но неудобно.");
                        })
                ), ChoiceScope.GLOBAL));

        reg(ChoiceScope.PERSONAL, new ChoiceEvent(
                "chaos_rocket_feet", "Ракетные ноги", "Вверх — быстро. Вниз — весело.",
                ChoiceCategory.CHAOS, FateMode.CHAOS, 0, List.of(
                        new ChoiceOption("launch", "Пуск", "Левитация + медленное падение + огнестойкость.", ChoiceRarity.RARE, ctx -> {
                            for (ServerPlayer p : ctx.players()) { p.addEffect(new MobEffectInstance(MobEffects.LEVITATION, 20*4, 8)); p.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 20*20, 0)); p.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 20*30, 0)); }
                            ctx.broadcast("§b[WTFate] §fПУСК!");
                        }),
                        new ChoiceOption("safe", "Я боюсь высоты", "Скорость по земле вместо полёта.", ChoiceRarity.COMMON, ctx -> {
                            for (ServerPlayer p : ctx.players()) p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 20*90, 2));
                            ctx.broadcast("§a[WTFate] §fНаземная ракета.");
                        })
                ), ChoiceScope.PERSONAL));

        reg(ChoiceScope.GLOBAL, new ChoiceEvent(
                "chaos_mob_party", "Моб-пати", "Судьба вызывает гостей.",
                ChoiceCategory.EVENT, FateMode.ADVENTURE, 0, List.of(
                        new ChoiceOption("zoo_party", "Зоопарк", "Спавнит случайных мирных мобов вокруг игроков.", ChoiceRarity.COMMON, ctx -> {
                            EntityType<?>[] mobs = {EntityType.PIG, EntityType.COW, EntityType.SHEEP, EntityType.CHICKEN, EntityType.FROG, EntityType.GOAT};
                            for (ServerPlayer p : ctx.players()) {
                                for (int i=0;i<4;i++) {
                                    EntityType<?> t = mobs[R.nextInt(mobs.length)];
                                    var e = t.create(p.serverLevel());
                                    if (e!=null){ e.moveTo(p.getX()+R.nextInt(6)-3, p.getY(), p.getZ()+R.nextInt(6)-3, p.getYRot(), 0); p.serverLevel().addFreshEntity(e); }
                                }
                            }
                            ctx.broadcast("§a[WTFate] §fМоб-пати началась!");
                        }),
                        new ChoiceOption("danger_party", "Опасная вечеринка", "Спавнит зомби/скелетов, но даёт награду.", ChoiceRarity.RARE, ctx -> {
                            for (ServerPlayer p : ctx.players()) {
                                for (int i=0;i<2;i++) { var z = EntityType.ZOMBIE.create(p.serverLevel()); if (z!=null){ z.moveTo(p.getX()+R.nextInt(5)-2,p.getY(),p.getZ()+R.nextInt(5)-2,0,0); p.serverLevel().addFreshEntity(z);} }
                                for (int i=0;i<1;i++) { var s = EntityType.SKELETON.create(p.serverLevel()); if (s!=null){ s.moveTo(p.getX()+R.nextInt(5)-2,p.getY(),p.getZ()+R.nextInt(5)-2,0,0); p.serverLevel().addFreshEntity(s);} }
                                p.addItem(new ItemStack(Items.IRON_INGOT, 6));
                            }
                            ctx.broadcast("§c[WTFate] §fОпасная вечеринка! Но зато железо.");
                        })
                ), ChoiceScope.GLOBAL));

        reg(ChoiceScope.PERSONAL, new ChoiceEvent(
                "chaos_clown_inventory", "Клоунский инвентарь", "Судьба выдаёт набор циркача.",
                ChoiceCategory.FUN, FateMode.CLASSIC, 0, List.of(
                        new ChoiceOption("clown", "Я клоун", "Получаешь странный набор и скорость, но светишься (позорище видно издалека).", ChoiceRarity.COMMON, ctx -> {
                            for (ServerPlayer p : ctx.players()) { p.addItem(new ItemStack(Items.SLIME_BALL, 8)); p.addItem(new ItemStack(Items.NOTE_BLOCK, 1)); p.addItem(new ItemStack(Items.LEATHER_BOOTS)); p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 20*90, 1)); p.addEffect(new MobEffectInstance(MobEffects.GLOWING, 20*90, 0)); }
                            ctx.broadcast("§e[WTFate] §fКлоунский набор выдан. Все тебя видят.");
                        }),
                        new ChoiceOption("mime", "Я мим", "Невидимость на 20 секунд и тишина (ну почти).", ChoiceRarity.UNCOMMON, ctx -> {
                            for (ServerPlayer p : ctx.players()) { p.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 20*20, 0)); p.addItem(new ItemStack(Items.PAPER, 1)); }
                            ctx.broadcast("§7[WTFate] §fМим вышел на сцену. Его никто не видит.");
                        })
                ), ChoiceScope.PERSONAL));

        reg(ChoiceScope.GLOBAL, new ChoiceEvent(
                "chaos_big_consequence", "Большая ставка", "Выбор с реальными последствиями. Наконец-то.",
                ChoiceCategory.CHAOS, FateMode.ADVENTURE, 0, List.of(
                        new ChoiceOption("big_loot_big_risk", "Большой лут, большой риск", "Всем алмазы, но и слепота + слабость на 30 секунд.", ChoiceRarity.RARE, ctx -> {
                            for (ServerPlayer p : ctx.players()) { p.addItem(new ItemStack(Items.DIAMOND, 2)); p.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 20*30, 0)); p.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 20*30, 0)); }
                            ctx.broadcast("§b[WTFate] §fБольшая ставка сыграла. Алмазы есть, жить тяжело.");
                        }),
                        new ChoiceOption("safe_mid", "Средне, но с налогом", "Всем железо и еда, но ты становишься тяжёлым на минуту.", ChoiceRarity.COMMON, ctx -> {
                            for (ServerPlayer p : ctx.players()) { p.addItem(new ItemStack(Items.IRON_INGOT, 8)); p.addItem(new ItemStack(Items.COOKED_BEEF, 8)); p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 20*60, 0)); }
                            ctx.broadcast("§7[WTFate] §fБезопасно, но налог судьбы никто не отменял.");
                        }),
                        new ChoiceOption("chaos", "ПОЛНЫЙ ХАОС", "Случайный режим каждому: превращение ИЛИ бафф ИЛИ дебафф.", ChoiceRarity.LEGENDARY, ctx -> {
                            for (ServerPlayer p : ctx.players()) {
                                int roll = R.nextInt(3);
                                if (roll == 0) { String[] t = randomMob(); DonkeyCurseManager.cursePlayerAs(p.serverLevel(), p, 60, t[0], t[1]); }
                                else if (roll == 1) { p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 20*120, 1)); p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 20*120, 1)); p.addItem(new ItemStack(Items.GOLDEN_APPLE, 2)); }
                                else { p.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 20*60, 0)); p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 20*60, 1)); p.addItem(new ItemStack(Items.COOKIE, 8)); }
                            }
                            ctx.broadcast("§5[WTFate] §fПОЛНЫЙ ХАОС! У каждого свой исход.");
                        })
                ), ChoiceScope.GLOBAL));

        reg(ChoiceScope.PERSONAL, new ChoiceEvent(
                "chaos_tiny_trouble", "Крошечная проблема", "Ты маленький. Проблемы большие.",
                ChoiceCategory.CHAOS, FateMode.ADVENTURE, 0, List.of(
                        new ChoiceOption("tiny_mode", "Стать крошечным", "Маленький размер/режим на 2 минуты + скорость.", ChoiceRarity.UNCOMMON, ctx -> {
                            for (ServerPlayer p : ctx.players()) BodyModifierManager.apply(p.serverLevel(), p, BodyModifierManager.BodyMod.TINY, 120);
                            ctx.broadcast("§b[WTFate] §fКто-то стал слишком маленьким.");
                        }),
                        new ChoiceOption("big_mode", "Наоборот, огромным", "Гигант на 2 минуты.", ChoiceRarity.UNCOMMON, ctx -> {
                            for (ServerPlayer p : ctx.players()) BodyModifierManager.apply(p.serverLevel(), p, BodyModifierManager.BodyMod.GIANT, 120);
                            ctx.broadcast("§c[WTFate] §fКто-то стал слишком большим.");
                        })
                ), ChoiceScope.PERSONAL));

        reg(ChoiceScope.PERSONAL, new ChoiceEvent(
                "chaos_bhop_or_adhd", "Мозг или ноги", "Что сломается первым: фокус или ноги?",
                ChoiceCategory.CHAOS, FateMode.ADVENTURE, 0, List.of(
                        new ChoiceOption("adhd", "Ломаем фокус", "СДВГ режим на 40 сек.", ChoiceRarity.UNCOMMON, ctx -> {
                            for (ServerPlayer p : ctx.players()) PlayerStateManager.setMode(p.serverLevel(), p, PlayerStateManager.Mode.ADHD, 40);
                        }),
                        new ChoiceOption("bhop", "Ломаем ноги", "BHOP режим на 45 сек.", ChoiceRarity.UNCOMMON, ctx -> {
                            for (ServerPlayer p : ctx.players()) PlayerStateManager.setMode(p.serverLevel(), p, PlayerStateManager.Mode.BHOP, 45);
                        })
                ), ChoiceScope.PERSONAL));

        reg(ChoiceScope.GLOBAL, new ChoiceEvent(
                "tradeoff_fish", "Рыбный контракт", "Хочешь рыбу? Будь готов к последствиям.",
                ChoiceCategory.FUN, FateMode.CLASSIC, 0, List.of(
                        new ChoiceOption("fish", "Взять рыбу", "Получаешь кучу рыбы, но сам становишься рыбой (рыбка на 60 сек).", ChoiceRarity.UNCOMMON, ctx -> {
                            for (ServerPlayer p : ctx.players()) {
                                p.addItem(new ItemStack(Items.COOKED_COD, 12));
                                p.addItem(new ItemStack(Items.TROPICAL_FISH, 2));
                                DonkeyCurseManager.cursePlayerAs(p.serverLevel(), p, 60, "minecraft:cod", "РЫБА");
                            }
                            ctx.broadcast("§b[WTFate] §fРыбный контракт принят. Теперь ты тоже рыба.");
                        }),
                        new ChoiceOption("fisher", "Стать рыбаком", "Без превращения, но только удочка и сырой улов.", ChoiceRarity.COMMON, ctx -> {
                            for (ServerPlayer p : ctx.players()) {
                                p.addItem(new ItemStack(Items.FISHING_ROD, 1));
                                p.addItem(new ItemStack(Items.COD, 6));
                            }
                            ctx.broadcast("§3[WTFate] §fСкучный выбор, но честный.");
                        })
                ), ChoiceScope.GLOBAL));

        reg(ChoiceScope.GLOBAL, new ChoiceEvent(
                "tradeoff_diamonds", "Алмазный проклятый выбор", "Богатство любит жертвы.",
                ChoiceCategory.CHAOS, FateMode.ADVENTURE, 0, List.of(
                        new ChoiceOption("diamonds_curse", "Алмазы + проклятие", "2 алмаза каждому, но на 45 сек слабость и голод.", ChoiceRarity.RARE, ctx -> {
                            for (ServerPlayer p : ctx.players()) {
                                p.addItem(new ItemStack(Items.DIAMOND, 2));
                                p.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 20*45, 0));
                                p.addEffect(new MobEffectInstance(MobEffects.HUNGER, 20*45, 0));
                            }
                            ctx.broadcast("§b[WTFate] §fАлмазы есть. Силы нет. Жизнь справедлива.");
                        }),
                        new ChoiceOption("potato_deal", "Картофельная стабильность", "Куча еды и реген, но никакой роскоши.", ChoiceRarity.COMMON, ctx -> {
                            for (ServerPlayer p : ctx.players()) {
                                p.addItem(new ItemStack(Items.BAKED_POTATO, 16));
                                p.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 20*8, 0));
                            }
                            ctx.broadcast("§e[WTFate] §fКартошка победила капитализм.");
                        })
                ), ChoiceScope.GLOBAL));

        reg(ChoiceScope.PERSONAL, new ChoiceEvent(
                "tradeoff_speed", "Скорость ценой мозгов", "Быстро, но тупо. Или наоборот.",
                ChoiceCategory.CHAOS, FateMode.ADVENTURE, 0, List.of(
                        new ChoiceOption("fast_dumb", "Скорость", "Скорость III на 60 сек, но тошнота.", ChoiceRarity.UNCOMMON, ctx -> {
                            for (ServerPlayer p : ctx.players()) {
                                p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 20*60, 2));
                                p.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 20*10, 0));
                            }
                            ctx.broadcast("§a[WTFate] §fБыстро! ...что происходит?");
                        }),
                        new ChoiceOption("slow_strong", "Сила", "Сила II на 60 сек, но медлительность.", ChoiceRarity.UNCOMMON, ctx -> {
                            for (ServerPlayer p : ctx.players()) {
                                p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 20*60, 1));
                                p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 20*60, 0));
                            }
                            ctx.broadcast("§c[WTFate] §fМедленно, но больно (для других).");
                        })
                ), ChoiceScope.PERSONAL));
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

    private static void reg(ChoiceScope scope, ChoiceEvent event) {
        ChoiceRegistry.register(new ChoiceEvent(
                event.getId(), event.getTitle(), event.getDescription(), event.getCategory(), event.getMinMode(), event.getMinGameMinutes(), event.getOptions(), scope
        ));
    }
}
