package io.github.sycamore0.myluckyblock.network;

import io.github.sycamore0.myluckyblock.Constants;
import io.github.sycamore0.myluckyblock.lucky.addon.AddonManifest;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.NotNull;

public record AddonManifestPayload(AddonManifest manifest) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<AddonManifestPayload> TYPE = new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath(Constants.MOD_ID, "addon_manifest"));

    public static final StreamCodec<RegistryFriendlyByteBuf, AddonManifestPayload> STREAM_CODEC = AddonManifest.STREAM_CODEC.map(AddonManifestPayload::new, AddonManifestPayload::manifest);

    @Override
    public CustomPacketPayload.@NotNull Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
