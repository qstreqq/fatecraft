package com.fatecraft.server;

import com.fatecraft.FateCraft;
import com.fatecraft.choice.ChoiceScope;
import com.fatecraft.core.FateMode;
import com.fatecraft.core.PlayMode;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.*;

public class FateSavedData extends SavedData {
    private static final String DATA_NAME = FateCraft.MOD_ID + "_world_state";

    private FateMode fateMode = FateMode.ADVENTURE;
    private PlayMode playMode = PlayMode.SOLO;
    private boolean configured = false;
    private int ticksUntilNextChoice = 20 * 120; // default 2 minutes

    // Active choice
    private boolean choiceActive = false;
    private String activeEventId = "";
    private List<String> activeOptionIds = new ArrayList<>();
    private int voteTicksRemaining = 0;
    private final Map<UUID, Integer> votes = new HashMap<>();
    private final Set<UUID> resolvedPlayers = new HashSet<>();
    private ChoiceScope activeScope = ChoiceScope.GLOBAL;

    // Delayed events
    private final List<DelayedEvent> delayedEvents = new ArrayList<>();

    // History
    private final List<String> history = new ArrayList<>();

    // Burst / storm mode
    private int burstChoicesRemaining = 0;
    private int burstIntervalTicks = 20 * 20;

    // Meta
    private String lastEventId = "";

    public FateSavedData() {}

    public static FateSavedData get(ServerLevel level) {
        ServerLevel overworld = level.getServer().overworld();
        return overworld.getDataStorage().computeIfAbsent(FateSavedData::load, FateSavedData::new, DATA_NAME);
    }

    public static FateSavedData load(CompoundTag tag) {
        FateSavedData data = new FateSavedData();
        data.fateMode = FateMode.byId(tag.getString("FateMode"));
        data.playMode = PlayMode.byId(tag.getString("PlayMode"));
        data.configured = tag.getBoolean("Configured");
        data.ticksUntilNextChoice = tag.getInt("TicksUntilNextChoice");

        data.choiceActive = tag.getBoolean("ChoiceActive");
        data.activeEventId = tag.getString("ActiveEventId");
        data.voteTicksRemaining = tag.getInt("VoteTicksRemaining");
        try {
            data.activeScope = ChoiceScope.valueOf(tag.getString("ActiveScope"));
        } catch (Exception e) {
            data.activeScope = ChoiceScope.GLOBAL;
        }

        data.activeOptionIds.clear();
        ListTag optList = tag.getList("ActiveOptionIds", Tag.TAG_STRING);
        for (int i = 0; i < optList.size(); i++) {
            data.activeOptionIds.add(optList.getString(i));
        }

        data.votes.clear();
        CompoundTag votesTag = tag.getCompound("Votes");
        for (String key : votesTag.getAllKeys()) {
            try {
                UUID uuid = UUID.fromString(key);
                data.votes.put(uuid, votesTag.getInt(key));
            } catch (IllegalArgumentException ignored) {
            }
        }

        data.resolvedPlayers.clear();
        ListTag resolvedList = tag.getList("ResolvedPlayers", Tag.TAG_STRING);
        for (int i = 0; i < resolvedList.size(); i++) {
            try {
                data.resolvedPlayers.add(UUID.fromString(resolvedList.getString(i)));
            } catch (IllegalArgumentException ignored) {}
        }

        data.delayedEvents.clear();
        ListTag delayedList = tag.getList("DelayedEvents", Tag.TAG_COMPOUND);
        for (int i = 0; i < delayedList.size(); i++) {
            CompoundTag d = delayedList.getCompound(i);
            data.delayedEvents.add(new DelayedEvent(d.getString("Id"), d.getInt("Ticks")));
        }

        data.history.clear();
        ListTag hist = tag.getList("History", Tag.TAG_STRING);
        for (int i = 0; i < hist.size(); i++) {
            data.history.add(hist.getString(i));
        }

        data.burstChoicesRemaining = tag.getInt("BurstChoicesRemaining");
        data.burstIntervalTicks = Math.max(20, tag.getInt("BurstIntervalTicks") == 0 ? 20 * 20 : tag.getInt("BurstIntervalTicks"));
        data.lastEventId = tag.getString("LastEventId");

        return data;
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        tag.putString("FateMode", fateMode.getId());
        tag.putString("PlayMode", playMode.getId());
        tag.putBoolean("Configured", configured);
        tag.putInt("TicksUntilNextChoice", ticksUntilNextChoice);

        tag.putBoolean("ChoiceActive", choiceActive);
        tag.putString("ActiveEventId", activeEventId);
        tag.putInt("VoteTicksRemaining", voteTicksRemaining);
        tag.putString("ActiveScope", activeScope.name());

        ListTag optList = new ListTag();
        for (String id : activeOptionIds) {
            optList.add(StringTag.valueOf(id));
        }
        tag.put("ActiveOptionIds", optList);

        CompoundTag votesTag = new CompoundTag();
        for (Map.Entry<UUID, Integer> e : votes.entrySet()) {
            votesTag.putInt(e.getKey().toString(), e.getValue());
        }
        tag.put("Votes", votesTag);

        ListTag resolvedList = new ListTag();
        for (UUID u : resolvedPlayers) {
            resolvedList.add(StringTag.valueOf(u.toString()));
        }
        tag.put("ResolvedPlayers", resolvedList);

        ListTag delayedList = new ListTag();
        for (DelayedEvent e : delayedEvents) {
            CompoundTag d = new CompoundTag();
            d.putString("Id", e.id);
            d.putInt("Ticks", e.ticksRemaining);
            delayedList.add(d);
        }
        tag.put("DelayedEvents", delayedList);

        ListTag hist = new ListTag();
        for (String h : history) {
            hist.add(StringTag.valueOf(h));
        }
        tag.put("History", hist);

        tag.putInt("BurstChoicesRemaining", burstChoicesRemaining);
        tag.putInt("BurstIntervalTicks", burstIntervalTicks);
        tag.putString("LastEventId", lastEventId == null ? "" : lastEventId);

        return tag;
    }

    public FateMode getFateMode() { return fateMode; }
    public void setFateMode(FateMode fateMode) { this.fateMode = fateMode; setDirty(); }

    public PlayMode getPlayMode() { return playMode; }
    public void setPlayMode(PlayMode playMode) { this.playMode = playMode; setDirty(); }

    public boolean isConfigured() { return configured; }
    public void setConfigured(boolean configured) { this.configured = configured; setDirty(); }

    public int getTicksUntilNextChoice() { return ticksUntilNextChoice; }
    public void setTicksUntilNextChoice(int ticksUntilNextChoice) { this.ticksUntilNextChoice = ticksUntilNextChoice; setDirty(); }

    public boolean isChoiceActive() { return choiceActive; }
    public String getActiveEventId() { return activeEventId; }
    public List<String> getActiveOptionIds() { return Collections.unmodifiableList(activeOptionIds); }
    public int getVoteTicksRemaining() { return voteTicksRemaining; }
    public void setVoteTicksRemaining(int voteTicksRemaining) { this.voteTicksRemaining = voteTicksRemaining; setDirty(); }
    public Map<UUID, Integer> getVotes() { return votes; }
    public ChoiceScope getActiveScope() { return activeScope; }
    public Set<UUID> getResolvedPlayers() { return resolvedPlayers; }

    public void startChoice(String eventId, List<String> optionIds, int voteTicks, ChoiceScope scope) {
        this.choiceActive = true;
        this.activeEventId = eventId;
        this.activeOptionIds = new ArrayList<>(optionIds);
        this.voteTicksRemaining = voteTicks;
        this.activeScope = scope == null ? ChoiceScope.GLOBAL : scope;
        this.votes.clear();
        this.resolvedPlayers.clear();
        setDirty();
    }

    public void clearChoice() {
        this.choiceActive = false;
        this.activeEventId = "";
        this.activeOptionIds = new ArrayList<>();
        this.voteTicksRemaining = 0;
        this.activeScope = ChoiceScope.GLOBAL;
        this.votes.clear();
        this.resolvedPlayers.clear();
        setDirty();
    }

    public void recordVote(UUID playerId, int optionIndex) {
        this.votes.put(playerId, optionIndex);
        setDirty();
    }

    public void markResolved(UUID playerId) {
        this.resolvedPlayers.add(playerId);
        setDirty();
    }

    public boolean isResolved(UUID playerId) {
        return this.resolvedPlayers.contains(playerId);
    }

    public void addHistory(String entry) {
        history.add(entry);
        while (history.size() > 100) {
            history.remove(0);
        }
        setDirty();
    }

    public List<String> getHistory() {
        return Collections.unmodifiableList(history);
    }

    public int getBurstChoicesRemaining() { return burstChoicesRemaining; }
    public void setBurstChoicesRemaining(int v) { this.burstChoicesRemaining = Math.max(0, v); setDirty(); }
    public int getBurstIntervalTicks() { return burstIntervalTicks; }
    public void setBurstIntervalTicks(int v) { this.burstIntervalTicks = Math.max(20, v); setDirty(); }
    public void startBurst(int count, int intervalSeconds) {
        this.burstChoicesRemaining = Math.max(0, count);
        this.burstIntervalTicks = Math.max(20, intervalSeconds * 20);
        this.ticksUntilNextChoice = Math.min(this.ticksUntilNextChoice, this.burstIntervalTicks);
        setDirty();
    }
    public void consumeBurstChoice() {
        if (this.burstChoicesRemaining > 0) {
            this.burstChoicesRemaining--;
            setDirty();
        }
    }

    public String getLastEventId() { return lastEventId == null ? "" : lastEventId; }
    public void setLastEventId(String id) { this.lastEventId = id == null ? "" : id; setDirty(); }

    public void scheduleDelayedEvent(String id, int ticks) {
        delayedEvents.add(new DelayedEvent(id, ticks));
        setDirty();
    }

    public List<DelayedEvent> getDelayedEvents() {
        return delayedEvents;
    }

    public void removeDelayedEvents(List<DelayedEvent> toRemove) {
        delayedEvents.removeAll(toRemove);
        setDirty();
    }

    public void resetRuntimeState() {
        clearChoice();
        delayedEvents.clear();
        burstChoicesRemaining = 0;
        burstIntervalTicks = 20 * 20;
        lastEventId = "";
        history.clear();
        ticksUntilNextChoice = 20 * 45;
        setDirty();
    }

    public static class DelayedEvent {
        public final String id;
        public int ticksRemaining;

        public DelayedEvent(String id, int ticksRemaining) {
            this.id = id;
            this.ticksRemaining = ticksRemaining;
        }
    }
}
