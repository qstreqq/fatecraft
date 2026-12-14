package com.fatecraft.core;

import net.minecraft.network.chat.Component;

public enum PlayMode {
    SOLO("solo"),
    COOP("coop");

    private final String id;

    PlayMode(String id) {
        this.id = id;
    }

    public String getId() {
        return id;
    }

    public String getTranslationKey() {
        return "fatecraft.playmode." + id;
    }

    public Component getDisplayName() {
        return Component.translatable(getTranslationKey());
    }

    public static PlayMode byId(String id) {
        for (PlayMode mode : values()) {
            if (mode.id.equalsIgnoreCase(id)) return mode;
        }
        return SOLO;
    }

    public PlayMode next() {
        return this == SOLO ? COOP : SOLO;
    }
}
