package com.fatecraft.config;

import net.minecraftforge.common.ForgeConfigSpec;

public class FateConfig {
    public static final ForgeConfigSpec.Builder BUILDER = new ForgeConfigSpec.Builder();
    public static final ForgeConfigSpec SPEC;

    // Timing
    public static final ForgeConfigSpec.IntValue CLASSIC_INTERVAL_SECONDS;
    public static final ForgeConfigSpec.IntValue ADVENTURE_INTERVAL_SECONDS;
    public static final ForgeConfigSpec.IntValue CHAOS_INTERVAL_SECONDS;
    public static final ForgeConfigSpec.IntValue VOTE_DURATION_SECONDS;
    public static final ForgeConfigSpec.IntValue FIRST_CHOICE_DELAY_SECONDS;
    public static final ForgeConfigSpec.BooleanValue RANDOMIZE_INTERVALS;

    // General
    public static final ForgeConfigSpec.BooleanValue ANNOUNCE_IN_CHAT;
    public static final ForgeConfigSpec.BooleanValue STREAMER_SAFE_MODE;

    // Coop balance
    public static final ForgeConfigSpec.IntValue PERSONAL_CHOICE_WEIGHT; // 0-100
    public static final ForgeConfigSpec.BooleanValue DIFFERENT_OPTIONS_PER_PLAYER;

    // Content toggles
    public static final ForgeConfigSpec.BooleanValue ENABLE_DESTRUCTIVE_EVENTS;
    public static final ForgeConfigSpec.BooleanValue ENABLE_DEADLY_EVENTS;
    public static final ForgeConfigSpec.BooleanValue ENABLE_LOOT_EVENTS;
    public static final ForgeConfigSpec.BooleanValue ENABLE_GENDER_EVENTS;
    public static final ForgeConfigSpec.BooleanValue ENABLE_TACZ_EVENTS;
    public static final ForgeConfigSpec.BooleanValue ENABLE_LRTACTICAL_EVENTS;
    public static final ForgeConfigSpec.BooleanValue ENABLE_PLASMO_EVENTS;
    public static final ForgeConfigSpec.BooleanValue ENABLE_UPGRADER_EVENTS;
    public static final ForgeConfigSpec.BooleanValue ENABLE_CHAIN_EVENTS;
    public static final ForgeConfigSpec.BooleanValue ENABLE_MEGA_EVENTS;

    static {
        BUILDER.push("fatecraft");

        BUILDER.push("timing");
        CLASSIC_INTERVAL_SECONDS = BUILDER
                .comment("Base interval between choices in Classic mode (seconds). Actual interval is randomized around this value when randomizeIntervals=true.")
                .defineInRange("classicIntervalSeconds", 480, 20, 3600);

        ADVENTURE_INTERVAL_SECONDS = BUILDER
                .comment("Base interval between choices in Adventure mode (seconds).")
                .defineInRange("adventureIntervalSeconds", 300, 15, 3600);

        CHAOS_INTERVAL_SECONDS = BUILDER
                .comment("Base interval between choices in Chaos mode (seconds).")
                .defineInRange("chaosIntervalSeconds", 150, 10, 3600);

        VOTE_DURATION_SECONDS = BUILDER
                .comment("How long players have to vote/choose (seconds).")
                .defineInRange("voteDurationSeconds", 30, 10, 180);

        FIRST_CHOICE_DELAY_SECONDS = BUILDER
                .comment("Delay before the first choice after a world starts (seconds).")
                .defineInRange("firstChoiceDelaySeconds", 120, 10, 3600);

        RANDOMIZE_INTERVALS = BUILDER
                .comment("Randomize interval between choices (recommended for chaos/fun).")
                .define("randomizeIntervals", true);
        BUILDER.pop();

        BUILDER.push("general");
        ANNOUNCE_IN_CHAT = BUILDER
                .comment("Announce choice events in chat.")
                .define("announceInChat", true);

        STREAMER_SAFE_MODE = BUILDER
                .comment("Streamer-safe mode: disables destructive/deadly/gross events and limits harsh punishments.")
                .define("streamerSafeMode", false);
        BUILDER.pop();

        BUILDER.push("coop");
        PERSONAL_CHOICE_WEIGHT = BUILDER
                .comment("When picking next event in coop, chance (%) to prefer PERSONAL events over GLOBAL. 0 = no preference, 100 = always personal when possible.")
                .defineInRange("personalChoiceWeight", 70, 0, 100);

        DIFFERENT_OPTIONS_PER_PLAYER = BUILDER
                .comment("For PERSONAL coop events, show different random options to each player (same event theme).")
                .define("differentOptionsPerPlayer", true);
        BUILDER.pop();

        BUILDER.push("content");
        ENABLE_DESTRUCTIVE_EVENTS = BUILDER.comment("Allow events that can damage terrain/structures.").define("enableDestructiveEvents", true);
        ENABLE_DEADLY_EVENTS = BUILDER.comment("Allow events that can directly kill or heavily endanger players.").define("enableDeadlyEvents", true);
        ENABLE_LOOT_EVENTS = BUILDER.comment("Allow loot/reward events.").define("enableLootEvents", true);
        ENABLE_GENDER_EVENTS = BUILDER.comment("Allow Wildfire Gender mod integration events.").define("enableGenderEvents", true);
        ENABLE_TACZ_EVENTS = BUILDER.comment("Allow TACZ integration events.").define("enableTaczEvents", true);
        ENABLE_LRTACTICAL_EVENTS = BUILDER.comment("Allow LRTactical integration events.").define("enableLrTacticalEvents", true);
        ENABLE_PLASMO_EVENTS = BUILDER.comment("Allow Plasmo Voice integration events.").define("enablePlasmoEvents", true);
        ENABLE_UPGRADER_EVENTS = BUILDER.comment("Allow Upgrader integration events.").define("enableUpgraderEvents", true);
        ENABLE_CHAIN_EVENTS = BUILDER.comment("Allow delayed/chain fate events.").define("enableChainEvents", true);
        ENABLE_MEGA_EVENTS = BUILDER.comment("Allow rare mega-events.").define("enableMegaEvents", true);
        BUILDER.pop();

        BUILDER.pop();
        SPEC = BUILDER.build();
    }
}
