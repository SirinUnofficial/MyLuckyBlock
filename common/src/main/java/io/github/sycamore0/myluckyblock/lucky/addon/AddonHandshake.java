package io.github.sycamore0.myluckyblock.lucky.addon;

import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

public final class AddonHandshake {
    public enum Result {
        MATCH,
        EXTRA_ON_CLIENT,
        MISSING_ON_CLIENT,
        CONTENT_MISMATCH,
        PROTOCOL_MISMATCH
    }

    private static final int MAX_NAME_CHARS = 64;
    private static final int MAX_DETAIL_ITEMS = 8;

    private AddonHandshake() {
    }

    public static Result compare(AddonManifest serverManifest, AddonManifest clientManifest) {
        if (serverManifest.protocolVersion() != clientManifest.protocolVersion()) return Result.PROTOCOL_MISMATCH;
        List<String> serverBlocks = blockIds(serverManifest);
        List<String> clientBlocks = blockIds(clientManifest);
        if (serverBlocks.equals(clientBlocks)) return Result.MATCH;
        if (isPrefix(serverBlocks, clientBlocks)) return Result.EXTRA_ON_CLIENT;
        if (isPrefix(clientBlocks, serverBlocks)) return Result.MISSING_ON_CLIENT;
        return Result.CONTENT_MISMATCH;
    }

    public static List<String> blockIds(AddonManifest manifest) {
        List<String> ids = new ArrayList<>();
        for (AddonManifest.Entry entry : manifest.entries()) {
            ids.addAll(entry.blockIds());
        }
        return ids;
    }

    private static boolean isPrefix(List<String> prefix, List<String> values) {
        if (prefix.size() > values.size()) return false;
        for (int i = 0; i < prefix.size(); i++) {
            if (!prefix.get(i).equals(values.get(i))) return false;
        }
        return true;
    }

    public static List<String> missingFiles(AddonManifest serverManifest, AddonManifest clientManifest) {
        List<String> missing = new ArrayList<>(blockIds(serverManifest));
        missing.removeAll(blockIds(clientManifest));
        return filesContaining(serverManifest.entries(), missing);
    }

    public static List<String> extraFiles(AddonManifest serverManifest, AddonManifest clientManifest) {
        List<String> extra = new ArrayList<>(blockIds(clientManifest));
        extra.removeAll(blockIds(serverManifest));
        return filesContaining(clientManifest.entries(), extra);
    }

    private static List<String> filesContaining(List<AddonManifest.Entry> entries, List<String> blockIds) {
        Set<String> remaining = new LinkedHashSet<>(blockIds);
        Set<String> names = new LinkedHashSet<>();
        for (AddonManifest.Entry entry : entries) {
            for (String id : entry.blockIds()) {
                if (remaining.remove(id)) {
                    names.add(safe(entry.fileName()));
                    break;
                }
            }
        }
        return List.copyOf(names);
    }

    public static List<String> mismatchedFiles(AddonManifest serverManifest, AddonManifest clientManifest) {
        List<String> serverBlocks = blockIds(serverManifest);
        List<String> clientBlocks = blockIds(clientManifest);
        int limit = Math.min(serverBlocks.size(), clientBlocks.size());
        Set<String> names = new LinkedHashSet<>();
        for (int i = 0; i < limit; i++) {
            if (serverBlocks.get(i).equals(clientBlocks.get(i))) continue;
            names.addAll(filesContaining(serverManifest.entries(), List.of(serverBlocks.get(i))));
            names.addAll(filesContaining(clientManifest.entries(), List.of(clientBlocks.get(i))));
        }
        return List.copyOf(names);
    }

    public static List<String> disabledBlockIds(AddonManifest serverManifest, AddonManifest clientManifest) {
        List<String> serverBlocks = blockIds(serverManifest);
        List<String> clientBlocks = blockIds(clientManifest);
        if (!isPrefix(serverBlocks, clientBlocks)) return List.of();
        return List.copyOf(clientBlocks.subList(serverBlocks.size(), clientBlocks.size()));
    }

    public static String describe(AddonManifest serverManifest, AddonManifest clientManifest, Result result) {
        List<String> names = switch (result) {
            case MATCH -> List.of();
            case EXTRA_ON_CLIENT -> extraFiles(serverManifest, clientManifest);
            case MISSING_ON_CLIENT -> missingFiles(serverManifest, clientManifest);
            case CONTENT_MISMATCH -> mismatchedFiles(serverManifest, clientManifest);
            case PROTOCOL_MISMATCH -> List.of(serverManifest.protocolVersion() + " / " + clientManifest.protocolVersion());
        };
        if (names.isEmpty()) return "?";
        if (names.size() <= MAX_DETAIL_ITEMS) return String.join(", ", names);
        return String.join(", ", names.subList(0, MAX_DETAIL_ITEMS)) + " (+" + (names.size() - MAX_DETAIL_ITEMS) + ")";
    }

    public static Component message(Result result, String detail) {
        String key = switch (result) {
            case EXTRA_ON_CLIENT -> "message.myluckyblock.addon.extra";
            case MISSING_ON_CLIENT -> "message.myluckyblock.addon.missing";
            default -> "message.myluckyblock.addon.mismatch";
        };
        return Component.translatable(key, detail);
    }

    private static String safe(String name) {
        if (name == null || name.isEmpty()) return "?";
        StringBuilder builder = new StringBuilder(Math.min(name.length(), MAX_NAME_CHARS));
        for (int i = 0; i < name.length() && builder.length() < MAX_NAME_CHARS; i++) {
            char c = name.charAt(i);
            boolean allowed = (c >= 'a' && c <= 'z') || (c >= 'A' && c <= 'Z') || (c >= '0' && c <= '9')
                    || c == '.' || c == '_' || c == '-' || c == ' ';
            builder.append(allowed ? c : '_');
        }
        return builder.isEmpty() ? "?" : builder.toString();
    }
}
