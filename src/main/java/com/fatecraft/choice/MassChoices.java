package com.fatecraft.choice;

import com.fatecraft.compat.ModIntegrations;
import com.fatecraft.core.FateMode;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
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
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.levelgen.Heightmap;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.UUID;

public final class MassChoices {
    private static final Random R = new Random();

    private MassChoices() {}

    public static void registerAll() {
        // Avoid double registration if called twice
        // ChoiceRegistry.bootstrap() already guards, but be safe.
        registerTimeChoices();
        registerWeatherChoices();
        registerTeleportChoices();
        registerInventoryChaos();
        registerMobChaos();
        registerPotionChaos();
        registerWorldRuleChaos();
        registerPlayerChaos();
        registerGenderChaos();
        registerTaczChaos();
        registerLrTacticalChaos();
        registerUpgraderChaos();
        registerPlasmoChaos();
        registerFunnyChaos();
        registerUltimateChaos();
        registerProceduralChaos();
    }

    // ---------------- helpers ----------------

    private static void giveAll(ChoiceContext ctx, ItemStack... stacks) {
        for (ServerPlayer p : ctx.players()) {
            for (ItemStack stack : stacks) {
                ItemStack copy = stack.copy();
                boolean added = p.getInventory().add(copy);
                if (!added || !copy.isEmpty()) {
                    ctx.level().addFreshEntity(new ItemEntity(p.level(), p.getX(), p.getY() + 0.5, p.getZ(), copy));
                }
            }
        }
    }

    private static void broadcast(ChoiceContext ctx, String msg) {
        Component text = Component.literal("§d[Судьба] §f" + msg);
        for (ServerPlayer p : ctx.players()) {
            p.displayClientMessage(text, false);
        }
    }

    private static void title(ChoiceContext ctx, String msg) {
        for (ServerPlayer p : ctx.players()) {
            p.displayClientMessage(Component.literal("§6§l" + msg), true);
        }
    }

    private static void sound(ChoiceContext ctx, net.minecraft.sounds.SoundEvent s, float vol, float pitch) {
        for (ServerPlayer p : ctx.players()) {
            p.playNotifySound(s, SoundSource.MASTER, vol, pitch);
        }
    }

    private static void spawn(ChoiceContext ctx, EntityType<? extends Mob> type, int perPlayer) {
        for (ServerPlayer p : ctx.players()) {
            for (int i = 0; i < perPlayer; i++) {
                Mob mob = type.create(ctx.level());
                if (mob == null) continue;
                BlockPos pos = findSpawnPos(ctx.level(), p.blockPosition(), 4 + ctx.random().nextInt(5));
                mob.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, ctx.random().nextFloat() * 360f, 0);
                ctx.level().addFreshEntity(mob);
            }
        }
    }

    private static void spawnAny(ChoiceContext ctx, EntityType<?> type, int perPlayer) {
        for (ServerPlayer p : ctx.players()) {
            for (int i = 0; i < perPlayer; i++) {
                var e = type.create(ctx.level());
                if (e == null) continue;
                BlockPos pos = findSpawnPos(ctx.level(), p.blockPosition(), 4 + ctx.random().nextInt(5));
                e.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, ctx.random().nextFloat() * 360f, 0);
                ctx.level().addFreshEntity(e);
            }
        }
    }

    private static BlockPos findSpawnPos(ServerLevel level, BlockPos origin, int radius) {
        for (int i = 0; i < 10; i++) {
            int dx = Mth.nextInt(level.random, -radius, radius);
            int dz = Mth.nextInt(level.random, -radius, radius);
            BlockPos top = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, origin.offset(dx, 0, dz));
            if (top.distSqr(origin) >= 4.0) return top;
        }
        return level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, origin.offset(radius, 0, 0));
    }

    private static void addEffectAll(ChoiceContext ctx, net.minecraft.world.effect.MobEffect effect, int ticks, int amplifier) {
        for (ServerPlayer p : ctx.players()) {
            p.addEffect(new MobEffectInstance(effect, ticks, amplifier));
        }
    }

    private static void slownessAll(ChoiceContext ctx, int ticks, int amp) { addEffectAll(ctx, MobEffects.MOVEMENT_SLOWDOWN, ticks, amp); }
    private static void speedAll(ChoiceContext ctx, int ticks, int amp) { addEffectAll(ctx, MobEffects.MOVEMENT_SPEED, ticks, amp); }

    private static ChoiceOption opt(String id, String title, String desc, ChoiceRarity rarity, ChoiceEffect effect) {
        return new ChoiceOption(id, title, desc, rarity, effect);
    }

    private static void reg(String id, String title, String desc, ChoiceCategory cat, FateMode minMode, int minMinutes, List<ChoiceOption> options) {
        ChoiceRegistry.register(new ChoiceEvent(id, title, desc, cat, minMode, minMinutes, options, ChoiceScope.GLOBAL));
    }

    private static void regP(String id, String title, String desc, ChoiceCategory cat, FateMode minMode, int minMinutes, List<ChoiceOption> options) {
        ChoiceRegistry.register(new ChoiceEvent(id, title, desc, cat, minMode, minMinutes, options, ChoiceScope.PERSONAL));
    }

    // ---------------- TIME ----------------
    private static void registerTimeChoices() {
        reg("time_dawn", "Перемотка: рассвет", "Судьба крутит стрелки времени.", ChoiceCategory.WORLD_RULE, FateMode.CLASSIC, 0, List.of(
                opt("dawn", "Рассвет", "Установить утро (1000).", ChoiceRarity.COMMON, ctx -> { ctx.level().setDayTime(1000); broadcast(ctx, "Время перемотано на рассвет."); }),
                opt("noon", "Полдень", "Установить полдень (6000).", ChoiceRarity.COMMON, ctx -> { ctx.level().setDayTime(6000); broadcast(ctx, "Солнце в зените. Полдень!"); })
        ));
        reg("time_night", "Перемотка: ночь", "Ночь или закат? Выбирай настроение.", ChoiceCategory.WORLD_RULE, FateMode.CLASSIC, 0, List.of(
                opt("sunset", "Закат", "Установить вечер (12000).", ChoiceRarity.COMMON, ctx -> { ctx.level().setDayTime(12000); broadcast(ctx, "Закат. Красиво, но тревожно."); }),
                opt("midnight", "Полночь", "Установить полночь (18000).", ChoiceRarity.UNCOMMON, ctx -> { ctx.level().setDayTime(18000); broadcast(ctx, "Полночь. Кто-то это специально выбрал?"); })
        ));
        reg("time_chaos", "Сломанные часы", "Время сходит с ума.", ChoiceCategory.WORLD_RULE, FateMode.ADVENTURE, 0, List.of(
                opt("fast_forward", "Перемотать вперёд", "Прыгнуть вперёд на 2 дня.", ChoiceRarity.RARE, ctx -> { ctx.level().setDayTime(ctx.level().getDayTime() + 48000); broadcast(ctx, "Время прыгнуло вперёд на 2 дня."); }),
                opt("rewind", "Откатить назад", "Откатить время на 1 день (по фазе).", ChoiceRarity.RARE, ctx -> { ctx.level().setDayTime(Math.max(0, ctx.level().getDayTime() - 24000)); broadcast(ctx, "Время откатилось назад."); })
        ));
        reg("time_freeze_vibe", "Вечная ночь или вечный день?", "Судьба предлагает настроение мира.", ChoiceCategory.WORLD_RULE, FateMode.ADVENTURE, 0, List.of(
                opt("eternal_day", "Вечный день (на время)", "День + скорость и спешка на 3 минуты.", ChoiceRarity.UNCOMMON, ctx -> { ctx.level().setDayTime(6000); addEffectAll(ctx, MobEffects.DIG_SPEED, 20*60*3, 0); addEffectAll(ctx, MobEffects.MOVEMENT_SPEED, 20*60*3, 0); broadcast(ctx, "Солнце замерло. Рабочее настроение."); }),
                opt("eternal_night", "Вечная ночь (на время)", "Ночь + сила и ночное зрение на 3 минуты.", ChoiceRarity.UNCOMMON, ctx -> { ctx.level().setDayTime(18000); addEffectAll(ctx, MobEffects.DAMAGE_BOOST, 20*60*3, 0); addEffectAll(ctx, MobEffects.NIGHT_VISION, 20*60*3, 0); broadcast(ctx, "Ночь затянулась. Монстры радуются, вы — тоже?"); })
        ));
    }

    // ---------------- WEATHER ----------------
    private static void registerWeatherChoices() {
        reg("weather_sun", "Погода: ясность", "Небо ждёт решения.", ChoiceCategory.WORLD_RULE, FateMode.CLASSIC, 0, List.of(
                opt("clear", "Ясно", "Очищает погоду на 10 минут.", ChoiceRarity.COMMON, ctx -> { ctx.level().setWeatherParameters(20*60*10, 0, false, false); broadcast(ctx, "Небо чистое."); }),
                opt("rain", "Дождь", "Включает дождь на 5 минут.", ChoiceRarity.COMMON, ctx -> { ctx.level().setWeatherParameters(0, 20*60*5, true, false); broadcast(ctx, "Пошёл дождь."); })
        ));
        reg("weather_storm", "Погода: шторм", "Немного драматизма?", ChoiceCategory.WORLD_RULE, FateMode.ADVENTURE, 0, List.of(
                opt("thunder", "Гроза", "Гроза на 5 минут + громоотвод.", ChoiceRarity.UNCOMMON, ctx -> { ctx.level().setWeatherParameters(0, 20*60*5, true, true); giveAll(ctx, new ItemStack(Items.LIGHTNING_ROD, 1)); broadcast(ctx, "Гроза! Прячьтесь или ставьте громоотвод."); }),
                opt("calm_before", "Затишье", "Ясно на 15 минут и рыба в подарок.", ChoiceRarity.COMMON, ctx -> { ctx.level().setWeatherParameters(20*60*15, 0, false, false); giveAll(ctx, new ItemStack(Items.COOKED_COD, 4)); broadcast(ctx, "Затишье перед бурей... или просто затишье."); })
        ));
        reg("weather_chaos", "Климатический хаос", "Погода больше не подчиняется законам.", ChoiceCategory.WORLD_RULE, FateMode.CHAOS, 0, List.of(
                opt("storm_blessing", "Шторм-благословение", "Гроза + сила + скорость (3 мин).", ChoiceRarity.RARE, ctx -> { ctx.level().setWeatherParameters(0, 20*60*5, true, true); addEffectAll(ctx, MobEffects.DAMAGE_BOOST, 20*60*3, 0); addEffectAll(ctx, MobEffects.MOVEMENT_SPEED, 20*60*3, 0); broadcast(ctx, "Шторм заряжает вас энергией!"); }),
                opt("foggy_mood", "Туманное настроение", "Дождь + слепота 10 сек + ночное зрение 5 мин.", ChoiceRarity.UNCOMMON, ctx -> { ctx.level().setWeatherParameters(0, 20*60*6, true, false); addEffectAll(ctx, MobEffects.BLINDNESS, 20*10, 0); addEffectAll(ctx, MobEffects.NIGHT_VISION, 20*60*5, 0); broadcast(ctx, "Туман окутал мир..."); })
        ));
    }

    // ---------------- TELEPORT / MOVEMENT ----------------
    private static void registerTeleportChoices() {
        regP("tp_sky", "В небо!", "Судьба любит вертикаль.", ChoiceCategory.EVENT, FateMode.ADVENTURE, 0, List.of(
                opt("launch", "Подбросить всех", "Запускает игроков вверх (медленное падение 20 сек).", ChoiceRarity.RARE, ctx -> {
                    for (ServerPlayer p : ctx.players()) { p.push(0, 1.8, 0); p.hurtMarked = true; p.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 20*20, 0)); }
                    broadcast(ctx, "Полетели!"); sound(ctx, SoundEvents.FIREWORK_ROCKET_LAUNCH, 1f, 1f);
                }),
                opt("super_jump", "Супер-прыжок", "Прыгучесть VI на 2 минуты.", ChoiceRarity.UNCOMMON, ctx -> { addEffectAll(ctx, MobEffects.JUMP, 20*60*2, 5); broadcast(ctx, "Ноги пружинят!"); })
        ));
        regP("tp_scatter", "Разброс", "Немного хаоса в позиционировании.", ChoiceCategory.EVENT, FateMode.ADVENTURE, 0, List.of(
                opt("scatter_near", "Малый разброс", "Телепортирует каждого в случайную точку рядом (30 блоков).", ChoiceRarity.UNCOMMON, ctx -> {
                    for (ServerPlayer p : ctx.players()) { BlockPos pos = randomNearby(ctx.level(), p.blockPosition(), 30); p.teleportTo(ctx.level(), pos.getX()+0.5, pos.getY(), pos.getZ()+0.5, p.getYRot(), p.getXRot()); }
                    broadcast(ctx, "Все немного перемешались.");
                }),
                opt("scatter_far", "Большой разброс", "Телепортирует каждого в случайную точку далеко (120 блоков).", ChoiceRarity.RARE, ctx -> {
                    for (ServerPlayer p : ctx.players()) { BlockPos pos = randomNearby(ctx.level(), p.blockPosition(), 120); p.teleportTo(ctx.level(), pos.getX()+0.5, pos.getY(), pos.getZ()+0.5, p.getYRot(), p.getXRot()); }
                    broadcast(ctx, "Где вы? Почему все далеко?!");
                })
        ));
        regP("tp_homeish", "К центру", "Судьба любит возвращения. И панику.", ChoiceCategory.EVENT, FateMode.CLASSIC, 0, List.of(
                opt("to_spawn", "К спавну", "Телепортирует всех к точке спавна мира. Собрание у костра.", ChoiceRarity.UNCOMMON, ctx -> {
                    BlockPos sp = ctx.level().getSharedSpawnPos();
                    for (ServerPlayer p : ctx.players()) { p.teleportTo(ctx.level(), sp.getX()+0.5, sp.getY()+1, sp.getZ()+0.5, p.getYRot(), p.getXRot()); }
                    broadcast(ctx, "Все у спавна. Как в первый день. Только нервнее.");
                    sound(ctx, SoundEvents.CHORUS_FRUIT_TELEPORT, 0.9f, 1.0f);
                }),
                opt("to_surface", "На поверхность", "Поднимает всех на поверхность. Пещера тебя отпустила.", ChoiceRarity.COMMON, ctx -> {
                    for (ServerPlayer p : ctx.players()) { BlockPos top = ctx.level().getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, p.blockPosition()); p.teleportTo(ctx.level(), top.getX()+0.5, top.getY(), top.getZ()+0.5, p.getYRot(), p.getXRot()); p.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 20*5, 0)); }
                    broadcast(ctx, "На свежий воздух! Вдохнул — и обратно в хаос.");
                    sound(ctx, SoundEvents.ENDERMAN_TELEPORT, 0.8f, 1.2f);
                })
        ));
        regP("tp_swap", "Обмен местами", "Кооп-хаос: кто где окажется?", ChoiceCategory.COOP, FateMode.ADVENTURE, 0, List.of(
                opt("swap", "Поменяться местами", "Случайно перемешивает позиции игроков. Наслаждайся.", ChoiceRarity.RARE, ctx -> {
                    List<ServerPlayer> ps = new ArrayList<>(ctx.players());
                    if (ps.size() < 2) { broadcast(ctx, "Никого менять местами... судьба расстроена."); return; }
                    List<double[]> poses = new ArrayList<>();
                    for (ServerPlayer p : ps) poses.add(new double[]{p.getX(), p.getY(), p.getZ(), p.getYRot(), p.getXRot()});
                    for (int i = 0; i < ps.size(); i++) {
                        double[] to = poses.get((i + 1) % poses.size());
                        ServerPlayer p = ps.get(i);
                        p.teleportTo(ctx.level(), to[0], to[1], to[2], (float) to[3], (float) to[4]);
                        p.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 20*6, 0));
                    }
                    broadcast(ctx, "РОКИРОВКА! Вы поменялись местами. Кто теперь где?!");
                    sound(ctx, SoundEvents.ENDERMAN_TELEPORT, 1.0f, 0.7f);
                }),
                opt("meet", "Собраться у лидера", "Телепортирует всех к случайному игроку. Орешки ему.", ChoiceRarity.UNCOMMON, ctx -> {
                    ServerPlayer leader = ctx.randomPlayer();
                    if (leader == null) return;
                    for (ServerPlayer p : ctx.players()) { p.teleportTo(ctx.level(), leader.getX(), leader.getY(), leader.getZ(), p.getYRot(), p.getXRot()); }
                    broadcast(ctx, "Все к " + leader.getGameProfile().getName() + "! Обнимашки (принудительные).");
                    sound(ctx, SoundEvents.CHORUS_FRUIT_TELEPORT, 0.9f, 1.1f);
                })
        ));
    }

    private static BlockPos randomNearby(ServerLevel level, BlockPos origin, int radius) {
        int dx = Mth.nextInt(level.random, -radius, radius);
        int dz = Mth.nextInt(level.random, -radius, radius);
        BlockPos target = origin.offset(dx, 0, dz);
        return level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, target);
    }

    // ---------------- INVENTORY / LOOT ----------------
    private static void registerInventoryChaos() {
        regP("loot_ores", "Рудная лотерея", "Судьба раздаёт ресурсы. Но не бесплатно.", ChoiceCategory.EVENT, FateMode.CLASSIC, 0, List.of(
                opt("iron", "Железо, но тяжело", "Каждому 16 железа, но ты медленный на 60 сек.", ChoiceRarity.COMMON, ctx -> { giveAll(ctx, new ItemStack(Items.IRON_INGOT, 16)); addEffectAll(ctx, MobEffects.MOVEMENT_SLOWDOWN, 20*60, 0); broadcast(ctx, "Железный дождь! ...почему ноги такие тяжёлые?"); sound(ctx, SoundEvents.ANVIL_LAND, 0.5f, 1.2f); }),
                opt("gold", "Золото и жадность", "Каждому 12 золота, но на 45 сек светишься как лут.", ChoiceRarity.COMMON, ctx -> { giveAll(ctx, new ItemStack(Items.GOLD_INGOT, 12)); addEffectAll(ctx, MobEffects.GLOWING, 20*45, 0); broadcast(ctx, "Золотой шанс! Все видят, кто тут богач."); sound(ctx, SoundEvents.PIGLIN_ADMIRING_ITEM, 0.8f, 1.0f); })
        ));
        regP("loot_diamonds", "Алмазная дилемма", "Редкий момент. С подвохом, конечно.", ChoiceCategory.EVENT, FateMode.ADVENTURE, 10, List.of(
                opt("diamonds", "Алмазы", "Каждому 2 алмаза, но рядом появляется завистливый vex.", ChoiceRarity.RARE, ctx -> { giveAll(ctx, new ItemStack(Items.DIAMOND, 2)); spawn(ctx, EntityType.VEX, 1); broadcast(ctx, "Блестит! И кто-то это заметил..."); sound(ctx, SoundEvents.VEX_AMBIENT, 0.8f, 1.0f); }),
                opt("xp", "Опыт", "Каждому 160 XP и скорость на минуту.", ChoiceRarity.UNCOMMON, ctx -> { for (ServerPlayer p: ctx.players()) { p.giveExperiencePoints(160); p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 20*60, 0)); } broadcast(ctx, "Опыт — тоже ресурс. И мозги работают быстрее."); sound(ctx, SoundEvents.PLAYER_LEVELUP, 0.7f, 1.2f); })
        ));
        regP("loot_food", "Еда или еда", "Голод — не шутка. Но судьба — шутка.", ChoiceCategory.EVENT, FateMode.CLASSIC, 0, List.of(
                opt("meat", "Мясной пир", "Стейки и свинина + регенерация.", ChoiceRarity.COMMON, ctx -> { giveAll(ctx, new ItemStack(Items.COOKED_BEEF, 8), new ItemStack(Items.COOKED_PORKCHOP, 8)); addEffectAll(ctx, MobEffects.REGENERATION, 20*10, 0); broadcast(ctx, "Пир! Жрите, бойцы."); sound(ctx, SoundEvents.GENERIC_EAT, 0.8f, 0.8f); }),
                opt("sweet", "Сладкая рулетка", "Торты и золотое яблоко. Но кому-то выпадет сахарная скорость.", ChoiceRarity.UNCOMMON, ctx -> { giveAll(ctx, new ItemStack(Items.CAKE, 1), new ItemStack(Items.GOLDEN_APPLE, 1), new ItemStack(Items.SUGAR, 8)); addEffectAll(ctx, MobEffects.MOVEMENT_SPEED, 20*30, 1); broadcast(ctx, "Сладкая жизнь! Сахарный угар на 30 сек."); sound(ctx, SoundEvents.PLAYER_BURP, 0.8f, 1.0f); })
        ));
        regP("loot_tnt", "Взрывные подарки", "Это точно хорошая идея? (Да.)", ChoiceCategory.EVENT, FateMode.ADVENTURE, 0, List.of(
                opt("tnt", "TNT", "Каждому 8 TNT, огниво и огнестойкость.", ChoiceRarity.RARE, ctx -> { giveAll(ctx, new ItemStack(Items.TNT, 8), new ItemStack(Items.FLINT_AND_STEEL, 1)); addEffectAll(ctx, MobEffects.FIRE_RESISTANCE, 20*60, 0); broadcast(ctx, "БУМ? БУМ. БУМ!"); sound(ctx, SoundEvents.TNT_PRIMED, 1.0f, 1.0f); }),
                opt("shield", "Я боюсь", "Щит, вода и сопротивление. Скучно, но живо.", ChoiceRarity.COMMON, ctx -> { giveAll(ctx, new ItemStack(Items.SHIELD, 1), new ItemStack(Items.WATER_BUCKET, 1)); addEffectAll(ctx, MobEffects.DAMAGE_RESISTANCE, 20*30, 0); broadcast(ctx, "Безопасность победила. Пока."); sound(ctx, SoundEvents.SHIELD_BLOCK, 0.8f, 1.0f); })
        ));
        regP("loot_tools", "Инструменты судьбы", "Что нужнее сейчас?", ChoiceCategory.EVENT, FateMode.CLASSIC, 0, List.of(
                opt("pickaxe", "Кирка", "Железная кирка + факелы, но голод (шахтёрская жизнь).", ChoiceRarity.COMMON, ctx -> { giveAll(ctx, new ItemStack(Items.IRON_PICKAXE, 1), new ItemStack(Items.TORCH, 32)); addEffectAll(ctx, MobEffects.HUNGER, 20*20, 0); broadcast(ctx, "Копать — значит жить. И хотеть есть."); }),
                opt("axe", "Топор", "Железный топор + щит, но медлительность (тяжёлый).", ChoiceRarity.COMMON, ctx -> { giveAll(ctx, new ItemStack(Items.IRON_AXE, 1), new ItemStack(Items.SHIELD, 1)); addEffectAll(ctx, MobEffects.MOVEMENT_SLOWDOWN, 20*30, 0); broadcast(ctx, "Лес и защита. Топор тяжёлый, как твоя судьба."); })
        ));
        regP("loot_ender", "Эндер-набор", "Странные вещи от судьбы.", ChoiceCategory.EVENT, FateMode.ADVENTURE, 10, List.of(
                opt("pearls", "Жемчуг эндера", "4 жемчуга каждому, но тошнота 10 сек (портал в желудке).", ChoiceRarity.UNCOMMON, ctx -> { giveAll(ctx, new ItemStack(Items.ENDER_PEARL, 4)); addEffectAll(ctx, MobEffects.CONFUSION, 20*10, 0); broadcast(ctx, "Телепортироваться — плохая привычка. Желудок не одобряет."); }),
                opt("chorus", "Хорус", "16 хорус-фруктов + случайный прыжок судьбы.", ChoiceRarity.UNCOMMON, ctx -> { giveAll(ctx, new ItemStack(Items.CHORUS_FRUIT, 16)); for (ServerPlayer p : ctx.players()) { p.addEffect(new MobEffectInstance(MobEffects.JUMP, 20*30, 2)); } broadcast(ctx, "Вкус странный, эффект интересный. Прыгать тоже."); })
        ));
        regP("loot_arrows", "Боезапас", "Для тех, кто любит дистанцию.", ChoiceCategory.EVENT, FateMode.CLASSIC, 0, List.of(
                opt("arrows", "Стрелы", "64 стрелы и лук, но лёгкое свечение (снайпер виден).", ChoiceRarity.COMMON, ctx -> { giveAll(ctx, new ItemStack(Items.BOW, 1), new ItemStack(Items.ARROW, 64)); addEffectAll(ctx, MobEffects.GLOWING, 20*30, 0); broadcast(ctx, "Лук заряжен. И ты светишься, гений маскировки."); }),
                opt("crossbow", "Арбалет", "Арбалет и 32 стрелы, но медленнее на 20 сек.", ChoiceRarity.COMMON, ctx -> { giveAll(ctx, new ItemStack(Items.CROSSBOW, 1), new ItemStack(Items.ARROW, 32)); addEffectAll(ctx, MobEffects.MOVEMENT_SLOWDOWN, 20*20, 0); broadcast(ctx, "Арбалет — для солидных. Солидные не бегают."); })
        ));
        regP("loot_junk", "Сокровище или мусор", "Судьба в настроении шутить. Очень громко.", ChoiceCategory.EVENT, FateMode.CHAOS, 0, List.of(
                opt("junk", "Подозрительный сундук", "Куча мусора... но внутри 1 алмаз и 1 тотем.", ChoiceRarity.UNCOMMON, ctx -> {
                    giveAll(ctx, new ItemStack(Items.ROTTEN_FLESH, 16), new ItemStack(Items.POISONOUS_POTATO, 3), new ItemStack(Items.STICK, 32), new ItemStack(Items.DIAMOND, 1), new ItemStack(Items.TOTEM_OF_UNDYING, 1));
                    broadcast(ctx, "Ну... алмаз и ТОТЕМ же есть. Мусор — бонус.");
                    sound(ctx, SoundEvents.TOTEM_USE, 0.4f, 1.4f);
                }),
                opt("cookie", "Печеньки судьбы", "64 печеньки + реген. Мораль реально важна.", ChoiceRarity.COMMON, ctx -> { giveAll(ctx, new ItemStack(Items.COOKIE, 64)); addEffectAll(ctx, MobEffects.REGENERATION, 20*8, 0); broadcast(ctx, "Печеньки решают всё. Это доказано наукой судьбы."); })
        ));
    }

    // ---------------- MOBS ----------------
    private static void registerMobChaos() {
        reg("mob_chickens", "Куриный апокалипсис", "Кудах-кудах.", ChoiceCategory.EVENT, FateMode.ADVENTURE, 0, List.of(
                opt("chickens", "Куры", "Спавнит кур вокруг игроков.", ChoiceRarity.COMMON, ctx -> { spawn(ctx, EntityType.CHICKEN, 6); broadcast(ctx, "КУДАХ!"); }),
                opt("cow_party", "Коровья вечеринка", "Спавнит коров вокруг игроков.", ChoiceRarity.COMMON, ctx -> { spawn(ctx, EntityType.COW, 4); broadcast(ctx, "Мууу!"); })
        ));
        reg("mob_bees", "Пчелиный вопрос", "Жужжание приближается.", ChoiceCategory.EVENT, FateMode.ADVENTURE, 0, List.of(
                opt("bees", "Пчёлы", "Спавнит пчёл (много).", ChoiceRarity.UNCOMMON, ctx -> { spawn(ctx, EntityType.BEE, 5); broadcast(ctx, "ЖЖЖЖЖ!"); }),
                opt("honey", "Мирный мёд", "Мёд и сахар вместо пчёл.", ChoiceRarity.COMMON, ctx -> { giveAll(ctx, new ItemStack(Items.HONEY_BOTTLE, 3), new ItemStack(Items.SUGAR, 8)); broadcast(ctx, "Сладко и безопасно."); })
        ));
        reg("mob_slimes", "Слизневый день", "Прыг-скок.", ChoiceCategory.EVENT, FateMode.ADVENTURE, 0, List.of(
                opt("slimes", "Слизни", "Спавнит слизней.", ChoiceRarity.UNCOMMON, ctx -> { spawn(ctx, EntityType.SLIME, 3); broadcast(ctx, "Слизь повсюду."); }),
                opt("magma", "Магмовые кубы", "Спавнит магмовых кубов (опаснее).", ChoiceRarity.RARE, ctx -> { spawn(ctx, EntityType.MAGMA_CUBE, 2); broadcast(ctx, "Горячая слизь!"); })
        ));
        reg("mob_undead", "Ночь нежити", "Классика жанра.", ChoiceCategory.EVENT, FateMode.CLASSIC, 0, List.of(
                opt("zombies", "Зомби", "Спавнит зомби.", ChoiceRarity.UNCOMMON, ctx -> { spawn(ctx, EntityType.ZOMBIE, 4); broadcast(ctx, "Они идут..."); }),
                opt("skeletons", "Скелеты", "Спавнит скелетов.", ChoiceRarity.UNCOMMON, ctx -> { spawn(ctx, EntityType.SKELETON, 3); broadcast(ctx, "Кости стучат."); })
        ));
        reg("mob_creepers", "Криперная рулетка", "Тссс...", ChoiceCategory.EVENT, FateMode.ADVENTURE, 0, List.of(
                opt("creepers", "Криперы", "Спавнит криперов вокруг.", ChoiceRarity.RARE, ctx -> { spawn(ctx, EntityType.CREEPER, 2); broadcast(ctx, "Тсссс... БУМ?"); }),
                opt("cats", "Котики-защитники", "Спавнит котов (криперы боятся котов!).", ChoiceRarity.UNCOMMON, ctx -> { spawn(ctx, EntityType.CAT, 2); broadcast(ctx, "Котики спасут мир."); })
        ));
        reg("mob_piglins", "Деловые переговоры", "Золото решает.", ChoiceCategory.EVENT, FateMode.ADVENTURE, 10, List.of(
                opt("piglins", "Пиглины", "Спавнит пиглинов (будьте в золоте!).", ChoiceRarity.RARE, ctx -> { spawn(ctx, EntityType.PIGLIN, 3); giveAll(ctx, new ItemStack(Items.GOLD_INGOT, 4)); broadcast(ctx, "Пиглины пришли поторговать... наверное."); }),
                opt("gold_gift", "Просто золото", "Без пиглинов, просто золото.", ChoiceRarity.UNCOMMON, ctx -> { giveAll(ctx, new ItemStack(Items.GOLD_INGOT, 10)); broadcast(ctx, "Золото без вопросов."); })
        ));
        reg("mob_witch", "Ведьмин час", "Что-то варится.", ChoiceCategory.EVENT, FateMode.ADVENTURE, 0, List.of(
                opt("witch", "Ведьма", "Спавнит ведьму.", ChoiceRarity.RARE, ctx -> { spawn(ctx, EntityType.WITCH, 1); broadcast(ctx, "Ведьма прибыла."); }),
                opt("potions", "Зелья", "Получить полезные зелья.", ChoiceRarity.UNCOMMON, ctx -> { giveAll(ctx, new ItemStack(Items.POTION, 1), new ItemStack(Items.GOLDEN_APPLE, 1)); broadcast(ctx, "Зелья — безопаснее ведьмы (обычно)."); })
        ));
        reg("mob_endermen", "Взгляд в пустоту", "Не смотри им в глаза.", ChoiceCategory.EVENT, FateMode.CHAOS, 10, List.of(
                opt("endermen", "Эндермены", "Спавнит эндерменов.", ChoiceRarity.RARE, ctx -> { spawn(ctx, EntityType.ENDERMAN, 2); broadcast(ctx, "Не моргай."); }),
                opt("pumpkin", "Тыква-щит", "Тыквы на голову (символически) + жемчуг.", ChoiceRarity.UNCOMMON, ctx -> { giveAll(ctx, new ItemStack(Items.CARVED_PUMPKIN, 1), new ItemStack(Items.ENDER_PEARL, 2)); broadcast(ctx, "Тыква спасёт от неловких взглядов."); })
        ));
        reg("mob_phantom", "Ночные гости", "Кто не спал?", ChoiceCategory.EVENT, FateMode.ADVENTURE, 0, List.of(
                opt("phantoms", "Фантомы", "Спавнит фантомов.", ChoiceRarity.RARE, ctx -> { spawn(ctx, EntityType.PHANTOM, 2); broadcast(ctx, "Фантомы чувствуют бессонницу."); }),
                opt("bed", "Сон", "Кровать и молоко.", ChoiceRarity.COMMON, ctx -> { giveAll(ctx, new ItemStack(Items.WHITE_BED, 1), new ItemStack(Items.MILK_BUCKET, 1)); broadcast(ctx, "Пора спать."); })
        ));
        reg("mob_golems", "Железная защита", "Большой друг.", ChoiceCategory.EVENT, FateMode.ADVENTURE, 10, List.of(
                opt("iron_golem", "Железный голем", "Спавнит железного голема рядом с каждым.", ChoiceRarity.RARE, ctx -> { spawnAny(ctx, EntityType.IRON_GOLEM, 1); broadcast(ctx, "Железный защитник прибыл."); }),
                opt("snow_golem", "Снежные големы", "Спавнит снежных големов (весело).", ChoiceRarity.UNCOMMON, ctx -> { spawnAny(ctx, EntityType.SNOW_GOLEM, 2); broadcast(ctx, "Снежная армия!"); })
        ));
    }

    // ---------------- POTIONS / EFFECTS ----------------
    private static void registerPotionChaos() {
        regP("potion_speed", "Скорость", "Быстро или очень быстро?", ChoiceCategory.BUFF_DEBUFF, FateMode.CLASSIC, 0, List.of(
                opt("speed1", "Скорость I", "Скорость I на 5 минут.", ChoiceRarity.COMMON, ctx -> { addEffectAll(ctx, MobEffects.MOVEMENT_SPEED, 20*60*5, 0); broadcast(ctx, "Быстрее!"); }),
                opt("speed2", "Скорость II", "Скорость II на 3 минуты, но голод.", ChoiceRarity.UNCOMMON, ctx -> { addEffectAll(ctx, MobEffects.MOVEMENT_SPEED, 20*60*3, 1); addEffectAll(ctx, MobEffects.HUNGER, 20*30, 0); broadcast(ctx, "Очень быстро!"); })
        ));
        regP("potion_strength", "Сила", "Ударь сильнее.", ChoiceCategory.BUFF_DEBUFF, FateMode.CLASSIC, 0, List.of(
                opt("str1", "Сила I", "Сила I на 4 минуты.", ChoiceRarity.COMMON, ctx -> { addEffectAll(ctx, MobEffects.DAMAGE_BOOST, 20*60*4, 0); broadcast(ctx, "Сила течёт в руках."); }),
                opt("str2", "Сила II", "Сила II на 2 минуты.", ChoiceRarity.UNCOMMON, ctx -> { addEffectAll(ctx, MobEffects.DAMAGE_BOOST, 20*60*2, 1); broadcast(ctx, "РАЗРУШЕНИЕ!"); })
        ));
        regP("potion_jump", "Прыгучесть", "Пора попрыгать.", ChoiceCategory.BUFF_DEBUFF, FateMode.CLASSIC, 0, List.of(
                opt("jump2", "Прыгучесть II", "Прыгучесть II на 4 минуты.", ChoiceRarity.COMMON, ctx -> { addEffectAll(ctx, MobEffects.JUMP, 20*60*4, 1); broadcast(ctx, "Прыг-скок!"); }),
                opt("jump5", "Прыгучесть V", "Прыгучесть V на 90 секунд.", ChoiceRarity.RARE, ctx -> { addEffectAll(ctx, MobEffects.JUMP, 20*90, 4); addEffectAll(ctx, MobEffects.SLOW_FALLING, 20*90, 0); broadcast(ctx, "ЛУННАЯ ПОХОДКА!"); })
        ));
        regP("potion_invis", "Невидимость", "Скроемся?", ChoiceCategory.BUFF_DEBUFF, FateMode.ADVENTURE, 0, List.of(
                opt("invis", "Невидимость", "Невидимость на 3 минуты.", ChoiceRarity.UNCOMMON, ctx -> { addEffectAll(ctx, MobEffects.INVISIBILITY, 20*60*3, 0); broadcast(ctx, "Вас не видно."); }),
                opt("glow", "Свечение", "Свечение на 3 минуты (все вас видят).", ChoiceRarity.CURSED, ctx -> { addEffectAll(ctx, MobEffects.GLOWING, 20*60*3, 0); broadcast(ctx, "Вы сияете. Это не всегда хорошо."); })
        ));
        regP("potion_water", "Подводный мир", "Вода зовёт.", ChoiceCategory.BUFF_DEBUFF, FateMode.CLASSIC, 0, List.of(
                opt("water_breath", "Подводное дыхание", "Подводное дыхание на 6 минут.", ChoiceRarity.COMMON, ctx -> { addEffectAll(ctx, MobEffects.WATER_BREATHING, 20*60*6, 0); broadcast(ctx, "Теперь можно жить в океане."); }),
                opt("dolphin", "Грация дельфина", "Грация дельфина + ночное зрение.", ChoiceRarity.UNCOMMON, ctx -> { addEffectAll(ctx, MobEffects.DOLPHINS_GRACE, 20*60*5, 0); addEffectAll(ctx, MobEffects.NIGHT_VISION, 20*60*5, 0); broadcast(ctx, "Плыви как рыба!"); })
        ));
        regP("potion_luck", "Удача/неудача", "Что на этот раз?", ChoiceCategory.BUFF_DEBUFF, FateMode.ADVENTURE, 0, List.of(
                opt("luck", "Удача", "Удача на 10 минут.", ChoiceRarity.UNCOMMON, ctx -> { addEffectAll(ctx, MobEffects.LUCK, 20*60*10, 0); broadcast(ctx, "Сегодня ваш день!"); }),
                opt("unluck", "Неудача", "Неудача на 5 минут, но алмаз в подарок.", ChoiceRarity.CURSED, ctx -> { addEffectAll(ctx, MobEffects.UNLUCK, 20*60*5, 0); giveAll(ctx, new ItemStack(Items.DIAMOND, 1)); broadcast(ctx, "Не повезло... но алмаз есть."); })
        ));
        regP("potion_darkness", "Тьма", "Темнота бывает разной.", ChoiceCategory.EVENT, FateMode.ADVENTURE, 0, List.of(
                opt("darkness", "Темнота", "Эффект темноты на 30 секунд.", ChoiceRarity.RARE, ctx -> { addEffectAll(ctx, MobEffects.DARKNESS, 20*30, 0); broadcast(ctx, "Тьма сгущается..."); }),
                opt("night_vision", "Ночное зрение", "Ночное зрение на 8 минут.", ChoiceRarity.COMMON, ctx -> { addEffectAll(ctx, MobEffects.NIGHT_VISION, 20*60*8, 0); broadcast(ctx, "Теперь видно всё."); })
        ));
        regP("potion_levitation", "Левитация", "Вверх или вниз?", ChoiceCategory.EVENT, FateMode.CHAOS, 0, List.of(
                opt("levitate", "Левитация", "Левитация на 10 секунд + slow falling.", ChoiceRarity.RARE, ctx -> { addEffectAll(ctx, MobEffects.LEVITATION, 20*10, 0); addEffectAll(ctx, MobEffects.SLOW_FALLING, 20*25, 0); broadcast(ctx, "Вверх!"); }),
                opt("slow_fall", "Пёрышко", "Медленное падение на 5 минут.", ChoiceRarity.COMMON, ctx -> { addEffectAll(ctx, MobEffects.SLOW_FALLING, 20*60*5, 0); broadcast(ctx, "Лёгкость во всём."); })
        ));
        regP("potion_poison", "Яд или лечение", "Рискованная медицина.", ChoiceCategory.BUFF_DEBUFF, FateMode.CHAOS, 0, List.of(
                opt("poison", "Яд", "Яд на 10 секунд (но не смертельный) + молоко в подарок.", ChoiceRarity.CURSED, ctx -> { addEffectAll(ctx, MobEffects.POISON, 20*10, 0); giveAll(ctx, new ItemStack(Items.MILK_BUCKET, 1)); broadcast(ctx, "Немного яда. Молоко рядом."); }),
                opt("regen", "Регенерация", "Регенерация II на 20 секунд.", ChoiceRarity.UNCOMMON, ctx -> { addEffectAll(ctx, MobEffects.REGENERATION, 20*20, 1); broadcast(ctx, "Лечение!"); })
        ));
        regP("potion_confusion", "Тошнота и веселье", "Странное ощущение.", ChoiceCategory.EVENT, FateMode.CHAOS, 0, List.of(
                opt("nausea", "Тошнота", "Тошнота на 15 секунд + торт.", ChoiceRarity.CURSED, ctx -> { addEffectAll(ctx, MobEffects.CONFUSION, 20*15, 0); giveAll(ctx, new ItemStack(Items.CAKE, 1)); broadcast(ctx, "Уууух... держитесь."); }),
                opt("hero", "Герой деревни", "Герой деревни на 5 минут.", ChoiceRarity.UNCOMMON, ctx -> { addEffectAll(ctx, MobEffects.HERO_OF_THE_VILLAGE, 20*60*5, 0); broadcast(ctx, "Вас любят жители!"); })
        ));
        regP("potion_haste", "Шахтёрский режим", "Копай быстрее.", ChoiceCategory.BUFF_DEBUFF, FateMode.CLASSIC, 0, List.of(
                opt("haste2", "Спешка II", "Спешка II на 5 минут.", ChoiceRarity.UNCOMMON, ctx -> { addEffectAll(ctx, MobEffects.DIG_SPEED, 20*60*5, 1); broadcast(ctx, "Копаем быстро!"); }),
                opt("fatigue", "Усталость", "Усталость на 60 секунд, но 2 алмаза.", ChoiceRarity.CURSED, ctx -> { addEffectAll(ctx, MobEffects.DIG_SLOWDOWN, 20*60, 1); giveAll(ctx, new ItemStack(Items.DIAMOND, 2)); broadcast(ctx, "Руки тяжелые, зато карманы полные."); })
        ));
        regP("potion_resistance", "Защита", "Танк-режим.", ChoiceCategory.BUFF_DEBUFF, FateMode.CLASSIC, 0, List.of(
                opt("res", "Сопротивление", "Сопротивление на 4 минуты.", ChoiceRarity.UNCOMMON, ctx -> { addEffectAll(ctx, MobEffects.DAMAGE_RESISTANCE, 20*60*4, 0); broadcast(ctx, "Броня из воздуха!"); }),
                opt("fire_res", "Огнестойкость", "Огнестойкость на 6 минут.", ChoiceRarity.COMMON, ctx -> { addEffectAll(ctx, MobEffects.FIRE_RESISTANCE, 20*60*6, 0); broadcast(ctx, "Огонь больше не страшен."); })
        ));
    }

    // ---------------- WORLD RULES ----------------
    private static void registerWorldRuleChaos() {
        reg("rule_keepinv", "Смерть по-новому", "Как будем умирать?", ChoiceCategory.WORLD_RULE, FateMode.ADVENTURE, 0, List.of(
                opt("keep_on", "KeepInventory ON", "Включить сохранение инвентаря.", ChoiceRarity.RARE, ctx -> { ctx.level().getGameRules().getRule(GameRules.RULE_KEEPINVENTORY).set(true, ctx.server()); broadcast(ctx, "KeepInventory включён. Смерть стала легче."); }),
                opt("keep_off", "KeepInventory OFF", "Выключить сохранение инвентаря + тотем в подарок.", ChoiceRarity.CURSED, ctx -> { ctx.level().getGameRules().getRule(GameRules.RULE_KEEPINVENTORY).set(false, ctx.server()); giveAll(ctx, new ItemStack(Items.TOTEM_OF_UNDYING, 1)); broadcast(ctx, "KeepInventory выключен. Осторожнее..."); })
        ));
        reg("rule_mobgrief", "Мобы и разрушения", "Криперы благодарны.", ChoiceCategory.WORLD_RULE, FateMode.ADVENTURE, 0, List.of(
                opt("grief_off", "MobGriefing OFF", "Мобы перестают ломать блоки.", ChoiceRarity.UNCOMMON, ctx -> { ctx.level().getGameRules().getRule(GameRules.RULE_MOBGRIEFING).set(false, ctx.server()); broadcast(ctx, "MobGriefing выключен. Дома в безопасности."); }),
                opt("grief_on", "MobGriefing ON", "Мобы снова ломают блоки. Хаос.", ChoiceRarity.RARE, ctx -> { ctx.level().getGameRules().getRule(GameRules.RULE_MOBGRIEFING).set(true, ctx.server()); broadcast(ctx, "MobGriefing включен. Прячьте дома."); })
        ));
        reg("rule_daycycle", "Солнце слушается", "Остановить время или пустить.", ChoiceCategory.WORLD_RULE, FateMode.ADVENTURE, 0, List.of(
                opt("cycle_off", "Остановить цикл дня", "Остановить смену дня и ночи.", ChoiceRarity.RARE, ctx -> { ctx.level().getGameRules().getRule(GameRules.RULE_DAYLIGHT).set(false, ctx.server()); broadcast(ctx, "Солнце застыло."); }),
                opt("cycle_on", "Запустить цикл дня", "Включить смену дня и ночи.", ChoiceRarity.COMMON, ctx -> { ctx.level().getGameRules().getRule(GameRules.RULE_DAYLIGHT).set(true, ctx.server()); broadcast(ctx, "Время снова течёт."); })
        ));
        reg("rule_falldamage", "Гравитация и боль", "Падать мягко или больно?", ChoiceCategory.WORLD_RULE, FateMode.ADVENTURE, 0, List.of(
                opt("fall_off", "FallDamage OFF", "Выключить урон от падения на время веселья.", ChoiceRarity.RARE, ctx -> { ctx.level().getGameRules().getRule(GameRules.RULE_FALL_DAMAGE).set(false, ctx.server()); broadcast(ctx, "Урон от падения выключен. Прыгай!"); }),
                opt("fall_on", "FallDamage ON", "Включить урон от падения.", ChoiceRarity.COMMON, ctx -> { ctx.level().getGameRules().getRule(GameRules.RULE_FALL_DAMAGE).set(true, ctx.server()); broadcast(ctx, "Падать снова больно."); })
        ));
        reg("rule_fire", "Огонь", "Гореть или не гореть?", ChoiceCategory.WORLD_RULE, FateMode.ADVENTURE, 0, List.of(
                opt("fire_off", "FireTick OFF", "Огонь больше не распространяется.", ChoiceRarity.UNCOMMON, ctx -> { ctx.level().getGameRules().getRule(GameRules.RULE_DOFIRETICK).set(false, ctx.server()); broadcast(ctx, "Огонь перестал распространяться."); }),
                opt("fire_on", "FireTick ON", "Огонь снова распространяется.", ChoiceRarity.RARE, ctx -> { ctx.level().getGameRules().getRule(GameRules.RULE_DOFIRETICK).set(true, ctx.server()); broadcast(ctx, "Огонь снова живой. Берегите дерево!"); })
        ));
        reg("rule_sleep", "Сон", "Спать можно по-разному.", ChoiceCategory.WORLD_RULE, FateMode.CLASSIC, 0, List.of(
                opt("sleep_1", "1 игрок может пропустить ночь", "playersSleepingPercentage = 1.", ChoiceRarity.UNCOMMON, ctx -> { ctx.level().getGameRules().getRule(GameRules.RULE_PLAYERS_SLEEPING_PERCENTAGE).set(1, ctx.server()); broadcast(ctx, "Теперь достаточно одного спящего."); }),
                opt("sleep_100", "Все должны спать", "playersSleepingPercentage = 100.", ChoiceRarity.COMMON, ctx -> { ctx.level().getGameRules().getRule(GameRules.RULE_PLAYERS_SLEEPING_PERCENTAGE).set(100, ctx.server()); broadcast(ctx, "Спать должны все!"); })
        ));
    }

    // ---------------- PLAYER CHAOS ----------------
    private static void registerPlayerChaos() {
        regP("hp_chaos", "Сердца судьбы", "Здоровье — вопрос выбора.", ChoiceCategory.BUFF_DEBUFF, FateMode.ADVENTURE, 0, List.of(
                opt("heal", "Полное лечение", "Полностью восстановить здоровье и голод.", ChoiceRarity.UNCOMMON, ctx -> { for (ServerPlayer p : ctx.players()) { p.setHealth(p.getMaxHealth()); p.getFoodData().setFoodLevel(20); p.getFoodData().setSaturation(10f); } broadcast(ctx, "Все исцелены!"); }),
                opt("half", "Половина сердца", "Оставить 1 HP, но дать тотем.", ChoiceRarity.CURSED, ctx -> { for (ServerPlayer p : ctx.players()) { p.setHealth(1.0F); p.getInventory().add(new ItemStack(Items.TOTEM_OF_UNDYING, 1)); } broadcast(ctx, "На волоске... но с тотемом."); })
        ));
        regP("food_chaos", "Голодная игра", "Кушать или не кушать.", ChoiceCategory.BUFF_DEBUFF, FateMode.ADVENTURE, 0, List.of(
                opt("feast", "Пир", "Полный голод и насыщение.", ChoiceRarity.COMMON, ctx -> { for (ServerPlayer p : ctx.players()) { p.getFoodData().setFoodLevel(20); p.getFoodData().setSaturation(20f); } broadcast(ctx, "Пир!"); }),
                opt("starve", "Голод", "Голод почти на нуле, но стейк в подарок.", ChoiceRarity.CURSED, ctx -> { for (ServerPlayer p : ctx.players()) { p.getFoodData().setFoodLevel(2); p.getFoodData().setSaturation(0f); p.getInventory().add(new ItemStack(Items.COOKED_BEEF, 4)); } broadcast(ctx, "Голодный режим активирован."); })
        ));
        regP("size_vibe", "Тело меняется", "Ощущения странные.", ChoiceCategory.BUFF_DEBUFF, FateMode.CHAOS, 0, List.of(
                opt("tiny_vibe", "Мини-режим (вайб)", "Скорость + слабость + медленное падение (ощущение маленького).", ChoiceRarity.UNCOMMON, ctx -> { addEffectAll(ctx, MobEffects.MOVEMENT_SPEED, 20*60*3, 1); addEffectAll(ctx, MobEffects.WEAKNESS, 20*60*3, 0); addEffectAll(ctx, MobEffects.SLOW_FALLING, 20*60*3, 0); broadcast(ctx, "Вы стали... маленькими? (по ощущениям)"); }),
                opt("giant_vibe", "Гигант-режим (вайб)", "Сила + сопротивление + медлительность.", ChoiceRarity.UNCOMMON, ctx -> { addEffectAll(ctx, MobEffects.DAMAGE_BOOST, 20*60*3, 1); addEffectAll(ctx, MobEffects.DAMAGE_RESISTANCE, 20*60*3, 0); addEffectAll(ctx, MobEffects.MOVEMENT_SLOWDOWN, 20*60*3, 0); broadcast(ctx, "Вы чувствуете себя огромными."); })
        ));
        regP("fire_chaos", "Огонь судьбы", "Горячо.", ChoiceCategory.EVENT, FateMode.CHAOS, 0, List.of(
                opt("fire_self", "Поджечь игроков", "Поджечь на 5 секунд + огнестойкость после.", ChoiceRarity.CURSED, ctx -> { for (ServerPlayer p : ctx.players()) { p.setSecondsOnFire(5); } addEffectAll(ctx, MobEffects.FIRE_RESISTANCE, 20*60*2, 0); broadcast(ctx, "Горячо! Но потом будет норм."); }),
                opt("fire_res", "Антиогонь", "Огнестойкость на 8 минут.", ChoiceRarity.COMMON, ctx -> { addEffectAll(ctx, MobEffects.FIRE_RESISTANCE, 20*60*8, 0); broadcast(ctx, "Огонь отменяется."); })
        ));
        regP("xp_chaos", "Опыт", "Учёба — сила.", ChoiceCategory.EVENT, FateMode.CLASSIC, 0, List.of(
                opt("xp_big", "Много опыта", "+250 XP.", ChoiceRarity.RARE, ctx -> { for (ServerPlayer p : ctx.players()) p.giveExperiencePoints(250); broadcast(ctx, "Опыт льётся рекой!"); }),
                opt("xp_small", "Немного опыта", "+50 XP и книга.", ChoiceRarity.COMMON, ctx -> { for (ServerPlayer p : ctx.players()) p.giveExperiencePoints(50); giveAll(ctx, new ItemStack(Items.BOOK, 3)); broadcast(ctx, "Учитесь, учитесь."); })
        ));
        regP("elytra_moment", "Небесный дар", "Редкий выбор.", ChoiceCategory.LEGENDARY, FateMode.ADVENTURE, 20, List.of(
                opt("elytra", "Элитры", "Выдать элитры и 16 фейерверков.", ChoiceRarity.LEGENDARY, ctx -> { giveAll(ctx, new ItemStack(Items.ELYTRA, 1), new ItemStack(Items.FIREWORK_ROCKET, 16)); broadcast(ctx, "Небо теперь ваше."); }),
                opt("slowfall", "Безопасное небо", "Медленное падение на 10 минут и парашют-вайб.", ChoiceRarity.RARE, ctx -> { addEffectAll(ctx, MobEffects.SLOW_FALLING, 20*60*10, 0); giveAll(ctx, new ItemStack(Items.FEATHER, 16)); broadcast(ctx, "Падаем красиво."); })
        ));
    }

    // ---------------- GENDER / IDENTITY (Wildfire's Female Gender Mod) ----------------
    private static void registerGenderChaos() {
        if (!ModIntegrations.hasWildfireGender()) return;

        regP("gender_swap", "Смена пола", "Wildfire Gender Mod активен. Судьба любит трансформации.", ChoiceCategory.EVENT, FateMode.ADVENTURE, 0, List.of(
                opt("swap_gender", "Сменить пол", "Переключить пол каждому игроку (female/male).", ChoiceRarity.RARE, ctx -> {
                    int ok = 0;
                    for (ServerPlayer p : ctx.players()) { if (ModIntegrations.cycleWildfireGender(p)) ok++; }
                    broadcast(ctx, "Смена пола! Обновилось у " + ok + " игроков.");
                }),
                opt("random_gender", "Случайный пол", "Случайно поставить пол каждому игроку.", ChoiceRarity.RARE, ctx -> {
                    String[] genders = new String[]{"FEMALE", "MALE", "OTHER"};
                    int ok = 0;
                    for (ServerPlayer p : ctx.players()) {
                        String g = genders[ctx.random().nextInt(genders.length)];
                        if (ModIntegrations.setWildfireGender(p, g)) ok++;
                    }
                    broadcast(ctx, "Судьба случайно распределила роли (" + ok + " игроков).");
                })
        ));

        regP("gender_chaos_party", "Гендер-вечеринка", "Хаос идентичности!", ChoiceCategory.EVENT, FateMode.CHAOS, 0, List.of(
                opt("all_female", "Все FEMALE", "Установить всем FEMALE.", ChoiceRarity.UNCOMMON, ctx -> {
                    for (ServerPlayer p : ctx.players()) ModIntegrations.setWildfireGender(p, "FEMALE");
                    broadcast(ctx, "Все стали FEMALE.");
                }),
                opt("all_male", "Все MALE", "Установить всем MALE.", ChoiceRarity.UNCOMMON, ctx -> {
                    for (ServerPlayer p : ctx.players()) ModIntegrations.setWildfireGender(p, "MALE");
                    broadcast(ctx, "Все стали MALE.");
                }),
                opt("all_other", "Все OTHER", "Установить всем OTHER.", ChoiceRarity.RARE, ctx -> {
                    for (ServerPlayer p : ctx.players()) ModIntegrations.setWildfireGender(p, "OTHER");
                    broadcast(ctx, "Все стали OTHER. Хаос прекрасен.");
                })
        ));

        regP("gender_bonus", "Бонус трансформации", "Смена образа даёт силу.", ChoiceCategory.BUFF_DEBUFF, FateMode.ADVENTURE, 0, List.of(
                opt("swap_and_power", "Сменить и усилиться", "Сменить пол + Сила и Регенерация на 2 минуты.", ChoiceRarity.RARE, ctx -> {
                    for (ServerPlayer p : ctx.players()) { ModIntegrations.cycleWildfireGender(p); p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 20*60*2, 0)); p.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 20*30, 0)); }
                    broadcast(ctx, "Новая форма — новая сила!");
                }),
                opt("keep_but_gift", "Оставить как есть", "Не менять пол, получить подарок.", ChoiceRarity.COMMON, ctx -> { giveAll(ctx, new ItemStack(Items.GOLDEN_APPLE, 1), new ItemStack(Items.EMERALD, 4)); broadcast(ctx, "Стабильность и подарки."); })
        ));
    }

    // ---------------- TACZ CHAOS ----------------
    private static void registerTaczChaos() {
        if (!ModIntegrations.hasTacz()) return;

        regP("tacz_pistol", "Пистолетный выбор", "Маленькое, но опасное.", ChoiceCategory.EVENT, FateMode.CLASSIC, 0, List.of(
                opt("glock", "Glock 17", "Glock 17 + 9mm.", ChoiceRarity.UNCOMMON, ctx -> { for (ServerPlayer p:ctx.players()){ ModIntegrations.giveTaczGun(p,"tacz:glock_17"); ModIntegrations.giveTaczAmmo(p,"tacz:9mm",40);} broadcast(ctx,"Glock выдан."); }),
                opt("deagle", "Deagle", "Deagle + .50 AE.", ChoiceRarity.RARE, ctx -> { for (ServerPlayer p:ctx.players()){ ModIntegrations.giveTaczGun(p,"tacz:deagle"); ModIntegrations.giveTaczAmmo(p,"tacz:50ae",20);} broadcast(ctx,"Deagle. Стильно."); })
        ));
        regP("tacz_rifle", "Винтовочный выбор", "Серьёзный разговор.", ChoiceCategory.EVENT, FateMode.ADVENTURE, 5, List.of(
                opt("ak47", "AK-47", "AK-47 + 7.62x39.", ChoiceRarity.RARE, ctx -> { for (ServerPlayer p:ctx.players()){ ModIntegrations.giveTaczGun(p,"tacz:ak47"); ModIntegrations.giveTaczAmmo(p,"tacz:762x39",60);} broadcast(ctx,"AK-47 на месте."); }),
                opt("m4", "M4A1", "M4A1 + 5.56x45.", ChoiceRarity.RARE, ctx -> { for (ServerPlayer p:ctx.players()){ ModIntegrations.giveTaczGun(p,"tacz:m4a1"); ModIntegrations.giveTaczAmmo(p,"tacz:556x45",60);} broadcast(ctx,"M4A1 готов."); })
        ));
        regP("tacz_sniper", "Снайпер или дробовик", "Дистанция решает.", ChoiceCategory.EVENT, FateMode.ADVENTURE, 10, List.of(
                opt("awp", "AWP", "AWP + .308.", ChoiceRarity.LEGENDARY, ctx -> { for (ServerPlayer p:ctx.players()){ ModIntegrations.giveTaczGun(p,"tacz:ai_awp"); ModIntegrations.giveTaczAmmo(p,"tacz:308",20);} broadcast(ctx,"Один выстрел — один вопрос."); }),
                opt("db", "Дробовик", "DB-2 Durin + 12g.", ChoiceRarity.RARE, ctx -> { for (ServerPlayer p:ctx.players()){ ModIntegrations.giveTaczGun(p,"tacz:db_short"); ModIntegrations.giveTaczAmmo(p,"tacz:12g",24);} broadcast(ctx,"Близкая дистанция — ваш стиль."); })
        ));
        regP("tacz_smg", "SMG выбор", "Скорость и огонь.", ChoiceCategory.EVENT, FateMode.ADVENTURE, 0, List.of(
                opt("uzi", "UZI", "UZI + 9mm.", ChoiceRarity.UNCOMMON, ctx -> { for (ServerPlayer p:ctx.players()){ ModIntegrations.giveTaczGun(p,"tacz:uzi"); ModIntegrations.giveTaczAmmo(p,"tacz:9mm",64);} broadcast(ctx,"UZI в деле."); }),
                opt("p90", "P90", "P90 + 57x28.", ChoiceRarity.RARE, ctx -> { for (ServerPlayer p:ctx.players()){ ModIntegrations.giveTaczGun(p,"tacz:p90"); ModIntegrations.giveTaczAmmo(p,"tacz:57x28",60);} broadcast(ctx,"P90 — струя свинца."); })
        ));
        regP("tacz_heavy", "Тяжёлый аргумент", "Когда надо серьёзно.", ChoiceCategory.EVENT, FateMode.CHAOS, 10, List.of(
                opt("rpg", "RPG-7", "RPG-7 + ракета.", ChoiceRarity.LEGENDARY, ctx -> { for (ServerPlayer p:ctx.players()){ ModIntegrations.giveTaczGun(p,"tacz:rpg7"); ModIntegrations.giveTaczAmmo(p,"tacz:rpg_rocket",3);} broadcast(ctx,"Это было громко."); }),
                opt("m249", "M249", "M249 + 5.56x45.", ChoiceRarity.LEGENDARY, ctx -> { for (ServerPlayer p:ctx.players()){ ModIntegrations.giveTaczGun(p,"tacz:m249"); ModIntegrations.giveTaczAmmo(p,"tacz:556x45",100);} broadcast(ctx,"Пулемётное настроение."); })
        ));
        regP("tacz_ammo_supply", "Снабжение TACZ", "Боеприпасы решают всё.", ChoiceCategory.EVENT, FateMode.CLASSIC, 0, List.of(
                opt("ammo9", "9mm запас", "Много 9mm.", ChoiceRarity.COMMON, ctx -> { for (ServerPlayer p:ctx.players()){ ModIntegrations.giveTaczAmmo(p,"tacz:9mm",60);} broadcast(ctx,"9mm пополнены."); }),
                opt("ammo556", "5.56 запас", "Много 5.56.", ChoiceRarity.COMMON, ctx -> { for (ServerPlayer p:ctx.players()){ ModIntegrations.giveTaczAmmo(p,"tacz:556x45",60);} broadcast(ctx,"5.56 пополнены."); })
        ));
        regP("tacz_fun", "Странное оружие судьбы", "Что-то необычное.", ChoiceCategory.EVENT, FateMode.CHAOS, 0, List.of(
                opt("golden_deagle", "Золотой Deagle", "Golden Deagle + .357.", ChoiceRarity.LEGENDARY, ctx -> { for (ServerPlayer p:ctx.players()){ ModIntegrations.giveTaczGun(p,"tacz:deagle_golden"); ModIntegrations.giveTaczAmmo(p,"tacz:357mag",24);} broadcast(ctx,"ЗОЛОТОЙ ДИГЛ!"); }),
                opt("shield_target", "Тренировка", "Мишень + ammo box + стол оружейника.", ChoiceRarity.UNCOMMON, ctx -> { for (ServerPlayer p:ctx.players()){ ModIntegrations.giveItemById(p,"tacz:target",1); ModIntegrations.giveItemById(p,"tacz:ammo_box",1); ModIntegrations.giveItemById(p,"tacz:gun_smith_table",1);} broadcast(ctx,"Полный набор стрелка."); })
        ));
    }

    // ---------------- LRTactical CHAOS ----------------
    private static void registerLrTacticalChaos() {
        if (!ModIntegrations.hasLrTactical()) return;

        regP("lrt_melee_choice", "Ближний бой LRTactical", "Выбирай клинок.", ChoiceCategory.EVENT, FateMode.CLASSIC, 0, List.of(
                opt("melee", "Ближний бой", "Выдать melee предмет LRTactical.", ChoiceRarity.UNCOMMON, ctx -> { for (ServerPlayer p:ctx.players()) ModIntegrations.giveItemById(p,"lrtactical:melee",1); broadcast(ctx,"Холодное оружие выдано."); }),
                opt("shield", "Flash Shield", "Выдать flash shield.", ChoiceRarity.RARE, ctx -> { for (ServerPlayer p:ctx.players()) ModIntegrations.giveItemById(p,"lrtactical:flash_shield",1); broadcast(ctx,"Щит готов."); })
        ));
        regP("lrt_throwables", "Метательное безумие", "Кинуть — не подумать.", ChoiceCategory.EVENT, FateMode.ADVENTURE, 0, List.of(
                opt("throwable", "Метательное", "Выдать throwable.", ChoiceRarity.UNCOMMON, ctx -> { for (ServerPlayer p:ctx.players()) ModIntegrations.giveItemById(p,"lrtactical:throwable",3); broadcast(ctx,"Метательное получено."); }),
                opt("detonator", "Детонатор", "Выдать детонатор.", ChoiceRarity.RARE, ctx -> { for (ServerPlayer p:ctx.players()) ModIntegrations.giveItemById(p,"lrtactical:detonator",1); broadcast(ctx,"Детонатор в руках. Осторожно."); })
        ));
        regP("lrt_full_pack", "Тактический набор", "Полный комплект.", ChoiceCategory.EVENT, FateMode.ADVENTURE, 5, List.of(
                opt("full", "Полный набор", "Melee + throwable + flash shield.", ChoiceRarity.LEGENDARY, ctx -> { for (ServerPlayer p:ctx.players()){ ModIntegrations.giveItemById(p,"lrtactical:melee",1); ModIntegrations.giveItemById(p,"lrtactical:throwable",2); ModIntegrations.giveItemById(p,"lrtactical:flash_shield",1);} broadcast(ctx,"Тактический набор выдан."); }),
                opt("consumable", "Расходники", "Выдать consumable.", ChoiceRarity.UNCOMMON, ctx -> { for (ServerPlayer p:ctx.players()) ModIntegrations.giveItemById(p,"lrtactical:consumable",3); broadcast(ctx,"Расходники получены."); })
        ));
    }

    // ---------------- UPGRADER CHAOS ----------------
    private static void registerUpgraderChaos() {
        if (!ModIntegrations.hasUpgrader()) return;

        regP("upgrader_more", "Ещё апгрейдеры", "Азарт растёт.", ChoiceCategory.EVENT, FateMode.ADVENTURE, 0, List.of(
                opt("one", "Один апгрейдер", "Выдать 1 Upgrader.", ChoiceRarity.UNCOMMON, ctx -> { for (ServerPlayer p:ctx.players()) ModIntegrations.giveItemById(p,"upgrader:upgrader",1); broadcast(ctx,"Апгрейдер получен."); }),
                opt("two", "Два апгрейдера", "Выдать 2 Upgrader, но голод.", ChoiceRarity.RARE, ctx -> { for (ServerPlayer p:ctx.players()){ ModIntegrations.giveItemById(p,"upgrader:upgrader",2); p.getFoodData().setFoodLevel(6);} broadcast(ctx,"Двойной азарт!"); })
        ));
        regP("upgrader_risk", "Рискованный апгрейд", "Судьба любит ставки.", ChoiceCategory.STORY, FateMode.CHAOS, 0, List.of(
                opt("iron_gamble", "Железная ставка", "Upgrader + 16 железа.", ChoiceRarity.UNCOMMON, ctx -> { for (ServerPlayer p:ctx.players()){ ModIntegrations.giveItemById(p,"upgrader:upgrader",1); p.getInventory().add(new ItemStack(Items.IRON_INGOT,16)); } broadcast(ctx,"Ставка: железо."); }),
                opt("diamond_gamble", "Алмазная ставка", "Upgrader + 2 алмаза, но половина HP.", ChoiceRarity.CURSED, ctx -> { for (ServerPlayer p:ctx.players()){ ModIntegrations.giveItemById(p,"upgrader:upgrader",1); p.getInventory().add(new ItemStack(Items.DIAMOND,2)); p.setHealth(10.0F);} broadcast(ctx,"Большая ставка."); })
        ));
    }

    // ---------------- PLASMO VOICE CHAOS ----------------
    private static void registerPlasmoChaos() {
        if (!ModIntegrations.hasPlasmoVoice()) return;

        reg("voice_scream", "Крик судьбы", "Plasmo Voice момент: пора шуметь (или шептать).", ChoiceCategory.COOP, FateMode.ADVENTURE, 0, List.of(
                opt("scream", "Громкий план", "Сила и скорость на 2 минуты. Обсудите криком!", ChoiceRarity.UNCOMMON, ctx -> { addEffectAll(ctx, MobEffects.DAMAGE_BOOST, 20*60*2, 0); addEffectAll(ctx, MobEffects.MOVEMENT_SPEED, 20*60*2, 0); broadcast(ctx,"ГРОМКОЕ РЕШЕНИЕ!"); }),
                opt("whisper", "Тихий план", "Невидимость и ночное зрение на 2 минуты. Шёпотом.", ChoiceRarity.UNCOMMON, ctx -> { addEffectAll(ctx, MobEffects.INVISIBILITY, 20*60*2, 0); addEffectAll(ctx, MobEffects.NIGHT_VISION, 20*60*2, 0); broadcast(ctx,"Тсс... тихая операция."); })
        ));
        reg("voice_meeting", "Собрание", "Голосовое совещание.", ChoiceCategory.COOP, FateMode.CLASSIC, 0, List.of(
                opt("buff", "Мотивация", "Регенерация и сопротивление.", ChoiceRarity.COMMON, ctx -> { addEffectAll(ctx, MobEffects.REGENERATION, 20*60, 0); addEffectAll(ctx, MobEffects.DAMAGE_RESISTANCE, 20*60*2, 0); broadcast(ctx,"Совещание прошло успешно."); }),
                opt("chaos", "Спор", "Случайный эффект каждому (весело).", ChoiceRarity.RARE, ctx -> {
                    for (ServerPlayer p : ctx.players()) {
                        int r = ctx.random().nextInt(4);
                        switch (r) {
                            case 0 -> p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 20*60*2, 1));
                            case 1 -> p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 20*60*2, 0));
                            case 2 -> p.addEffect(new MobEffectInstance(MobEffects.JUMP, 20*60*2, 2));
                            default -> p.addEffect(new MobEffectInstance(MobEffects.GLOWING, 20*60*2, 0));
                        }
                    }
                    broadcast(ctx,"Спор закончился хаосом. Классика.");
                })
        ));
    }

    // ---------------- FUNNY / ABSURD CHAOS ----------------
    private static void registerFunnyChaos() {
        reg("fun_chicken_rain", "Куриный дождь", "Это именно то, о чём ты подумал.", ChoiceCategory.EVENT, FateMode.ADVENTURE, 0, List.of(
                opt("more_chickens", "Ещё больше кур", "Спаунит ОЧЕНЬ много кур.", ChoiceRarity.UNCOMMON, ctx -> { spawn(ctx, EntityType.CHICKEN, 12); broadcast(ctx,"КУРИНЫЙ ШТОРМ!!!"); }),
                opt("eggs", "Яйца", "Выдать яйца и перья.", ChoiceRarity.COMMON, ctx -> { giveAll(ctx, new ItemStack(Items.EGG, 16), new ItemStack(Items.FEATHER, 32)); broadcast(ctx,"Яичный бизнес."); })
        ));

        reg("fun_cow_queen", "Королевство коров", "Муу.", ChoiceCategory.EVENT, FateMode.CHAOS, 0, List.of(
                opt("cows", "Коровы", "Спаунит коров + седло.", ChoiceRarity.COMMON, ctx -> { spawn(ctx, EntityType.COW, 8); giveAll(ctx, new ItemStack(Items.SADDLE, 1)); broadcast(ctx,"КОРОВЬЕ КОРОЛЕВСТВО."); }),
                opt("milk", "Молоко", "Вёдра молока всем.", ChoiceRarity.COMMON, ctx -> { giveAll(ctx, new ItemStack(Items.MILK_BUCKET, 1)); broadcast(ctx,"Молочная диета."); })
        ));

        regP("fun_rocket", "В космос", "Почти SpaceX.", ChoiceCategory.EVENT, FateMode.CHAOS, 0, List.of(
                opt("launch", "Запуск", "Подкинуть вверх + slow falling + фейерверки.", ChoiceRarity.RARE, ctx -> { for (ServerPlayer p : ctx.players()) { p.push(0, 2.2, 0); p.hurtMarked = true; p.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 20*30, 0)); } giveAll(ctx, new ItemStack(Items.FIREWORK_ROCKET, 8)); broadcast(ctx,"ПОЕХАЛИ!"); sound(ctx, SoundEvents.FIREWORK_ROCKET_LAUNCH, 1f, 0.8f); }),
                opt("nope", "Я боюсь высоты", "Slow falling и пирог.", ChoiceRarity.COMMON, ctx -> { addEffectAll(ctx, MobEffects.SLOW_FALLING, 20*60, 0); giveAll(ctx, new ItemStack(Items.PUMPKIN_PIE, 4)); broadcast(ctx,"Безопасный выбор. Пирог вкусный."); })
        ));

        regP("fun_disco", "Дискотека", "Светомузыка без музыки.", ChoiceCategory.EVENT, FateMode.ADVENTURE, 0, List.of(
                opt("glow_party", "Светящаяся вечеринка", "Все светятся + скорость + прыжки.", ChoiceRarity.UNCOMMON, ctx -> { addEffectAll(ctx, MobEffects.GLOWING, 20*60*2, 0); addEffectAll(ctx, MobEffects.MOVEMENT_SPEED, 20*60*2, 0); addEffectAll(ctx, MobEffects.JUMP, 20*60*2, 1); broadcast(ctx,"ДИСКОТЕКА!"); }),
                opt("dark_party", "Тёмная вечеринка", "Невидимость + темнота на 10 сек.", ChoiceRarity.RARE, ctx -> { addEffectAll(ctx, MobEffects.INVISIBILITY, 20*60, 0); addEffectAll(ctx, MobEffects.DARKNESS, 20*10, 0); broadcast(ctx,"Тусовка в темноте."); })
        ));

        reg("fun_anvil", "Тяжёлый выбор", "Железо навсегда.", ChoiceCategory.EVENT, FateMode.CHAOS, 0, List.of(
                opt("anvils", "Наковальни", "Выдать наковальни (не роняем на голову, мы не монстры).", ChoiceRarity.UNCOMMON, ctx -> { giveAll(ctx, new ItemStack(Items.ANVIL, 1)); broadcast(ctx,"Наковальня. Просто наковальня."); }),
                opt("feathers", "Перья", "Перья и slow falling.", ChoiceRarity.COMMON, ctx -> { giveAll(ctx, new ItemStack(Items.FEATHER, 64)); addEffectAll(ctx, MobEffects.SLOW_FALLING, 20*60*3, 0); broadcast(ctx,"Лёгкий выбор."); })
        ));

        reg("fun_fish", "Рыбный день", "Рыба решает.", ChoiceCategory.EVENT, FateMode.CLASSIC, 0, List.of(
                opt("fish", "Рыба", "Куча рыбы.", ChoiceRarity.COMMON, ctx -> { giveAll(ctx, new ItemStack(Items.COOKED_SALMON, 8), new ItemStack(Items.COOKED_COD, 8)); broadcast(ctx,"Рыбный праздник."); }),
                opt("puffer", "Фугу", "Иглобрюх + эффект (осторожно).", ChoiceRarity.CURSED, ctx -> { giveAll(ctx, new ItemStack(Items.PUFFERFISH, 1)); addEffectAll(ctx, MobEffects.POISON, 20*5, 0); broadcast(ctx,"Фугу опасна. Но ты сам выбрал."); })
        ));

        reg("fun_berries", "Ягодная судьба", "Сладко или колюче.", ChoiceCategory.EVENT, FateMode.CLASSIC, 0, List.of(
                opt("berries", "Ягоды", "Сладкие ягоды.", ChoiceRarity.COMMON, ctx -> { giveAll(ctx, new ItemStack(Items.SWEET_BERRIES, 32)); broadcast(ctx,"Ягодки!"); }),
                opt("glow_berries", "Светящиеся ягоды", "Светящиеся ягоды + night vision.", ChoiceRarity.COMMON, ctx -> { giveAll(ctx, new ItemStack(Items.GLOW_BERRIES, 32)); addEffectAll(ctx, MobEffects.NIGHT_VISION, 20*60*3, 0); broadcast(ctx,"Светящиеся ягоды!"); })
        ));

        reg("fun_torch", "Факельный культ", "Да будет свет.", ChoiceCategory.EVENT, FateMode.CLASSIC, 0, List.of(
                opt("torches", "Факелы", "64 факела.", ChoiceRarity.COMMON, ctx -> { giveAll(ctx, new ItemStack(Items.TORCH, 64)); broadcast(ctx,"ФАКЕЛЫ!"); }),
                opt("lanterns", "Фонари", "16 фонарей.", ChoiceRarity.COMMON, ctx -> { giveAll(ctx, new ItemStack(Items.LANTERN, 16)); broadcast(ctx,"Эстетично."); })
        ));

        reg("fun_bed", "Сон обязателен", "Судьба хочет, чтобы вы поспали.", ChoiceCategory.EVENT, FateMode.CLASSIC, 0, List.of(
                opt("bed", "Кровать", "Выдать кровать.", ChoiceRarity.COMMON, ctx -> { giveAll(ctx, new ItemStack(Items.RED_BED, 1)); broadcast(ctx,"Спать."); }),
                opt("coffee", "Нет сна", "Скорость + спешка (кофе-вайб).", ChoiceRarity.UNCOMMON, ctx -> { addEffectAll(ctx, MobEffects.MOVEMENT_SPEED, 20*60*3, 0); addEffectAll(ctx, MobEffects.DIG_SPEED, 20*60*3, 0); broadcast(ctx,"Сон отменяется."); })
        ));

        reg("fun_totem", "Второй шанс", "Смерть подождёт.", ChoiceCategory.LEGENDARY, FateMode.ADVENTURE, 15, List.of(
                opt("totem", "Тотем", "Выдать тотем бессмертия.", ChoiceRarity.LEGENDARY, ctx -> { giveAll(ctx, new ItemStack(Items.TOTEM_OF_UNDYING, 1)); broadcast(ctx,"Тотем получен. Живи."); }),
                opt("apples", "Золотые яблоки", "2 золотых яблока.", ChoiceRarity.RARE, ctx -> { giveAll(ctx, new ItemStack(Items.GOLDEN_APPLE, 2)); broadcast(ctx,"Тоже неплохо."); })
        ));

        reg("fun_nether", "Незерский привет", "Горячий подарок.", ChoiceCategory.EVENT, FateMode.ADVENTURE, 10, List.of(
                opt("netherite_scrap", "Незеритовый скрап", "1 скрап.", ChoiceRarity.RARE, ctx -> { giveAll(ctx, new ItemStack(Items.NETHERITE_SCRAP, 1)); broadcast(ctx,"Скрап!"); }),
                opt("quartz", "Кварц", "32 кварца.", ChoiceRarity.COMMON, ctx -> { giveAll(ctx, new ItemStack(Items.QUARTZ, 32)); broadcast(ctx,"Кварц для красоты."); })
        ));

        reg("fun_obsidian", "Тёмные блоки", "Обсидиан всегда пригодится.", ChoiceCategory.EVENT, FateMode.CLASSIC, 0, List.of(
                opt("obsidian", "Обсидиан", "10 обсидиана.", ChoiceRarity.UNCOMMON, ctx -> { giveAll(ctx, new ItemStack(Items.OBSIDIAN, 10)); broadcast(ctx,"Обсидиан в инвентаре."); }),
                opt("crying", "Плачущий обсидиан", "4 плачущих обсидиана.", ChoiceRarity.UNCOMMON, ctx -> { giveAll(ctx, new ItemStack(Items.CRYING_OBSIDIAN, 4)); broadcast(ctx,"Он плачет. Но полезный."); })
        ));

        reg("fun_sponge", "Мокрое дело", "Кто-то пролил воду?", ChoiceCategory.EVENT, FateMode.CLASSIC, 0, List.of(
                opt("sponge", "Губка", "Выдать губку.", ChoiceRarity.UNCOMMON, ctx -> { giveAll(ctx, new ItemStack(Items.SPONGE, 1)); broadcast(ctx,"Губка!"); }),
                opt("bucket", "Ведро воды", "Ведро воды.", ChoiceRarity.COMMON, ctx -> { giveAll(ctx, new ItemStack(Items.WATER_BUCKET, 1)); broadcast(ctx,"Вода — жизнь."); })
        ));

        reg("fun_bell", "Колокол судьбы", "Дзынь!", ChoiceCategory.EVENT, FateMode.CLASSIC, 0, List.of(
                opt("bell", "Колокол", "Выдать колокол и звук.", ChoiceRarity.COMMON, ctx -> { giveAll(ctx, new ItemStack(Items.BELL, 1)); sound(ctx, SoundEvents.BELL_BLOCK, 1f, 1f); broadcast(ctx,"ДЗЫНЬ!"); }),
                opt("note", "Нотный блок", "Нотный блок + редстоун.", ChoiceRarity.COMMON, ctx -> { giveAll(ctx, new ItemStack(Items.NOTE_BLOCK, 1), new ItemStack(Items.REDSTONE, 8)); broadcast(ctx,"Музыкальный выбор."); })
        ));

        regP("fun_turtle", "Черепаший путь", "Медленно, но верно.", ChoiceCategory.EVENT, FateMode.CLASSIC, 0, List.of(
                opt("turtle", "Черепашья сила", "Сопротивление II и медлительность на 2 минуты.", ChoiceRarity.UNCOMMON, ctx -> { addEffectAll(ctx, MobEffects.DAMAGE_RESISTANCE, 20*60*2, 1); addEffectAll(ctx, MobEffects.MOVEMENT_SLOWDOWN, 20*60*2, 0); broadcast(ctx,"Черепашья мощь."); }),
                opt("rabbit", "Кроличья сила", "Прыжок и скорость.", ChoiceRarity.UNCOMMON, ctx -> { addEffectAll(ctx, MobEffects.JUMP, 20*60*2, 1); addEffectAll(ctx, MobEffects.MOVEMENT_SPEED, 20*60*2, 1); broadcast(ctx,"Прыг-скок!"); })
        ));

        reg("fun_random_mob_pet", "Питомец судьбы", "Друг или проблема.", ChoiceCategory.EVENT, FateMode.ADVENTURE, 0, List.of(
                opt("parrot", "Попугай", "Спаунит попугая + семена.", ChoiceRarity.COMMON, ctx -> { spawnAny(ctx, EntityType.PARROT, 1); giveAll(ctx, new ItemStack(Items.WHEAT_SEEDS, 16)); broadcast(ctx,"Попугай в команде."); }),
                opt("fox", "Лиса", "Спаунит лису + сладкие ягоды.", ChoiceRarity.COMMON, ctx -> { spawnAny(ctx, EntityType.FOX, 1); giveAll(ctx, new ItemStack(Items.SWEET_BERRIES, 16)); broadcast(ctx,"Лиса появилась."); })
        ));

        reg("fun_goat", "Козий хаос", "Меее.", ChoiceCategory.EVENT, FateMode.ADVENTURE, 0, List.of(
                opt("goat", "Коза", "Спаунит козу.", ChoiceRarity.UNCOMMON, ctx -> { spawnAny(ctx, EntityType.GOAT, 1); broadcast(ctx,"Коза на месте. Держитесь."); }),
                opt("milk", "Козье молоко", "Молоко и хлеб.", ChoiceRarity.COMMON, ctx -> { giveAll(ctx, new ItemStack(Items.MILK_BUCKET, 1), new ItemStack(Items.BREAD, 8)); broadcast(ctx,"Сельская идиллия."); })
        ));

        reg("fun_villager", "Сделка", "Жители всегда рядом.", ChoiceCategory.EVENT, FateMode.ADVENTURE, 0, List.of(
                opt("emeralds", "Изумруды", "Выдать 8 изумрудов.", ChoiceRarity.UNCOMMON, ctx -> { giveAll(ctx, new ItemStack(Items.EMERALD, 8)); broadcast(ctx,"Изумруды!"); }),
                opt("villager_noise", "Житель (вайб)", "Спавнить жителя и дать хлеб.", ChoiceRarity.COMMON, ctx -> { spawnAny(ctx, EntityType.VILLAGER, 1); giveAll(ctx, new ItemStack(Items.BREAD, 6)); broadcast(ctx,"Хрмм!"); })
        ));

        reg("fun_boat", "Лодочная жизнь", "Вода не нужна (но желательна).", ChoiceCategory.EVENT, FateMode.CLASSIC, 0, List.of(
                opt("boat", "Лодка", "Выдать лодку.", ChoiceRarity.COMMON, ctx -> { giveAll(ctx, new ItemStack(Items.OAK_BOAT, 1)); broadcast(ctx,"Лодка готова."); }),
                opt("chest_boat", "Лодка с сундуком", "Выдать лодку с сундуком.", ChoiceRarity.UNCOMMON, ctx -> { giveAll(ctx, new ItemStack(Items.OAK_CHEST_BOAT, 1)); broadcast(ctx,"Плавучий склад."); })
        ));

        reg("fun_ender_eye", "Глаз судьбы", "Смотрит в душу.", ChoiceCategory.EVENT, FateMode.ADVENTURE, 10, List.of(
                opt("ender_eye", "Глаз эндера", "2 глаза эндера.", ChoiceRarity.UNCOMMON, ctx -> { giveAll(ctx, new ItemStack(Items.ENDER_EYE, 2)); broadcast(ctx,"Глаза смотрят в Энд."); }),
                opt("compass", "Компас", "Компас и карта-вайб (бумага).", ChoiceRarity.COMMON, ctx -> { giveAll(ctx, new ItemStack(Items.COMPASS, 1), new ItemStack(Items.PAPER, 8)); broadcast(ctx,"Не заблудись."); })
        ));
    }

    // ---------------- MORE FUN / MORE CHAOS (to reach 150+) ----------------
    private static void registerUltimateChaos() {
        // Extra mob events
        reg("mob_horses", "Табун", "Лошадиная сила.", ChoiceCategory.EVENT, FateMode.CLASSIC, 0, List.of(
                opt("horses", "Лошади", "Спаунит 2 лошадей + седло.", ChoiceRarity.UNCOMMON, ctx -> { spawnAny(ctx, EntityType.HORSE, 2); giveAll(ctx, new ItemStack(Items.SADDLE, 1)); broadcast(ctx,"Табун прибыл!"); }),
                opt("donkey", "Осёл", "Спаунит осла + сундук.", ChoiceRarity.UNCOMMON, ctx -> { spawnAny(ctx, EntityType.DONKEY, 1); giveAll(ctx, new ItemStack(Items.CHEST, 1)); broadcast(ctx,"Осёл грузовой."); })
        ));
        reg("mob_pandas", "Панды", "Мимими.", ChoiceCategory.EVENT, FateMode.CLASSIC, 0, List.of(
                opt("pandas", "Панды", "Спаунит панд.", ChoiceRarity.COMMON, ctx -> { spawnAny(ctx, EntityType.PANDA, 2); broadcast(ctx,"Панды!"); }),
                opt("bamboo", "Бамбук", "Бамбук и торт.", ChoiceRarity.COMMON, ctx -> { giveAll(ctx, new ItemStack(Items.BAMBOO, 32), new ItemStack(Items.CAKE, 1)); broadcast(ctx,"Бамбук и торт."); })
        ));
        reg("mob_rabbits", "Кролики", "Прыг-прыг.", ChoiceCategory.EVENT, FateMode.CLASSIC, 0, List.of(
                opt("rabbits", "Кролики", "Спаунит кроликов.", ChoiceRarity.COMMON, ctx -> { spawn(ctx, EntityType.RABBIT, 5); broadcast(ctx,"Кроличья армия!"); }),
                opt("rabbit_foot", "Кроличья лапка", "Кроличьи лапки + удача.", ChoiceRarity.UNCOMMON, ctx -> { giveAll(ctx, new ItemStack(Items.RABBIT_FOOT, 2)); addEffectAll(ctx, MobEffects.LUCK, 20*60*5, 0); broadcast(ctx,"Удача на вашей стороне."); })
        ));
        reg("mob_frogs", "Лягушки", "Ква.", ChoiceCategory.EVENT, FateMode.CLASSIC, 0, List.of(
                opt("frogs", "Лягушки", "Спаунит лягушек.", ChoiceRarity.COMMON, ctx -> { spawnAny(ctx, EntityType.FROG, 3); broadcast(ctx,"Ква-ква!"); }),
                opt("slimeball", "Слизь", "Слизь в подарок.", ChoiceRarity.COMMON, ctx -> { giveAll(ctx, new ItemStack(Items.SLIME_BALL, 8)); broadcast(ctx,"Слизисто."); })
        ));
        reg("mob_llama", "Лама-драма", "Плевки судьбы.", ChoiceCategory.EVENT, FateMode.ADVENTURE, 0, List.of(
                opt("llama", "Лама", "Спаунит ламу.", ChoiceRarity.UNCOMMON, ctx -> { spawnAny(ctx, EntityType.LLAMA, 2); broadcast(ctx,"Лама прибыла."); }),
                opt("carpet", "Ковёр", "Ковёр и сундук.", ChoiceRarity.COMMON, ctx -> { giveAll(ctx, new ItemStack(Items.WHITE_CARPET, 8), new ItemStack(Items.CHEST, 1)); broadcast(ctx,"Декор важен."); })
        ));
        reg("mob_silverfish", "Каменная зараза", "Ой.", ChoiceCategory.EVENT, FateMode.CHAOS, 0, List.of(
                opt("silverfish", "Чешуйницы", "Спаунит чешуйниц.", ChoiceRarity.CURSED, ctx -> { spawn(ctx, EntityType.SILVERFISH, 6); broadcast(ctx,"ОНИ ВЕЗДЕ!"); }),
                opt("stone", "Камень", "Камень и кирка вместо чешуйниц.", ChoiceRarity.COMMON, ctx -> { giveAll(ctx, new ItemStack(Items.STONE, 64), new ItemStack(Items.IRON_PICKAXE, 1)); broadcast(ctx,"Каменный запас."); })
        ));
        reg("mob_guardian", "Морская угроза", "Бульк.", ChoiceCategory.EVENT, FateMode.CHAOS, 10, List.of(
                opt("guardian", "Страж", "Спаунит стража (опасно на суше/в воде).", ChoiceRarity.RARE, ctx -> { spawn(ctx, EntityType.GUARDIAN, 1); broadcast(ctx,"Страж наблюдает."); }),
                opt("prismarine", "Призмарин", "Призмарин и морская еда.", ChoiceRarity.UNCOMMON, ctx -> { giveAll(ctx, new ItemStack(Items.PRISMARINE_SHARD, 16), new ItemStack(Items.COOKED_COD, 8)); broadcast(ctx,"Морской лут."); })
        ));
        reg("mob_evoker_vibe", "Тёмная магия", "Почти рейд.", ChoiceCategory.EVENT, FateMode.CHAOS, 20, List.of(
                opt("vexes", "Вредины (вайб)", "Спаунит вредин через призыв эвокера? Нет, просто vex'ов.", ChoiceRarity.RARE, ctx -> { spawn(ctx, EntityType.VEX, 2); broadcast(ctx,"Вредины!"); }),
                opt("totem_reward", "Награда за смелость", "Тотем и изумруды.", ChoiceRarity.LEGENDARY, ctx -> { giveAll(ctx, new ItemStack(Items.TOTEM_OF_UNDYING, 1), new ItemStack(Items.EMERALD, 8)); broadcast(ctx,"Редкая награда."); })
        ));
        reg("mob_hoglin", "Хоглин-хаос", "Незер на связи.", ChoiceCategory.EVENT, FateMode.CHAOS, 10, List.of(
                opt("hoglin", "Хоглин", "Спаунит хоглина.", ChoiceRarity.RARE, ctx -> { spawn(ctx, EntityType.HOGLIN, 1); broadcast(ctx,"Хоглин вырвался!"); }),
                opt("pork", "Свинина", "Свинина и золото.", ChoiceRarity.COMMON, ctx -> { giveAll(ctx, new ItemStack(Items.COOKED_PORKCHOP, 16), new ItemStack(Items.GOLD_INGOT, 4)); broadcast(ctx,"Вкусно и безопасно."); })
        ));
        reg("mob_blaze_party", "Пламенная вечеринка", "Жарко.", ChoiceCategory.EVENT, FateMode.CHAOS, 10, List.of(
                opt("blaze", "Блейзы", "Спаунит блейзов.", ChoiceRarity.RARE, ctx -> { spawn(ctx, EntityType.BLAZE, 2); broadcast(ctx,"Пламя!"); }),
                opt("fire_res", "Огнестойкость", "Огнестойкость + огненный порошок.", ChoiceRarity.UNCOMMON, ctx -> { addEffectAll(ctx, MobEffects.FIRE_RESISTANCE, 20*60*5, 0); giveAll(ctx, new ItemStack(Items.BLAZE_POWDER, 4)); broadcast(ctx,"Теперь жарко не страшно."); })
        ));

        // More time/physics fun
        reg("time_random", "Случайное время", "Рулетка времени.", ChoiceCategory.WORLD_RULE, FateMode.CHAOS, 0, List.of(
                opt("random_time", "Случайное время", "Установить случайное время суток.", ChoiceRarity.UNCOMMON, ctx -> { long t = ctx.random().nextInt(24000); ctx.level().setDayTime(t); broadcast(ctx,"Время стало: " + t); }),
                opt("random_weather", "Случайная погода", "Случайно дождь/ясно/гроза.", ChoiceRarity.UNCOMMON, ctx -> { int r = ctx.random().nextInt(3); if (r==0) { ctx.level().setWeatherParameters(20*60*10,0,false,false); broadcast(ctx,"Ясно!"); } else if (r==1) { ctx.level().setWeatherParameters(0,20*60*5,true,false); broadcast(ctx,"Дождь!"); } else { ctx.level().setWeatherParameters(0,20*60*4,true,true); broadcast(ctx,"Гроза!"); } })
        ));

        // More player chaos
        regP("player_launch_random", "Рандомный пинок", "Куда-то полетишь.", ChoiceCategory.EVENT, FateMode.CHAOS, 0, List.of(
                opt("up", "Вверх", "Подбросить вверх.", ChoiceRarity.UNCOMMON, ctx -> { for (ServerPlayer p:ctx.players()){ p.push(0,1.6,0); p.hurtMarked=true; p.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 20*15,0)); } broadcast(ctx,"Вверх!"); }),
                opt("side", "Вбок", "Толкнуть случайно вбок.", ChoiceRarity.UNCOMMON, ctx -> { for (ServerPlayer p:ctx.players()){ double dx=(ctx.random().nextDouble()-0.5)*3; double dz=(ctx.random().nextDouble()-0.5)*3; p.push(dx,0.6,dz); p.hurtMarked=true; } broadcast(ctx,"Вжух!"); })
        ));

        regP("player_swap_inventory_vibe", "Хлам или сокровище", "Решай.", ChoiceCategory.EVENT, FateMode.CHAOS, 0, List.of(
                opt("trash", "Хлам", "Дать странный мусор.", ChoiceRarity.COMMON, ctx -> { giveAll(ctx, new ItemStack(Items.DIRT, 32), new ItemStack(Items.COBBLESTONE, 32), new ItemStack(Items.STICK, 16)); broadcast(ctx,"Полезно? Нет. Смешно? Да."); }),
                opt("treasure", "Сокровище", "Дать редкий набор.", ChoiceRarity.RARE, ctx -> { giveAll(ctx, new ItemStack(Items.DIAMOND, 1), new ItemStack(Items.GOLDEN_APPLE, 1), new ItemStack(Items.EMERALD, 6)); broadcast(ctx,"Сокровище!"); })
        ));

        regP("player_glow_name", "Светись!", "Вас видно издалека.", ChoiceCategory.EVENT, FateMode.ADVENTURE, 0, List.of(
                opt("glow_on", "Светиться", "Glowing на 5 минут.", ChoiceRarity.COMMON, ctx -> { addEffectAll(ctx, MobEffects.GLOWING, 20*60*5, 0); broadcast(ctx,"Все светятся."); }),
                opt("glow_off", "Снять свечение", "Убрать glowing и дать невидимость на 30 сек.", ChoiceRarity.UNCOMMON, ctx -> { for (ServerPlayer p:ctx.players()) p.removeEffect(MobEffects.GLOWING); addEffectAll(ctx, MobEffects.INVISIBILITY, 20*30, 0); broadcast(ctx,"Теперь не светитесь."); })
        ));

        reg("world_random_gamerule", "Рулетка правил", "Что изменится на этот раз?", ChoiceCategory.WORLD_RULE, FateMode.CHAOS, 0, List.of(
                opt("announce_on", "announceAdvancements ON", "Включить объявления достижений.", ChoiceRarity.COMMON, ctx -> { ctx.level().getGameRules().getRule(GameRules.RULE_ANNOUNCE_ADVANCEMENTS).set(true, ctx.server()); broadcast(ctx,"Ачивки снова в чате."); }),
                opt("announce_off", "announceAdvancements OFF", "Выключить объявления достижений.", ChoiceRarity.COMMON, ctx -> { ctx.level().getGameRules().getRule(GameRules.RULE_ANNOUNCE_ADVANCEMENTS).set(false, ctx.server()); broadcast(ctx,"Ачивки теперь секрет."); })
        ));

        // Cursed/blessed
        regP("cursed_or_blessed_1", "Проклятие или благословение", "Классическая рулетка.", ChoiceCategory.BUFF_DEBUFF, FateMode.ADVENTURE, 0, List.of(
                opt("blessing", "Благословение", "Реген + сопротивление + насыщение.", ChoiceRarity.RARE, ctx -> { addEffectAll(ctx, MobEffects.REGENERATION, 20*45, 0); addEffectAll(ctx, MobEffects.DAMAGE_RESISTANCE, 20*60*3, 0); for (ServerPlayer p:ctx.players()){ p.getFoodData().setFoodLevel(20); p.getFoodData().setSaturation(8f);} broadcast(ctx,"Благословение!"); }),
                opt("curse", "Проклятие", "Слабость + медлительность, но 3 алмаза.", ChoiceRarity.CURSED, ctx -> { addEffectAll(ctx, MobEffects.WEAKNESS, 20*60*2, 0); addEffectAll(ctx, MobEffects.MOVEMENT_SLOWDOWN, 20*60*2, 0); giveAll(ctx, new ItemStack(Items.DIAMOND, 3)); broadcast(ctx,"Проклятие... но алмазы блестят."); })
        ));
        regP("cursed_or_blessed_2", "Судьба смеётся", "Ещё одна рулетка.", ChoiceCategory.BUFF_DEBUFF, FateMode.CHAOS, 0, List.of(
                opt("double_hp_vibe", "Супер-живучесть", "Поглощение IV на 2 минуты.", ChoiceRarity.RARE, ctx -> { addEffectAll(ctx, MobEffects.ABSORPTION, 20*60*2, 3); broadcast(ctx,"Вы стали очень живучими."); }),
                opt("glass", "Стекло", "Сила II, но 2 сердца.", ChoiceRarity.CURSED, ctx -> { addEffectAll(ctx, MobEffects.DAMAGE_BOOST, 20*60*2, 1); for (ServerPlayer p:ctx.players()) p.setHealth(4.0F); broadcast(ctx,"Стеклянная пушка."); })
        ));

        // More TACZ fun if present
        if (ModIntegrations.hasTacz()) {
            reg("tacz_random_fun", "Случайная пушка TACZ", "Судьба выбирает оружие.", ChoiceCategory.EVENT, FateMode.ADVENTURE, 0, List.of(
                    opt("vector", "Vector .45", "Vector + .45 ACP.", ChoiceRarity.RARE, ctx -> { for (ServerPlayer p:ctx.players()){ ModIntegrations.giveTaczGun(p,"tacz:vector45"); ModIntegrations.giveTaczAmmo(p,"tacz:45acp",60);} broadcast(ctx,"Vector!"); }),
                    opt("p320", "P320", "P320 + .45 ACP.", ChoiceRarity.UNCOMMON, ctx -> { for (ServerPlayer p:ctx.players()){ ModIntegrations.giveTaczGun(p,"tacz:p320"); ModIntegrations.giveTaczAmmo(p,"tacz:45acp",40);} broadcast(ctx,"P320!"); })
            ));
            reg("tacz_shotgun_fun", "Дробовики", "Громко и близко.", ChoiceCategory.EVENT, FateMode.ADVENTURE, 0, List.of(
                    opt("aa12", "AA12", "AA12 + 12g.", ChoiceRarity.LEGENDARY, ctx -> { for (ServerPlayer p:ctx.players()){ ModIntegrations.giveTaczGun(p,"tacz:aa12"); ModIntegrations.giveTaczAmmo(p,"tacz:12g",40);} broadcast(ctx,"AA12!!!"); }),
                    opt("m870", "M870", "M870 + 12g.", ChoiceRarity.RARE, ctx -> { for (ServerPlayer p:ctx.players()){ ModIntegrations.giveTaczGun(p,"tacz:m870"); ModIntegrations.giveTaczAmmo(p,"tacz:12g",30);} broadcast(ctx,"M870 на месте."); })
            ));
            reg("tacz_marksman", "Марксман", "Точно в цель.", ChoiceCategory.EVENT, FateMode.ADVENTURE, 10, List.of(
                    opt("m14", "M14", "M14 + .308.", ChoiceRarity.RARE, ctx -> { for (ServerPlayer p:ctx.players()){ ModIntegrations.giveTaczGun(p,"tacz:mk14"); ModIntegrations.giveTaczAmmo(p,"tacz:308",40);} broadcast(ctx,"MK14!"); }),
                    opt("sks", "SKS Tactical", "SKS + 7.62x39.", ChoiceRarity.UNCOMMON, ctx -> { for (ServerPlayer p:ctx.players()){ ModIntegrations.giveTaczGun(p,"tacz:sks_tactical"); ModIntegrations.giveTaczAmmo(p,"tacz:762x39",50);} broadcast(ctx,"SKS Tactical!"); })
            ));
        }

        // More funny chaos
        reg("fun_headless_vibe", "Потеря головы", "Не буквально.", ChoiceCategory.EVENT, FateMode.CHAOS, 0, List.of(
                opt("pumpkin_head", "Тыква", "Выдать резную тыкву.", ChoiceRarity.COMMON, ctx -> { giveAll(ctx, new ItemStack(Items.CARVED_PUMPKIN, 1)); broadcast(ctx,"Стильная тыква."); }),
                opt("helmet", "Шлем", "Выдать железный шлем.", ChoiceRarity.COMMON, ctx -> { giveAll(ctx, new ItemStack(Items.IRON_HELMET, 1)); broadcast(ctx,"Безопасность прежде всего."); })
        ));
        regP("fun_levitate_party", "Вечеринка в воздухе", "Все вверх.", ChoiceCategory.EVENT, FateMode.CHAOS, 0, List.of(
                opt("lev", "Левитация всем", "Левитация 8 сек + slow falling.", ChoiceRarity.RARE, ctx -> { addEffectAll(ctx, MobEffects.LEVITATION, 20*8, 0); addEffectAll(ctx, MobEffects.SLOW_FALLING, 20*30, 0); broadcast(ctx,"Летим!"); }),
                opt("feather_fall", "Перо", "Только slow falling.", ChoiceRarity.COMMON, ctx -> { addEffectAll(ctx, MobEffects.SLOW_FALLING, 20*60*4, 0); broadcast(ctx,"Мягкое падение."); })
        ));
        reg("fun_explosive_personality", "Взрывной характер", "Не буквально (почти).", ChoiceCategory.EVENT, FateMode.CHAOS, 0, List.of(
                opt("tnt", "TNT", "Дать TNT и огниво.", ChoiceRarity.RARE, ctx -> { giveAll(ctx, new ItemStack(Items.TNT, 4), new ItemStack(Items.FLINT_AND_STEEL, 1)); broadcast(ctx,"Аккуратно."); }),
                opt("firework", "Фейерверки", "Фейерверки.", ChoiceRarity.COMMON, ctx -> { giveAll(ctx, new ItemStack(Items.FIREWORK_ROCKET, 32)); broadcast(ctx,"Праздник!"); })
        ));
        reg("fun_books", "Учёные судьбы", "Знания.", ChoiceCategory.EVENT, FateMode.CLASSIC, 0, List.of(
                opt("books", "Книги", "Книжные полки и книги.", ChoiceRarity.COMMON, ctx -> { giveAll(ctx, new ItemStack(Items.BOOKSHELF, 4), new ItemStack(Items.BOOK, 8)); broadcast(ctx,"Книжный клуб."); }),
                opt("enchant_table", "Стол зачарований", "Выдать стол зачарований.", ChoiceRarity.RARE, ctx -> { giveAll(ctx, new ItemStack(Items.ENCHANTING_TABLE, 1), new ItemStack(Items.LAPIS_LAZULI, 16)); broadcast(ctx,"Зачаровываем!"); })
        ));
        regP("fun_sugar_rush", "Сахарная лихорадка", "Слишком много сахара.", ChoiceCategory.EVENT, FateMode.CHAOS, 0, List.of(
                opt("sugar", "Сахар", "Скорость III на 45 секунд, потом медлительность 10 секунд.", ChoiceRarity.UNCOMMON, ctx -> { addEffectAll(ctx, MobEffects.MOVEMENT_SPEED, 20*45, 2); broadcast(ctx,"САХАРНАЯ АТАКА!"); }),
                opt("cake", "Торт", "Просто торт.", ChoiceRarity.COMMON, ctx -> { giveAll(ctx, new ItemStack(Items.CAKE, 2)); broadcast(ctx,"Торт решает."); })
        ));
        reg("fun_slime_jump", "Слизнепрыжок", "Прыгучий хаос.", ChoiceCategory.EVENT, FateMode.CHAOS, 0, List.of(
                opt("slime_block", "Слизневые блоки", "16 блоков слизи.", ChoiceRarity.UNCOMMON, ctx -> { giveAll(ctx, new ItemStack(Items.SLIME_BLOCK, 16)); broadcast(ctx,"Прыгай!"); }),
                opt("honey_block", "Медовые блоки", "16 медовых блоков.", ChoiceRarity.UNCOMMON, ctx -> { giveAll(ctx, new ItemStack(Items.HONEY_BLOCK, 16)); broadcast(ctx,"Липко, но полезно."); })
        ));
        regP("fun_random_teleport_small", "Микро-телепорт", "Чуть-чуть.", ChoiceCategory.EVENT, FateMode.ADVENTURE, 0, List.of(
                opt("tp5", "5 блоков", "Телепорт на 5-10 блоков.", ChoiceRarity.COMMON, ctx -> { for (ServerPlayer p:ctx.players()){ BlockPos pos=randomNearby(ctx.level(), p.blockPosition(), 8); p.teleportTo(ctx.level(), pos.getX()+0.5,pos.getY(),pos.getZ()+0.5,p.getYRot(),p.getXRot()); } broadcast(ctx,"Прыг!"); }),
                opt("tp50", "50 блоков", "Телепорт на ~50 блоков.", ChoiceRarity.UNCOMMON, ctx -> { for (ServerPlayer p:ctx.players()){ BlockPos pos=randomNearby(ctx.level(), p.blockPosition(), 50); p.teleportTo(ctx.level(), pos.getX()+0.5,pos.getY(),pos.getZ()+0.5,p.getYRot(),p.getXRot()); } broadcast(ctx,"Большой прыжок."); })
        ));
        reg("fun_silence_or_noise", "Тишина или шум", "Звуковой выбор.", ChoiceCategory.EVENT, FateMode.CLASSIC, 0, List.of(
                opt("bell", "Колокола", "Звук колокола и колокол.", ChoiceRarity.COMMON, ctx -> { sound(ctx, SoundEvents.BELL_BLOCK, 1f, 1f); giveAll(ctx, new ItemStack(Items.BELL, 1)); broadcast(ctx,"ДИНЬ!"); }),
                opt("goat_horn", "Козий рог", "Выдать козий рог.", ChoiceRarity.UNCOMMON, ctx -> { giveAll(ctx, new ItemStack(Items.GOAT_HORN, 1)); broadcast(ctx,"Труби!"); })
        ));

        // More "everything changes" chaos
        reg("chaos_everything_1", "Судьба: ПЕРЕМЕШКА", "Всё меняется сразу.", ChoiceCategory.LEGENDARY, FateMode.CHAOS, 0, List.of(
                opt("mix1", "Перемешка A", "Ночь + гроза + скорость + сила.", ChoiceRarity.LEGENDARY, ctx -> { ctx.level().setDayTime(18000); ctx.level().setWeatherParameters(0,20*60*3,true,true); addEffectAll(ctx, MobEffects.MOVEMENT_SPEED,20*60*3,1); addEffectAll(ctx, MobEffects.DAMAGE_BOOST,20*60*3,0); broadcast(ctx,"ПЕРЕМЕШКА!"); }),
                opt("mix2", "Перемешка B", "День + ясность + прыжки + спешка.", ChoiceRarity.LEGENDARY, ctx -> { ctx.level().setDayTime(6000); ctx.level().setWeatherParameters(20*60*10,0,false,false); addEffectAll(ctx, MobEffects.JUMP,20*60*3,3); addEffectAll(ctx, MobEffects.DIG_SPEED,20*60*3,1); broadcast(ctx,"ПЕРЕМЕШКА!"); })
        ));
        reg("chaos_everything_2", "Судьба: ТОТАЛЬНЫЙ ХАОС", "Безумие.", ChoiceCategory.LEGENDARY, FateMode.CHAOS, 0, List.of(
                opt("total1", "Хаос-сет 1", "Случайное время + мобы + баффы.", ChoiceRarity.LEGENDARY, ctx -> { ctx.level().setDayTime(ctx.random().nextInt(24000)); spawn(ctx, EntityType.ZOMBIE,2); spawn(ctx, EntityType.CREEPER,1); addEffectAll(ctx, MobEffects.DAMAGE_RESISTANCE,20*60*2,0); addEffectAll(ctx, MobEffects.MOVEMENT_SPEED,20*60*2,0); broadcast(ctx,"ТОТАЛЬНЫЙ ХАОС!"); }),
                opt("total2", "Хаос-сет 2", "Гроза + левитация + лут.", ChoiceRarity.LEGENDARY, ctx -> { ctx.level().setWeatherParameters(0,20*60*2,true,true); addEffectAll(ctx, MobEffects.LEVITATION,20*8,0); addEffectAll(ctx, MobEffects.SLOW_FALLING,20*30,0); giveAll(ctx, new ItemStack(Items.GOLDEN_APPLE,1), new ItemStack(Items.ENDER_PEARL,4)); broadcast(ctx,"ХАОС-СЕТ 2!"); })
        ));
    }

    // ---------------- PROCEDURAL CHAOS (bulk variety) ----------------
    private static void registerProceduralChaos() {
        // 1) Random effect roulette events (30)
        net.minecraft.world.effect.MobEffect[] good = new net.minecraft.world.effect.MobEffect[]{
                MobEffects.MOVEMENT_SPEED, MobEffects.DIG_SPEED, MobEffects.DAMAGE_BOOST, MobEffects.JUMP,
                MobEffects.REGENERATION, MobEffects.DAMAGE_RESISTANCE, MobEffects.FIRE_RESISTANCE, MobEffects.WATER_BREATHING,
                MobEffects.NIGHT_VISION, MobEffects.LUCK, MobEffects.HERO_OF_THE_VILLAGE, MobEffects.SLOW_FALLING,
                MobEffects.ABSORPTION, MobEffects.SATURATION
        };
        net.minecraft.world.effect.MobEffect[] bad = new net.minecraft.world.effect.MobEffect[]{
                MobEffects.MOVEMENT_SLOWDOWN, MobEffects.DIG_SLOWDOWN, MobEffects.WEAKNESS, MobEffects.POISON,
                MobEffects.HUNGER, MobEffects.GLOWING, MobEffects.UNLUCK, MobEffects.DARKNESS, MobEffects.LEVITATION
        };
        String[] goodNames = {"Скорость","Спешка","Сила","Прыжок","Реген","Сопротивление","Огнестойкость","Дыхание","Ночное зрение","Удача","Герой деревни","Пёрышко","Поглощение","Сытость"};
        String[] badNames  = {"Медлительность","Усталость","Слабость","Яд","Голод","Свечение","Неудача","Тьма","Левитация"};

        for (int i = 0; i < 30; i++) {
            final int gi = i % good.length;
            final int bi = i % bad.length;
            final int secondsGood = 60 + (i % 5) * 30;
            final int secondsBad = 20 + (i % 4) * 15;
            final int amp = (i % 3);
            String id = "roulette_" + i;
            reg(id, "Рулетка эффектов #" + (i + 1), "Хорошее или плохое? Выбор за тобой.", ChoiceCategory.BUFF_DEBUFF,
                    (i % 3 == 0) ? FateMode.CHAOS : FateMode.ADVENTURE, 0, List.of(
                            opt("good_" + i, goodNames[gi], "Даёт " + goodNames[gi] + " на " + secondsGood + " сек.", ChoiceRarity.UNCOMMON, ctx -> {
                                addEffectAll(ctx, good[gi], 20 * secondsGood, amp);
                                broadcast(ctx, "Бафф: " + goodNames[gi] + "!");
                            }),
                            opt("bad_" + i, badNames[bi] + " + награда", badNames[bi] + " на " + secondsBad + " сек, но +1 алмаз.", ChoiceRarity.CURSED, ctx -> {
                                addEffectAll(ctx, bad[bi], 20 * secondsBad, Math.min(1, amp));
                                giveAll(ctx, new ItemStack(Items.DIAMOND, 1));
                                broadcast(ctx, "Дебафф: " + badNames[bi] + " (зато алмаз).");
                            })
                    ));
        }

        // 2) Random loot crates (20)
        ItemStack[][] lootA = new ItemStack[][]{
                {new ItemStack(Items.IRON_INGOT, 12)}, {new ItemStack(Items.GOLD_INGOT, 10)}, {new ItemStack(Items.DIAMOND, 1)},
                {new ItemStack(Items.EMERALD, 8)}, {new ItemStack(Items.COPPER_INGOT, 24)}, {new ItemStack(Items.COAL, 32)},
                {new ItemStack(Items.REDSTONE, 24)}, {new ItemStack(Items.LAPIS_LAZULI, 16)}, {new ItemStack(Items.ARROW, 64)},
                {new ItemStack(Items.COOKED_BEEF, 16)}, {new ItemStack(Items.BREAD, 20)}, {new ItemStack(Items.GOLDEN_CARROT, 6)},
                {new ItemStack(Items.ENDER_PEARL, 3)}, {new ItemStack(Items.EXPERIENCE_BOTTLE, 12)}, {new ItemStack(Items.GUNPOWDER, 12)},
                {new ItemStack(Items.STRING, 24)}, {new ItemStack(Items.LEATHER, 12)}, {new ItemStack(Items.OAK_LOG, 32)},
                {new ItemStack(Items.TORCH, 64)}, {new ItemStack(Items.OBSIDIAN, 8)}
        };
        ItemStack[][] lootB = new ItemStack[][]{
                {new ItemStack(Items.CAKE, 1)}, {new ItemStack(Items.COOKIE, 32)}, {new ItemStack(Items.MELON_SLICE, 16)},
                {new ItemStack(Items.PUMPKIN_PIE, 6)}, {new ItemStack(Items.APPLE, 8)}, {new ItemStack(Items.CARROT, 16)},
                {new ItemStack(Items.BAKED_POTATO, 16)}, {new ItemStack(Items.MUSHROOM_STEW, 2)}, {new ItemStack(Items.HONEY_BOTTLE, 3)},
                {new ItemStack(Items.MILK_BUCKET, 1)}, {new ItemStack(Items.EGG, 16)}, {new ItemStack(Items.SWEET_BERRIES, 24)},
                {new ItemStack(Items.GLOW_BERRIES, 16)}, {new ItemStack(Items.BEETROOT_SOUP, 2)}, {new ItemStack(Items.SUSPICIOUS_STEW, 1)},
                {new ItemStack(Items.DRIED_KELP, 32)}, {new ItemStack(Items.COOKED_CHICKEN, 12)}, {new ItemStack(Items.COOKED_MUTTON, 12)},
                {new ItemStack(Items.COOKED_RABBIT, 8)}, {new ItemStack(Items.SALMON_BUCKET, 1)}
        };
        String[] lootANames = {"железо","золото","алмаз","изумруды","медь","уголь","редстоун","лазурит","стрелы","стейки","хлеб","золотая морковь","жемчуг","опыт","порох","нить","кожа","брёвна","факелы","обсидиан"};
        String[] lootBNames = {"торт","печеньки","арбуз","тыквенный пирог","яблоки","морковь","картошка","грибной суп","мёд","молоко","яйца","ягоды","светящиеся ягоды","свекольный суп","подозрительный суп","сушёная ламинария","курица","баранина","кролик","лосось в ведре"};
        for (int i = 0; i < 20; i++) {
            final int idx = i;
            regP("loot_crate_" + i, "Ящик судьбы #" + (i + 1), "Два подарка — один выбор.", ChoiceCategory.EVENT, FateMode.CLASSIC, 0, List.of(
                    opt("crate_a_" + i, "Ресурс: " + lootANames[idx], "Выдать: " + lootANames[idx] + ".", ChoiceRarity.COMMON, ctx -> { giveAll(ctx, lootA[idx]); broadcast(ctx, "Подарок: " + lootANames[idx] + "!"); }),
                    opt("crate_b_" + i, "Еда/вкус: " + lootBNames[idx], "Выдать: " + lootBNames[idx] + ".", ChoiceRarity.COMMON, ctx -> { giveAll(ctx, lootB[idx]); broadcast(ctx, "Подарок: " + lootBNames[idx] + "!"); })
            ));
        }

        // 3) Random mob encounters (15)
        EntityType<?>[] mobs = new EntityType<?>[]{
                EntityType.ZOMBIE, EntityType.SKELETON, EntityType.SPIDER, EntityType.CREEPER, EntityType.WITCH,
                EntityType.SLIME, EntityType.ENDERMAN, EntityType.PHANTOM, EntityType.PILLAGER, EntityType.DROWNED,
                EntityType.HUSK, EntityType.STRAY, EntityType.CAVE_SPIDER, EntityType.BLAZE, EntityType.MAGMA_CUBE
        };
        String[] mobNames = {"Зомби","Скелеты","Пауки","Криперы","Ведьма","Слизни","Эндермен","Фантомы","Пилладжер","Утопленники","Хаски","Зимогор","Пещерные пауки","Блейз","Магмовые кубы"};
        for (int i = 0; i < mobs.length; i++) {
            final int idx = i;
            reg("mob_wave_" + i, "Волна: " + mobNames[idx], "Случайная встреча.", ChoiceCategory.EVENT, i < 8 ? FateMode.ADVENTURE : FateMode.CHAOS, 0, List.of(
                    opt("fight_" + i, "Принять бой", "Спавнит врагов: " + mobNames[idx] + " + награда.", i < 8 ? ChoiceRarity.UNCOMMON : ChoiceRarity.RARE, ctx -> {
                        spawnAny(ctx, mobs[idx], (idx % 2 == 0) ? 2 : 1);
                        giveAll(ctx, new ItemStack(Items.IRON_INGOT, 4));
                        broadcast(ctx, "Волна: " + mobNames[idx] + "!");
                    }),
                    opt("avoid_" + i, "Избежать", "Не спавнить врагов, но дать меньше награду.", ChoiceRarity.COMMON, ctx -> {
                        giveAll(ctx, new ItemStack(Items.BREAD, 6));
                        addEffectAll(ctx, MobEffects.MOVEMENT_SPEED, 20 * 60, 0);
                        broadcast(ctx, "Конфликт избегнут. " + mobNames[idx] + " подождут.");
                    })
            ));
        }

        // 4) Chaotic teleports/time/weather combos (10)
        for (int i = 0; i < 10; i++) {
            final int idx = i;
            reg("chaos_combo_" + i, "Комбо-хаос #" + (i + 1), "Случайное комбо судьбы.", ChoiceCategory.EVENT, FateMode.CHAOS, 0, List.of(
                    opt("combo_a_" + i, "Комбо A", "Телепорт + бафф.", ChoiceRarity.RARE, ctx -> {
                        for (ServerPlayer p : ctx.players()) {
                            BlockPos pos = randomNearby(ctx.level(), p.blockPosition(), 40 + idx * 5);
                            p.teleportTo(ctx.level(), pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, p.getYRot(), p.getXRot());
                            p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 20 * 120, 1));
                            p.addEffect(new MobEffectInstance(MobEffects.JUMP, 20 * 120, 1));
                        }
                        broadcast(ctx, "Комбо A: телепорт + баффы!");
                    }),
                    opt("combo_b_" + i, "Комбо B", "Время + погода + лут.", ChoiceRarity.RARE, ctx -> {
                        long time = (idx % 2 == 0) ? 18000 : 6000;
                        ctx.level().setDayTime(time);
                        if (idx % 3 == 0) ctx.level().setWeatherParameters(0, 20 * 60 * 4, true, true);
                        else ctx.level().setWeatherParameters(20 * 60 * 8, 0, false, false);
                        giveAll(ctx, new ItemStack(Items.GOLDEN_APPLE, 1), new ItemStack(Items.IRON_INGOT, 8));
                        broadcast(ctx, "Комбо B: время/погода/лут изменились!");
                    })
            ));
        }

        // 5) Extra TACZ ammo roulette (10) if TACZ present
        if (ModIntegrations.hasTacz()) {
            String[] ammoIds = {"tacz:9mm","tacz:45acp","tacz:556x45","tacz:762x39","tacz:308","tacz:12g","tacz:57x28","tacz:46x30","tacz:338","tacz:50bmg"};
            String[] ammoNames = {"9mm","45 ACP","5.56x45","7.62x39",".308","12 Gauge","5.7x28","4.6x30",".338 Lapua",".50 BMG"};
            for (int i = 0; i < ammoIds.length; i++) {
                final int idx = i;
                regP("tacz_ammo_roulette_" + i, "Патронная рулетка: " + ammoNames[i], "TACZ боезапас.", ChoiceCategory.EVENT, FateMode.CLASSIC, 0, List.of(
                        opt("take_" + i, "Взять " + ammoNames[i], "Выдать патроны " + ammoNames[i] + ".", ChoiceRarity.COMMON, ctx -> { for (ServerPlayer p:ctx.players()) ModIntegrations.giveTaczAmmo(p, ammoIds[idx], 40); broadcast(ctx, "Патроны " + ammoNames[idx] + " получены."); }),
                        opt("trade_" + i, "Обменять на ресурс", "Вместо патронов получить железо.", ChoiceRarity.COMMON, ctx -> { giveAll(ctx, new ItemStack(Items.IRON_INGOT, 12)); broadcast(ctx, "Обмен на железо."); })
                ));
            }
        }
    }
}
