package com.fatecraft.voice;

import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;

public class SpeechChallenge {
    public final UUID playerId;
    public final String displayText;
    public final List<String> requiredKeywords; // any keyword group match is enough
    public final int timeoutTicks;
    public int ticksLeft;
    public final Runnable onSuccess;
    public final Runnable onFail;
    public boolean completed;
    public String lastHeard = "";

    public SpeechChallenge(UUID playerId, String displayText, List<String> requiredKeywords, int timeoutTicks,
                           Runnable onSuccess, Runnable onFail) {
        this.playerId = playerId;
        this.displayText = displayText;
        this.requiredKeywords = requiredKeywords;
        this.timeoutTicks = timeoutTicks;
        this.ticksLeft = timeoutTicks;
        this.onSuccess = onSuccess;
        this.onFail = onFail;
    }
}
