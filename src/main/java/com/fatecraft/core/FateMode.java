package com.fatecraft.core;

import com.fatecraft.config.FateConfig;
import net.minecraft.network.chat.Component;

public enum FateMode {
    CLASSIC("classic", 0x55AA55),
    ADVENTURE("adventure", 0xFFAA00),
    CHAOS("chaos", 0xFF5555);

    private final String id;
    private final int color;

    FateMode(String id, int color) {
        this.id = id;
        this.color = color;
    }

    public String getId() {
        return id;
    }

    public int getColor() {
        return color;
    }

    public String getTranslationKey() {
        return "fatecraft.mode." + id;
    }

    public Component getDisplayName() {
        return Component.translatable(getTranslationKey());
    }

    public int getIntervalSeconds() {
        return switch (this) {
            case CLASSIC -> FateConfig.CLASSIC_INTERVAL_SECONDS.get();
            case ADVENTURE -> FateConfig.ADVENTURE_INTERVAL_SECONDS.get();
            case CHAOS -> FateConfig.CHAOS_INTERVAL_SECONDS.get();
        };
    }

    public static FateMode byId(String id) {
        for (FateMode mode : values()) {
            if (mode.id.equalsIgnoreCase(id)) return mode;
        }
        return ADVENTURE;
    }

    public FateMode next() {
        return switch (this) {
            case CLASSIC -> ADVENTURE;
            case ADVENTURE -> CHAOS;
            case CHAOS -> CLASSIC;
        };
    }
}
