package com.fatecraft.choice;

import com.fatecraft.core.FateMode;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.List;

public final class ChainChoices {
    private ChainChoices() {}

    public static void registerAll() {
        reg("chain_contract", "Контракт судьбы", "Сейчас выгода. Потом счёт.", ChoiceCategory.CHAOS, FateMode.ADVENTURE, 0, List.of(
                opt("sign", "Подписать контракт", "Получаешь алмазы и силу сейчас, но через 2 минуты придёт коллектор.", ChoiceRarity.CURSED, ctx -> {
                    giveAll(ctx, new ItemStack(Items.DIAMOND, 3), new ItemStack(Items.GOLDEN_APPLE, 1));
                    addEffectAll(ctx, MobEffects.DAMAGE_BOOST, 20 * 60, 0);
                    ctx.data().scheduleDelayedEvent("contract_debt", 20 * 120);
                    broadcast(ctx, "Контракт подписан. Алмазы твои. Долг — тоже.");
                    sound(ctx, SoundEvents.BOOK_PAGE_TURN, 0.8f, 0.9f);
                }),
                opt("refuse", "Не подписывать", "Никаких долгов. Просто небольшой подарок.", ChoiceRarity.COMMON, ctx -> {
                    giveAll(ctx, new ItemStack(Items.IRON_INGOT, 4));
                    broadcast(ctx, "Скучно, но безопасно. Иногда это тоже выбор.");
                })
        ));

        reg("chain_chicken", "Куриный вопрос", "Курицы выглядят подозрительно.", ChoiceCategory.FUN, FateMode.CLASSIC, 0, List.of(
                opt("kick", "Разозлить куриц", "Сейчас получишь перья и еду. Потом куры вернутся.", ChoiceRarity.UNCOMMON, ctx -> {
                    giveAll(ctx, new ItemStack(Items.FEATHER, 16), new ItemStack(Items.COOKED_CHICKEN, 4));
                    ctx.data().scheduleDelayedEvent("chicken_revenge", 20 * 90);
                    broadcast(ctx, "Ты обидел куриц. Они это запомнили. Через полторы минуты...");
                    sound(ctx, SoundEvents.CHICKEN_AMBIENT, 1.0f, 0.7f);
                }),
                opt("befriend", "Подружиться", "Мирный путь. Куры одобряют.", ChoiceRarity.COMMON, ctx -> {
                    giveAll(ctx, new ItemStack(Items.EGG, 8), new ItemStack(Items.WHEAT_SEEDS, 16));
                    broadcast(ctx, "Куры приняли твою дружбу. Пока мир во вселенной сохранён.");
                    sound(ctx, SoundEvents.CHICKEN_AMBIENT, 0.8f, 1.2f);
                })
        ));

        reg("chain_meteor", "Метеоритный прогноз", "Судьба смотрит в небо.", ChoiceCategory.CHAOS, FateMode.CHAOS, 0, List.of(
                opt("now", "Метеорит сейчас", "Мгновенный хаос: TNT сверху прямо сейчас.", ChoiceRarity.RARE, ctx -> {
                    for (ServerPlayer p : ctx.players()) {
                        for (int i = 0; i < 2; i++) {
                            var tnt = net.minecraft.world.entity.EntityType.TNT.create(ctx.level());
                            if (tnt == null) continue;
                            tnt.moveTo(p.getX() + (ctx.random().nextInt(5) - 2), p.getY() + 10 + i * 2, p.getZ() + (ctx.random().nextInt(5) - 2));
                            tnt.setFuse(50 + ctx.random().nextInt(30));
                            ctx.level().addFreshEntity(tnt);
                        }
                    }
                    ctx.data().scheduleDelayedEvent("meteor_echo", 20 * 45);
                    broadcast(ctx, "Метеоритный дождь! И это ещё не всё... эхо прилетит позже.");
                    sound(ctx, SoundEvents.TNT_PRIMED, 1.0f, 0.9f);
                }),
                opt("later", "Отложить беду", "Сейчас тихо. Но через 60 сек прилетит эхо.", ChoiceRarity.UNCOMMON, ctx -> {
                    ctx.data().scheduleDelayedEvent("meteor_echo", 20 * 60);
                    ctx.data().scheduleDelayedEvent("lucky_rain", 20 * 75);
                    broadcast(ctx, "Ты отложил метеорит... но судьба добавила сюрприз и награду следом.");
                    sound(ctx, SoundEvents.NOTE_BLOCK_BELL.value(), 0.8f, 0.7f);
                })
        ));

        reg("chain_blessing", "Благословение с хвостом", "Хорошее сейчас, странное потом.", ChoiceCategory.EVENT, FateMode.ADVENTURE, 0, List.of(
                opt("accept", "Принять дар", "Сила и реген сейчас, а через 90 сек — эхо благословения.", ChoiceRarity.RARE, ctx -> {
                    addEffectAll(ctx, MobEffects.DAMAGE_BOOST, 20 * 45, 1);
                    addEffectAll(ctx, MobEffects.REGENERATION, 20 * 10, 1);
                    ctx.data().scheduleDelayedEvent("blessing_echo", 20 * 90);
                    broadcast(ctx, "Дар принят. Судьба ещё вернётся с бонусом.");
                    sound(ctx, SoundEvents.PLAYER_LEVELUP, 0.8f, 1.0f);
                }),
                opt("greed", "Попросить больше", "Больше лута сейчас, но потом будет проклятое эхо.", ChoiceRarity.CURSED, ctx -> {
                    giveAll(ctx, new ItemStack(Items.DIAMOND, 2), new ItemStack(Items.IRON_INGOT, 16));
                    ctx.data().scheduleDelayedEvent("curse_echo", 20 * 75);
                    broadcast(ctx, "Жадность вознаграждена. И наказана. Но позже.");
                    sound(ctx, SoundEvents.WITCH_CELEBRATE, 0.8f, 1.0f);
                })
        ));

        reg("chain_wave", "Волна за волной", "Первая волна — разминка.", ChoiceCategory.CHAOS, FateMode.ADVENTURE, 0, List.of(
                opt("fight", "Принять вызов", "Сейчас зомби, через минуту вторая волна.", ChoiceRarity.RARE, ctx -> {
                    for (ServerPlayer p : ctx.players()) {
                        var z = net.minecraft.world.entity.EntityType.ZOMBIE.create(ctx.level());
                        if (z != null) {
                            z.moveTo(p.getX() + 2, p.getY(), p.getZ() + 2);
                            z.setCustomName(Component.literal("Разминка"));
                            ctx.level().addFreshEntity(z);
                        }
                    }
                    ctx.data().scheduleDelayedEvent("second_wave", 20 * 60);
                    broadcast(ctx, "Разминка началась. Вторая волна уже в пути...");
                    sound(ctx, SoundEvents.ZOMBIE_AMBIENT, 0.9f, 0.8f);
                }),
                opt("bribe", "Откупиться", "Дай судьбе еду и получишь случайное эхо-награду.", ChoiceRarity.UNCOMMON, ctx -> {
                    // take 1 bread if present
                    for (ServerPlayer p : ctx.players()) {
                        for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
                            ItemStack s = p.getInventory().getItem(i);
                            if (s.is(Items.BREAD) && !s.isEmpty()) { s.shrink(1); break; }
                        }
                    }
                    ctx.data().scheduleDelayedEvent("random_chaos_echo", 20 * 45);
                    broadcast(ctx, "Судьба приняла взятку (наверное). Через 45 сек что-то случится.");
                    sound(ctx, SoundEvents.PLAYER_BURP, 0.7f, 1.0f);
                })
        ));

        reg("chain_lucky", "Судьба должница", "Похоже, тебе должны.", ChoiceCategory.EVENT, FateMode.CLASSIC, 0, List.of(
                opt("collect_now", "Забрать сейчас", "Немного железа прямо сейчас.", ChoiceRarity.COMMON, ctx -> {
                    giveAll(ctx, new ItemStack(Items.IRON_INGOT, 6));
                    broadcast(ctx, "Мелкий долг закрыт. Но судьба ещё что-то припомнит...");
                    ctx.data().scheduleDelayedEvent("lucky_rain", 20 * 120);
                    sound(ctx, SoundEvents.EXPERIENCE_ORB_PICKUP, 0.8f, 1.0f);
                }),
                opt("collect_later", "Подождать", "Через 2 минуты прилетит хороший дроп.", ChoiceRarity.UNCOMMON, ctx -> {
                    broadcast(ctx, "Ты решил подождать. Судьба любит терпеливых (иногда).");
                    ctx.data().scheduleDelayedEvent("lucky_rain", 20 * 120);
                    sound(ctx, SoundEvents.NOTE_BLOCK_CHIME.value(), 0.8f, 1.2f);
                })
        ));

        regP("chain_cursed_gift", "Подарок с сюрпризом", "Открывать?", ChoiceCategory.CHAOS, FateMode.ADVENTURE, 0, List.of(
                opt("open", "Открыть сразу", "Получаешь лут, но через 60 сек будет проклятое эхо.", ChoiceRarity.RARE, ctx -> {
                    giveAll(ctx, new ItemStack(Items.GOLD_INGOT, 8), new ItemStack(Items.ENDER_PEARL, 2));
                    ctx.data().scheduleDelayedEvent("curse_echo", 20 * 60);
                    broadcast(ctx, "Подарок открыт. Красиво. А теперь жди эхо...");
                    sound(ctx, SoundEvents.CHEST_OPEN, 0.8f, 1.0f);
                }),
                opt("toss", "Выкинуть", "Безопасно. Но скучно. Зато случайное эхо будет добрым/странным.", ChoiceRarity.COMMON, ctx -> {
                    ctx.data().scheduleDelayedEvent("random_chaos_echo", 20 * 45);
                    broadcast(ctx, "Ты выбросил подарок. Судьба всё равно что-то подкинет.");
                    sound(ctx, SoundEvents.ITEM_PICKUP, 0.7f, 0.6f);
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
        Component text = Component.literal("§d[Судьба] §f" + msg);
        for (ServerPlayer p : ctx.players()) p.displayClientMessage(text, false);
    }

    private static void sound(ChoiceContext ctx, net.minecraft.sounds.SoundEvent s, float vol, float pitch) {
        for (ServerPlayer p : ctx.players()) p.playNotifySound(s, SoundSource.MASTER, vol, pitch);
    }

    private static void addEffectAll(ChoiceContext ctx, net.minecraft.world.effect.MobEffect effect, int ticks, int amp) {
        for (ServerPlayer p : ctx.players()) p.addEffect(new MobEffectInstance(effect, ticks, amp));
    }
}
