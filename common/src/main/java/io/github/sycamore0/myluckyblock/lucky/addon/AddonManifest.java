package io.github.sycamore0.myluckyblock.lucky.addon;

import io.github.sycamore0.myluckyblock.config.AddonLimits;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.VarInt;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

public record AddonManifest(int protocolVersion, List<Entry> entries) {
    public static final int PROTOCOL_VERSION = 1;
    public static final AddonManifest EMPTY = new AddonManifest(PROTOCOL_VERSION, List.of());

    private static final int WIRE_MAX_ADDONS = AddonLimits.HARD_MAX_ADDONS;
    private static final int WIRE_MAX_BLOCK_IDS = AddonLimits.HARD_MAX_BLOCK_IDS;
    private static final int MAX_FILE_NAME = 128;
    private static final int MAX_BLOCK_ID_CHARS = 128;
    private static final long MAX_PACKET_BYTES = 900_000L;

    private static final StreamCodec<RegistryFriendlyByteBuf, List<String>> BLOCK_IDS_CODEC =
            ByteBufCodecs.collection(ArrayList::new,
                    ByteBufCodecs.stringUtf8(MAX_BLOCK_ID_CHARS), WIRE_MAX_BLOCK_IDS);

    public static final StreamCodec<RegistryFriendlyByteBuf, Entry> ENTRY_STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.stringUtf8(MAX_FILE_NAME), Entry::fileName,
            BLOCK_IDS_CODEC, Entry::blockIds,
            Entry::new);

    private static final StreamCodec<RegistryFriendlyByteBuf, List<Entry>> ENTRIES_CODEC = ByteBufCodecs.collection(ArrayList::new, ENTRY_STREAM_CODEC, WIRE_MAX_ADDONS);

    public static final StreamCodec<RegistryFriendlyByteBuf, AddonManifest> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, AddonManifest::protocolVersion,
            ENTRIES_CODEC, AddonManifest::entries,
            AddonManifest::new);

    public record Entry(String fileName, List<String> blockIds) {
        public Entry {
            blockIds = List.copyOf(blockIds);
        }
    }

    public AddonManifest {
        entries = List.copyOf(entries);
    }

    public static AddonManifest create(List<AddonSource> sources) {
        List<Entry> entries = new ArrayList<>();
        long size = VarInt.getByteSize(PROTOCOL_VERSION);
        for (AddonSource source : sources) {
            if (!source.hasDefinitions()) continue;
            if (entries.size() >= WIRE_MAX_ADDONS || source.definitions().size() > WIRE_MAX_BLOCK_IDS) {
                throw new IllegalStateException("[Addon] Too many archives or block definitions for the addon manifest at " + source.fileName());
            }
            String fileName = truncate(source.fileName());
            List<String> ids = new ArrayList<>(source.definitions().size());
            size += utf8Length(fileName) + VarInt.getByteSize(source.definitions().size());
            for (AddonLuckyBlockDefinition definition : source.definitions()) {
                String id = definition.id();
                if (id.length() > MAX_BLOCK_ID_CHARS) {
                    throw new IllegalStateException("[Addon] " + source.fileName() + " defines a block id longer than " + MAX_BLOCK_ID_CHARS + " characters");
                }
                ids.add(id);
                size += utf8Length(id);
            }
            if (size + VarInt.getByteSize(entries.size() + 1) > MAX_PACKET_BYTES) {
                throw new IllegalStateException("[Addon] The addon manifest exceeds " + MAX_PACKET_BYTES + " bytes at " + source.fileName());
            }
            entries.add(new Entry(fileName, ids));
        }
        return entries.isEmpty() ? EMPTY : new AddonManifest(PROTOCOL_VERSION, entries);
    }

    private static String truncate(String value) {
        return value.length() <= AddonManifest.MAX_FILE_NAME ? value : value.substring(0, AddonManifest.MAX_FILE_NAME);
    }

    private static long utf8Length(String value) {
        int length = value.getBytes(StandardCharsets.UTF_8).length;
        return length + VarInt.getByteSize(length);
    }
}
