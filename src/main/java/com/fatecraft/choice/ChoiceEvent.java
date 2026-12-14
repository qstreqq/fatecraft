package com.fatecraft.choice;

import com.fatecraft.core.FateMode;

import java.util.List;

public class ChoiceEvent {
    private final String id;
    private final String title;
    private final String description;
    private final ChoiceCategory category;
    private final FateMode minMode; // minimum chaos level where it can appear
    private final int minGameMinutes;
    private final List<ChoiceOption> options;
    private final ChoiceScope scope;

    public ChoiceEvent(String id, String title, String description, ChoiceCategory category, FateMode minMode, int minGameMinutes, List<ChoiceOption> options) {
        this(id, title, description, category, minMode, minGameMinutes, options, ChoiceScope.GLOBAL);
    }

    public ChoiceEvent(String id, String title, String description, ChoiceCategory category, FateMode minMode, int minGameMinutes, List<ChoiceOption> options, ChoiceScope scope) {
        this.id = id;
        this.title = title;
        this.description = description;
        this.category = category;
        this.minMode = minMode;
        this.minGameMinutes = minGameMinutes;
        this.options = options;
        this.scope = scope == null ? ChoiceScope.GLOBAL : scope;
    }

    public String getId() { return id; }
    public String getTitle() { return title; }
    public String getDescription() { return description; }
    public ChoiceCategory getCategory() { return category; }
    public FateMode getMinMode() { return minMode; }
    public int getMinGameMinutes() { return minGameMinutes; }
    public List<ChoiceOption> getOptions() { return options; }
    public ChoiceScope getScope() { return scope; }

    public boolean isAllowedFor(FateMode mode, int gameMinutes) {
        if (gameMinutes < minGameMinutes) return false;
        return switch (minMode) {
            case CLASSIC -> true;
            case ADVENTURE -> mode == FateMode.ADVENTURE || mode == FateMode.CHAOS;
            case CHAOS -> mode == FateMode.CHAOS;
        };
    }
}
