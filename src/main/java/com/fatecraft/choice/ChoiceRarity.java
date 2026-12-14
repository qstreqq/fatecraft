package com.fatecraft.choice;

public enum ChoiceRarity {
    COMMON("common", 0x55AA55),
    UNCOMMON("uncommon", 0x55FFFF),
    RARE("rare", 0xFFAA00),
    LEGENDARY("legendary", 0xAA55FF),
    CURSED("cursed", 0xFF5555);

    private final String id;
    private final int color;

    ChoiceRarity(String id, int color) {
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
        return "fatecraft.rarity." + id;
    }
}
