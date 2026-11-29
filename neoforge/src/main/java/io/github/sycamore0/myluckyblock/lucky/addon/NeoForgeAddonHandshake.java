package io.github.sycamore0.myluckyblock.lucky.addon;

import io.github.sycamore0.myluckyblock.Constants;
import io.github.sycamore0.myluckyblock.config.ConfigManager;
import io.github.sycamore0.myluckyblock.network.AddonManifestPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

@EventBusSubscriber(modid = Constants.MOD_ID, bus = EventBusSubscriber.Bus.MOD)
public final class NeoForgeAddonHandshake {
    private static volatile AddonManifest cachedManifest;

    private NeoForgeAddonHandshake() {
    }

    public static AddonManifest serverManifest() {
        if (!ConfigManager.get().enableAddons) {
            return AddonManifest.EMPTY;
        }
        AddonManifest manifest = cachedManifest;
        if (manifest == null) {
            manifest = AddonManifest.local();
            cachedManifest = manifest;
        }
        return manifest;
    }

    @SubscribeEvent
    public static void onRegisterPayloads(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar("1");
        registrar.playToClient(AddonManifestPayload.TYPE, AddonManifestPayload.STREAM_CODEC, (payload, context) -> {
            if (FMLEnvironment.dist == Dist.CLIENT) {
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
        cachedManifest = null;
    }
}
