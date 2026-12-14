package com.fatecraft.choice;

public class ChoiceOption {
    private final String id;
    private final String title;
    private final String description;
    private final ChoiceRarity rarity;
    private final ChoiceEffect effect;

    public ChoiceOption(String id, String title, String description, ChoiceRarity rarity, ChoiceEffect effect) {
        this.id = id;
        this.title = title;
        this.description = description;
        this.rarity = rarity;
        this.effect = effect;
    }

    public String getId() { return id; }
    public String getTitle() { return title; }
    public String getDescription() { return description; }
    public ChoiceRarity getRarity() { return rarity; }
    public ChoiceEffect getEffect() { return effect; }
}
