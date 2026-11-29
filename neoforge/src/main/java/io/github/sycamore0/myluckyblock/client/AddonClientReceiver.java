package io.github.sycamore0.myluckyblock.client;

import io.github.sycamore0.myluckyblock.config.ConfigManager;
import io.github.sycamore0.myluckyblock.lucky.addon.AddonClientHooks;
import io.github.sycamore0.myluckyblock.lucky.addon.AddonClientState;
import io.github.sycamore0.myluckyblock.lucky.addon.AddonHandshake;
import io.github.sycamore0.myluckyblock.lucky.addon.AddonManifest;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.Connection;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.common.NeoForge;

import java.util.List;

public final class AddonClientReceiver {
    private AddonClientReceiver() {
    }

    public static void onInitializeClient() {
        AddonClientHooks.set(AddonClientReceiver::receive);
        NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut event) -> AddonClientState.update(List.of()));
    }

    private static void receive(AddonManifest serverManifest) {
        if (!ConfigManager.get().enableAddons) {
            AddonClientState.update(List.of());
            return;
        }
        AddonManifest localManifest = AddonManifest.local();
        AddonHandshake.Result result = AddonHandshake.compare(serverManifest, localManifest);

        if (result == AddonHandshake.Result.MATCH) {
            AddonClientState.update(List.of());
        } else {
            AddonClientState.update(AddonHandshake.disabledBlockIds(serverManifest, localManifest));
        }

        if (result != AddonHandshake.Result.MATCH) {
            Minecraft.getInstance().gui.getChat().addMessage(AddonHandshake.message(result, AddonHandshake.describe(serverManifest, localManifest, result)).copy().withStyle(ChatFormatting.YELLOW));
        }

        if (result == AddonHandshake.Result.MATCH || result == AddonHandshake.Result.EXTRA_ON_CLIENT) return;

        Minecraft minecraft = Minecraft.getInstance();
        Connection connection = minecraft.getConnection() == null ? null : minecraft.getConnection().getConnection();
        if (connection != null) {
            connection.disconnect(AddonHandshake.message(result, AddonHandshake.describe(serverManifest, localManifest, result)));
        }
    }
}
