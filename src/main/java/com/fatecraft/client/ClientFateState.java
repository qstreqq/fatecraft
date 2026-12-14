package com.fatecraft.client;

import com.fatecraft.core.FateMode;
import com.fatecraft.core.PlayMode;

import java.util.ArrayList;
import java.util.List;

public final class ClientFateState {
    private static FateMode fateMode = FateMode.ADVENTURE;
    private static PlayMode playMode = PlayMode.SOLO;
    private static boolean configured = false;
    private static boolean pendingModeSelect = false;

    private static String activeEventId = null;
    private static String activeTitle = "";
    private static String activeDescription = "";
    private static List<ClientChoiceOption> activeOptions = new ArrayList<>();
    private static int voteSecondsRemaining = 0;
    private static int selectedOption = -1;

    private ClientFateState() {}

    public static void setMode(FateMode fateMode, PlayMode playMode, boolean configured) {
        ClientFateState.fateMode = fateMode;
        ClientFateState.playMode = playMode;
        ClientFateState.configured = configured;
    }

    public static FateMode getFateMode() { return fateMode; }
    public static PlayMode getPlayMode() { return playMode; }
    public static boolean isConfigured() { return configured; }

    public static boolean isPendingModeSelect() { return pendingModeSelect; }
    public static void setPendingModeSelect(boolean pendingModeSelect) { ClientFateState.pendingModeSelect = pendingModeSelect; }

    public static void openChoice(String eventId, String title, String description, List<ClientChoiceOption> options, int seconds) {
        activeEventId = eventId;
        activeTitle = title;
        activeDescription = description;
        activeOptions = new ArrayList<>(options);
        voteSecondsRemaining = seconds;
        selectedOption = -1;
    }

    public static void closeChoice() {
        activeEventId = null;
        activeTitle = "";
        activeDescription = "";
        activeOptions = new ArrayList<>();
        voteSecondsRemaining = 0;
        selectedOption = -1;
    }

    public static boolean hasActiveChoice() { return activeEventId != null; }
    public static String getActiveEventId() { return activeEventId; }
    public static String getActiveTitle() { return activeTitle; }
    public static String getActiveDescription() { return activeDescription; }
    public static List<ClientChoiceOption> getActiveOptions() { return activeOptions; }
    public static int getVoteSecondsRemaining() { return voteSecondsRemaining; }
    public static void setVoteSecondsRemaining(int seconds) { voteSecondsRemaining = seconds; }
    public static int getSelectedOption() { return selectedOption; }
    public static void setSelectedOption(int selectedOption) { ClientFateState.selectedOption = selectedOption; }

    public static final class ClientChoiceOption {
        public final String id;
        public final String title;
        public final String description;
        public final String rarityId;
        public final int color;

        public ClientChoiceOption(String id, String title, String description, String rarityId, int color) {
            this.id = id;
            this.title = title;
            this.description = description;
            this.rarityId = rarityId;
            this.color = color;
        }
    }
}
