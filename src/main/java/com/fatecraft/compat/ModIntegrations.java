package com.fatecraft.compat;

import com.fatecraft.FateCraft;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.TagParser;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.ArrayList;
import java.util.List;

public final class ModIntegrations {
    public static final String TACZ = "tacz";
    public static final String LRTAC = "lrtactical";
    public static final String PLASMO_VOICE = "plasmovoice";
    public static final String SIMPLE_VOICE_CHAT = "voicechat";
    public static final String UPGRADER = "upgrader";
    public static final String TACZ_TWEAKS = "tacztweaks";
    public static final String YACL = "yet_another_config_lib_v3";
    public static final String KFF = "kotlinforforge";
    public static final String SKIN_LAYERS = "skinlayers3d";
    public static final String WILDFIRE_GENDER = "wildfire_gender";

    private ModIntegrations() {}

    public static boolean isLoaded(String modId) {
        try {
            return ModList.get() != null && ModList.get().isLoaded(modId);
        } catch (Throwable t) {
            return false;
        }
    }

    public static boolean hasTacz() { return isLoaded(TACZ); }
    public static boolean hasLrTactical() { return isLoaded(LRTAC); }
    public static boolean hasPlasmoVoice() { return isLoaded(PLASMO_VOICE); }
    public static boolean hasSimpleVoiceChat() { return isLoaded(SIMPLE_VOICE_CHAT); }
    public static boolean hasUpgrader() { return isLoaded(UPGRADER); }
    public static boolean hasTaczTweaks() { return isLoaded(TACZ_TWEAKS); }
    public static boolean hasYacl() { return isLoaded(YACL); }
    public static boolean hasKotlinForForge() { return isLoaded(KFF); }
    public static boolean hasSkinLayers() { return isLoaded(SKIN_LAYERS); }
    public static boolean hasWildfireGender() { return isLoaded(WILDFIRE_GENDER); }

    public static List<String> detectedModNames() {
        List<String> out = new ArrayList<>();
        if (hasTacz()) out.add("TACZ");
        if (hasLrTactical()) out.add("LRTactical");
        if (hasPlasmoVoice()) out.add("Plasmo Voice");
        if (hasSimpleVoiceChat()) out.add("Simple Voice Chat");
        if (hasUpgrader()) out.add("Upgrader");
        if (hasTaczTweaks()) out.add("TaCZ Tweaks");
        if (hasYacl()) out.add("YACL");
        if (hasKotlinForForge()) out.add("KotlinForForge");
        if (hasSkinLayers()) out.add("3D Skin Layers");
        if (hasWildfireGender()) out.add("Wildfire Gender");
        return out;
    }

    public static String summary() {
        List<String> names = detectedModNames();
        if (names.isEmpty()) return "интеграции: не обнаружены";
        return "интеграции: " + String.join(", ", names);
    }

    public static boolean giveItemById(ServerPlayer player, String itemId, int count) {
        try {
            ResourceLocation rl = ResourceLocation.tryParse(itemId);
            if (rl == null) return false;
            Item item = ForgeRegistries.ITEMS.getValue(rl);
            if (item == null) return false;
            ItemStack stack = new ItemStack(item, Math.max(1, count));
            if (stack.isEmpty()) return false;
            boolean added = player.getInventory().add(stack);
            if (!added || !stack.isEmpty()) {
                player.drop(stack, false);
            }
            return true;
        } catch (Throwable t) {
            FateCraft.LOGGER.warn("Failed to give item {} to {}: {}", itemId, player.getGameProfile().getName(), t.toString());
            return false;
        }
    }

    public static boolean giveItemByIdWithNbt(ServerPlayer player, String itemId, int count, String snbt) {
        try {
            ResourceLocation rl = ResourceLocation.tryParse(itemId);
            if (rl == null) return false;
            Item item = ForgeRegistries.ITEMS.getValue(rl);
            if (item == null) return false;
            ItemStack stack = new ItemStack(item, Math.max(1, count));
            if (stack.isEmpty()) return false;
            if (snbt != null && !snbt.isBlank()) {
                CompoundTag tag = TagParser.parseTag(snbt);
                stack.setTag(tag);
            }
            boolean added = player.getInventory().add(stack);
            if (!added || !stack.isEmpty()) {
                player.drop(stack, false);
            }
            return true;
        } catch (Throwable t) {
            FateCraft.LOGGER.warn("Failed to give NBT item {} to {}: {}", itemId, player.getGameProfile().getName(), t.toString());
            return false;
        }
    }

    public static void giveTaczGun(ServerPlayer player, String gunId) {
        // TACZ guns are NBT-driven. We use the common GunId tag.
        // If this fails, we fall back to giving a gun smith table as a consolation.
        boolean ok = giveItemByIdWithNbt(player, "tacz:modern_kinetic_gun", 1, "{GunId:\"" + gunId + "\",GunFireMode:\"SEMI\",GunCurrentAmmoCount:0}");
        if (!ok) {
            giveItemById(player, "tacz:gun_smith_table", 1);
            player.displayClientMessage(Component.literal("§7[FateCraft] Не удалось выдать оружие напрямую, выдан стол оружейника."), false);
        }
    }

    public static void giveTaczAmmo(ServerPlayer player, String ammoId, int count) {
        // TACZ ammo is also NBT-driven.
        boolean ok = giveItemByIdWithNbt(player, "tacz:ammo", count, "{AmmoId:\"" + ammoId + "\"}");
        if (!ok) {
            giveItemById(player, "tacz:ammo_box", 1);
        }
    }

    public static boolean tryGiveLrTacticalMelee(ServerPlayer player, String itemId) {
        // LRTactical melee/throwables are usually plain item ids.
        return giveItemById(player, itemId, 1);
    }

    public static void announceIntegrations(ServerPlayer player) {
        List<String> names = detectedModNames();
        if (names.isEmpty()) return;
        player.displayClientMessage(Component.literal("§d[WTFate] §fИнтеграции активны: §e" + String.join("§f, §e", names)), false);
        if (hasPlasmoVoice()) {
            player.displayClientMessage(Component.literal("§d[WTFate] §7Plasmo Voice обнаружен — в коопе можно обсуждать выборы голосом."), false);
        }
    }

    /**
     * Soft integration with Wildfire's Female Gender Mod.
     * Uses reflection so there is no compile-time dependency.
     */
    public static boolean setWildfireGender(ServerPlayer player, String genderName) {
        if (!hasWildfireGender()) return false;
        try {
            Class<?> wildfireClass = Class.forName("com.wildfire.main.WildfireGender");
            Class<?> genderPlayerClass = Class.forName("com.wildfire.main.GenderPlayer");
            Class<?> genderEnumClass = Class.forName("com.wildfire.main.GenderPlayer$Gender");

            Object genderEnum = Enum.valueOf((Class<Enum>) genderEnumClass.asSubclass(Enum.class), genderName);

            // Try getPlayerById(UUID)
            java.lang.reflect.Method getPlayerById = wildfireClass.getMethod("getPlayerById", java.util.UUID.class);
            Object gp = getPlayerById.invoke(null, player.getUUID());

            // If null, try loadGenderInfo(UUID, boolean)
            if (gp == null) {
                try {
                    java.lang.reflect.Method loadGenderInfo = wildfireClass.getMethod("loadGenderInfo", java.util.UUID.class, boolean.class);
                    gp = loadGenderInfo.invoke(null, player.getUUID(), false);
                } catch (Throwable ignored) {}
            }
            if (gp == null) return false;

            // updateGender(Gender)
            java.lang.reflect.Method updateGender = genderPlayerClass.getMethod("updateGender", genderEnumClass);
            Object result = updateGender.invoke(gp, genderEnum);

            // markForSync / sync to client
            try {
                java.lang.reflect.Method markForSync = genderPlayerClass.getMethod("markForSync");
                markForSync.invoke(gp);
            } catch (Throwable ignored) {}

            try {
                java.lang.reflect.Method sendToClient = wildfireClass.getMethod("sendToClient", ServerPlayer.class, genderPlayerClass);
                sendToClient.invoke(null, player, gp);
            } catch (Throwable ignored) {
                // try alternative signature
                try {
                    java.lang.reflect.Method sendToAll = wildfireClass.getMethod("sendToAllTracking", ServerPlayer.class);
                    sendToAll.invoke(null, player);
                } catch (Throwable ignored2) {}
            }

            return true;
        } catch (Throwable t) {
            FateCraft.LOGGER.warn("Wildfire gender integration failed: {}", t.toString());
            return false;
        }
    }

    public static boolean cycleWildfireGender(ServerPlayer player) {
        if (!hasWildfireGender()) return false;
        try {
            Class<?> wildfireClass = Class.forName("com.wildfire.main.WildfireGender");
            Class<?> genderPlayerClass = Class.forName("com.wildfire.main.GenderPlayer");
            Class<?> genderEnumClass = Class.forName("com.wildfire.main.GenderPlayer$Gender");
            java.lang.reflect.Method getPlayerById = wildfireClass.getMethod("getPlayerById", java.util.UUID.class);
            Object gp = getPlayerById.invoke(null, player.getUUID());
            if (gp == null) {
                try {
                    java.lang.reflect.Method loadGenderInfo = wildfireClass.getMethod("loadGenderInfo", java.util.UUID.class, boolean.class);
                    gp = loadGenderInfo.invoke(null, player.getUUID(), false);
                } catch (Throwable ignored) {}
            }
            if (gp == null) return false;
            java.lang.reflect.Method getGender = genderPlayerClass.getMethod("getGender");
            Object current = getGender.invoke(gp);
            String currentName = ((Enum<?>) current).name();
            String next = switch (currentName) {
                case "FEMALE" -> "MALE";
                case "MALE" -> "FEMALE";
                default -> "FEMALE";
            };
            return setWildfireGender(player, next);
        } catch (Throwable t) {
            FateCraft.LOGGER.warn("Wildfire gender cycle failed: {}", t.toString());
            return false;
        }
    }
}
