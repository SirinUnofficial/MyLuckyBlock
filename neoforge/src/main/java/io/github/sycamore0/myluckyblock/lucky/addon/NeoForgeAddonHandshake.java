package io.github.sycamore0.myluckyblock.lucky.addon;

import io.github.sycamore0.myluckyblock.Constants;
import io.github.sycamore0.myluckyblock.network.AddonManifestPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

public final class NeoForgeAddonHandshake {
    private NeoForgeAddonHandshake() {
    }

    public static AddonManifest serverManifest() {
        return NeoForgeAddonLoader.getManifest();
    }

    public static void onRegisterPayloads(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar("1");
        registrar.playToClient(AddonManifestPayload.TYPE, AddonManifestPayload.STREAM_CODEC, (payload, context) -> {
            if (FMLEnvironment.getDist() == Dist.CLIENT) {
                context.enqueueWork(() -> AddonClientHooks.handle(payload.manifest()));
            }
        });
    }

    public static void onPlayerJoin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer serverPlayer) {
            PacketDistributor.sendToPlayer(serverPlayer, new AddonManifestPayload(serverManifest()));
        }
    }

    public static void onServerStarted(ServerStartedEvent event) {
        AddonSource.invalidate();
    }
}
