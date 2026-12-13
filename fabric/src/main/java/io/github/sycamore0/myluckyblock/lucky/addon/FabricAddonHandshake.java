package io.github.sycamore0.myluckyblock.lucky.addon;

import io.github.sycamore0.myluckyblock.network.AddonManifestPayload;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;

public final class FabricAddonHandshake {
    private FabricAddonHandshake() {
    }

    public static AddonManifest serverManifest() {
        return FabricAddonLoader.getManifest();
    }

    public static void onInitialize() {
        PayloadTypeRegistry.clientboundPlay().register(AddonManifestPayload.TYPE, AddonManifestPayload.STREAM_CODEC);

        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) ->
                ServerPlayNetworking.send(handler.getPlayer(), new AddonManifestPayload(serverManifest())));

        ServerLifecycleEvents.SERVER_STARTED.register(server -> AddonSource.invalidate());
    }
}
