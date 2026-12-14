package com.fatecraft;

import com.fatecraft.command.FateCommands;
import com.fatecraft.config.FateConfig;
import com.fatecraft.network.NetworkHandler;
import com.fatecraft.server.FateEvents;
import com.fatecraft.sound.ModSounds;
import com.mojang.logging.LogUtils;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import org.slf4j.Logger;

@Mod(FateCraft.MOD_ID)
public class FateCraft {
    public static final String MOD_ID = "fatecraft";
    public static final Logger LOGGER = LogUtils.getLogger();

    public FateCraft() {
        IEventBus modEventBus = FMLJavaModLoadingContext.get().getModEventBus();
        modEventBus.addListener(this::commonSetup);

        ModLoadingContext.get().registerConfig(ModConfig.Type.COMMON, FateConfig.SPEC);
        ModSounds.SOUND_EVENTS.register(modEventBus);

        MinecraftForge.EVENT_BUS.register(new FateEvents());
        MinecraftForge.EVENT_BUS.addListener(this::onRegisterCommands);

        LOGGER.info("FateCraft loaded. Fate has choices.");
    }

    private void commonSetup(final FMLCommonSetupEvent event) {
        event.enqueueWork(NetworkHandler::register);
    }

    private void onRegisterCommands(RegisterCommandsEvent event) {
        FateCommands.register(event.getDispatcher());
    }
}
