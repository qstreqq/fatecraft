package com.fatecraft.sound;

import com.fatecraft.FateCraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModSounds {
    public static final DeferredRegister<SoundEvent> SOUND_EVENTS =
            DeferredRegister.create(ForgeRegistries.SOUND_EVENTS, FateCraft.MOD_ID);

    public static final RegistryObject<SoundEvent> BHOP = SOUND_EVENTS.register("bhop",
            () -> SoundEvent.createVariableRangeEvent(new ResourceLocation(FateCraft.MOD_ID, "bhop")));

    private ModSounds() {}
}
