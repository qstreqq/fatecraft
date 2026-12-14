package com.fatecraft.state;

import com.fatecraft.compat.ModIntegrations;
import com.fatecraft.donkey.DonkeyCurseManager;
import com.fatecraft.body.BodyModifierManager;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

import java.util.*;
import java.util.Locale;

/**
 * Tracks permanent (until-rollback) fate effects per player.
 * Supports undoing the last change.
 */
public final class PermanentEffectManager {
    public enum Kind {
        MORPH,
        BODY,
        GENDER
    }

    public static final class Entry {
        public final Kind kind;
        public final String value;   // morph entity id / body mod name / gender
        public final String label;   // human-readable
        public final long appliedAtTick;

        public Entry(Kind kind, String value, String label, long appliedAtTick) {
            this.kind = kind;
            this.value = value;
            this.label = label;
            this.appliedAtTick = appliedAtTick;
        }
    }

    private static final Map<UUID, Deque<Entry>> HISTORY = new HashMap<>();
    private static final Map<UUID, EnumMap<Kind, Entry>> ACTIVE = new HashMap<>();

    private PermanentEffectManager() {}

    public static void applyPermanentMorph(ServerLevel level, ServerPlayer player, String entityTypeId, String label) {
        String nice = (label == null || label.isBlank()) ? entityTypeId : label;
        DonkeyCurseManager.cursePlayerAs(level, player, 0, entityTypeId, nice); // 0 = permanent
        record(player, new Entry(Kind.MORPH, entityTypeId, nice, level.getGameTime()));
        player.displayClientMessage(Component.literal("§d[WTFate] §fПостоянная трансформация: §e" + nice + "§f. (можно откатить выбором отката)"), false);
    }

    public static void applyPermanentBody(ServerLevel level, ServerPlayer player, BodyModifierManager.BodyMod mod) {
        BodyModifierManager.apply(level, player, mod, 0); // permanent
        record(player, new Entry(Kind.BODY, mod.name(), mod.label, level.getGameTime()));
        player.displayClientMessage(Component.literal("§d[WTFate] §fПостоянное изменение тела: §e" + mod.label + "§f. (можно откатить)"), false);
    }

    public static void applyPermanentGender(ServerLevel level, ServerPlayer player, String gender) {
        boolean ok = false;
        if (ModIntegrations.hasWildfireGender()) {
            ok = ModIntegrations.setWildfireGender(player, gender);
        }
        String g = gender == null ? "UNKNOWN" : gender.toUpperCase(Locale.ROOT);
        record(player, new Entry(Kind.GENDER, g, g, level.getGameTime()));
        if (ok) {
            player.displayClientMessage(Component.literal("§d[WTFate] §fПостоянная смена: §e" + prettyGender(g) + "§f. (можно откатить)"), false);
        } else {
            player.displayClientMessage(Component.literal("§d[WTFate] §fСудьба назначила тебе роль: §e" + prettyGender(g) + "§f. (Wildfire Gender не найден — визуально может не примениться, но судьба это запомнила)"), false);
        }
    }

    public static boolean togglePermanentGender(ServerLevel level, ServerPlayer player) {
        String next = "FEMALE";
        Entry current = getActive(player.getUUID(), Kind.GENDER);
        if (current != null && "FEMALE".equalsIgnoreCase(current.value)) next = "MALE";
        applyPermanentGender(level, player, next);
        return true;
    }

    public static boolean undoLast(ServerLevel level, ServerPlayer player) {
        Deque<Entry> hist = HISTORY.get(player.getUUID());
        if (hist == null || hist.isEmpty()) return false;
        Entry last = hist.pollLast();
        if (last == null) return false;

        // remove from active if it matches
        EnumMap<Kind, Entry> active = ACTIVE.get(player.getUUID());
        if (active != null) {
            Entry cur = active.get(last.kind);
            if (cur != null && cur.appliedAtTick == last.appliedAtTick && Objects.equals(cur.value, last.value)) {
                active.remove(last.kind);
            }
        }

        switch (last.kind) {
            case MORPH -> {
                DonkeyCurseManager.clearCurse(level, player);
                player.displayClientMessage(Component.literal("§a[WTFate] §fОткат: превращение §e" + last.label + " §fснято."), false);
            }
            case BODY -> {
                BodyModifierManager.clear(level, player);
                player.displayClientMessage(Component.literal("§a[WTFate] §fОткат: тело §e" + last.label + " §fвозвращено в норму."), false);
            }
            case GENDER -> {
                // rollback to opposite/default male
                String rollback = "MALE";
                if ("MALE".equalsIgnoreCase(last.value)) rollback = "FEMALE";
                if (ModIntegrations.hasWildfireGender()) {
                    ModIntegrations.setWildfireGender(player, rollback);
                }
                player.displayClientMessage(Component.literal("§a[WTFate] §fОткат: пол возвращён к §e" + prettyGender(rollback) + "§f."), false);
                // also record the rollback as current active state? no, keep it simple
                if (active != null) active.remove(Kind.GENDER);
            }
        }
        return true;
    }

    public static int clearAll(ServerLevel level, ServerPlayer player) {
        EnumMap<Kind, Entry> active = ACTIVE.remove(player.getUUID());
        HISTORY.remove(player.getUUID());
        int count = 0;
        if (active != null && active.containsKey(Kind.MORPH)) { DonkeyCurseManager.clearCurse(level, player); count++; }
        if (active != null && active.containsKey(Kind.BODY)) { BodyModifierManager.clear(level, player); count++; }
        if (active != null && active.containsKey(Kind.GENDER)) {
            if (ModIntegrations.hasWildfireGender()) ModIntegrations.setWildfireGender(player, "MALE");
            count++;
        }
        // also clear modes/states
        PlayerStateManager.clear(level, player);
        GamblerManager.clear(player);
        // always ensure morph/body cleared
        DonkeyCurseManager.clearCurse(level, player);
        BodyModifierManager.clear(level, player);
        // clear potion effects too (this is a full cleanse)
        player.removeAllEffects();
        player.displayClientMessage(Component.literal("§a[WTFate] §fПолный откат судьбы. Тело/форма/режимы/эффекты очищены."), false);
        return count;
    }

    public static String describe(ServerPlayer player) {
        EnumMap<Kind, Entry> active = ACTIVE.get(player.getUUID());
        if (active == null || active.isEmpty()) return "нет постоянных эффектов";
        List<String> parts = new ArrayList<>();
        for (Entry e : active.values()) {
            parts.add(e.kind.name().toLowerCase(Locale.ROOT) + "=" + e.label);
        }
        return String.join(", ", parts);
    }

    public static Entry getActive(UUID playerId, Kind kind) {
        EnumMap<Kind, Entry> active = ACTIVE.get(playerId);
        return active == null ? null : active.get(kind);
    }

    private static void record(ServerPlayer player, Entry entry) {
        HISTORY.computeIfAbsent(player.getUUID(), k -> new ArrayDeque<>()).addLast(entry);
        ACTIVE.computeIfAbsent(player.getUUID(), k -> new EnumMap<>(Kind.class)).put(entry.kind, entry);
        // keep history bounded
        Deque<Entry> hist = HISTORY.get(player.getUUID());
        while (hist.size() > 20) hist.pollFirst();
    }

    private static String prettyGender(String g) {
        if (g == null) return "?";
        return switch (g.toUpperCase(Locale.ROOT)) {
            case "FEMALE" -> "ДЕВУШКА";
            case "MALE" -> "ПАРЕНЬ";
            case "OTHER" -> "ДРУГОЕ";
            default -> g;
        };
    }
}
