package com.fatecraft.config;

import net.minecraftforge.common.ForgeConfigSpec;

public class FateConfig {
    public static final ForgeConfigSpec.Builder BUILDER = new ForgeConfigSpec.Builder();
    public static final ForgeConfigSpec SPEC;

    public static final ForgeConfigSpec.IntValue CLASSIC_INTERVAL_SECONDS;
    public static final ForgeConfigSpec.IntValue ADVENTURE_INTERVAL_SECONDS;
    public static final ForgeConfigSpec.IntValue CHAOS_INTERVAL_SECONDS;
    public static final ForgeConfigSpec.IntValue VOTE_DURATION_SECONDS;
    public static final ForgeConfigSpec.IntValue FIRST_CHOICE_DELAY_SECONDS;
    public static final ForgeConfigSpec.BooleanValue PAUSE_ON_SOLO_CHOICE;
    public static final ForgeConfigSpec.BooleanValue ANNOUNCE_IN_CHAT;

    static {
        BUILDER.push("fatecraft");

        CLASSIC_INTERVAL_SECONDS = BUILDER
                .comment("Base interval between choices in Classic mode (seconds).")
                .defineInRange("classicIntervalSeconds", 480, 30, 3600);

        ADVENTURE_INTERVAL_SECONDS = BUILDER
                .comment("Base interval between choices in Adventure mode (seconds).")
                .defineInRange("adventureIntervalSeconds", 300, 20, 3600);

        CHAOS_INTERVAL_SECONDS = BUILDER
                .comment("Base interval between choices in Chaos mode (seconds).")
                .defineInRange("chaosIntervalSeconds", 150, 15, 3600);

        VOTE_DURATION_SECONDS = BUILDER
                .comment("How long players have to vote/choose (seconds).")
                .defineInRange("voteDurationSeconds", 30, 10, 120);

        FIRST_CHOICE_DELAY_SECONDS = BUILDER
                .comment("Delay before the first choice after a world starts (seconds).")
                .defineInRange("firstChoiceDelaySeconds", 120, 10, 3600);

        PAUSE_ON_SOLO_CHOICE = BUILDER
                .comment("In solo mode, slow down choice timer pressure by giving a generous window (client-side UX hint).")
                .define("pauseOnSoloChoice", false);

        ANNOUNCE_IN_CHAT = BUILDER
                .comment("Announce choice events in chat.")
                .define("announceInChat", true);

        BUILDER.pop();
        SPEC = BUILDER.build();
    }
}
