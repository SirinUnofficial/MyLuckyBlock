package io.github.sycamore0.myluckyblock;

import io.github.sycamore0.myluckyblock.block.ModBlockEntities;
import io.github.sycamore0.myluckyblock.block.ModBlocks;
import io.github.sycamore0.myluckyblock.client.MyLuckyBlockClient;
import io.github.sycamore0.myluckyblock.component.ModDataComponents;
import io.github.sycamore0.myluckyblock.config.ConfigManager;
import io.github.sycamore0.myluckyblock.event.ModEventHandlers;
import io.github.sycamore0.myluckyblock.item.ModItemGroups;
import io.github.sycamore0.myluckyblock.lucky.addon.NeoForgeAddonHandshake;
import io.github.sycamore0.myluckyblock.lucky.addon.NeoForgeAddonLoader;
import io.github.sycamore0.myluckyblock.pack.BuiltinPacks;
import io.github.sycamore0.myluckyblock.platform.Services;
import io.github.sycamore0.myluckyblock.recipe.ModRecipes;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;

@Mod(Constants.MOD_ID)
public class MyLuckyBlock {
    public MyLuckyBlock(IEventBus eventBus, ModContainer container) {
        ConfigManager.init();
        CommonClass.init();
        ModDataComponents.onInitialize(eventBus);
        ModBlocks.onInitialize(eventBus);
        ModBlockEntities.onInitialize(eventBus);
        ModItemGroups.onInitialize(eventBus);
        ModRecipes.onInitialize(eventBus);
        eventBus.addListener(NeoForgeAddonLoader::onRegister);
        eventBus.addListener(NeoForgeAddonHandshake::onRegisterPayloads);
        NeoForge.EVENT_BUS.register(ModEventHandlers.class);
        NeoForge.EVENT_BUS.addListener(NeoForgeAddonHandshake::onPlayerJoin);
        NeoForge.EVENT_BUS.addListener(NeoForgeAddonHandshake::onServerStarted);
        BuiltinPacks.onInitialize(eventBus);

        if (Services.PLATFORM.isClient()) {
            MyLuckyBlockClient.registerClientHooks();
            MyLuckyBlockClient.registerConfigScreen(container);
        }
    }
}
