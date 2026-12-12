package io.github.sycamore0.myluckyblock.lucky.addon;

import io.github.sycamore0.myluckyblock.Constants;
import io.github.sycamore0.myluckyblock.config.AddonLimits;
import io.github.sycamore0.myluckyblock.config.ConfigManager;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Enumeration;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

public record AddonSource(Path path, String fileName, String rootPrefix, boolean hasPackMeta, List<AddonLuckyBlockDefinition> definitions) {
    private static final String ZIP_EXTENSION = ".zip";
    private static final String PACK_META = "pack.mcmeta";
    private static final String LUCKY_DIR = "lucky/";
    private static final String DATA_DIR = "data/";

    private static final Map<Path, List<AddonSource>> CACHE = new ConcurrentHashMap<>();

    public String baseName() {
        return fileName.substring(0, fileName.length() - ZIP_EXTENSION.length());
    }

    public boolean hasDefinitions() {
        return !definitions.isEmpty();
    }

    public static void invalidate() {
        CACHE.clear();
    }

    public static List<AddonSource> scan(Path addonsDir) {
        if (!ConfigManager.get().enableAddons) {
            return List.of();
        }
        return CACHE.computeIfAbsent(addonsDir.toAbsolutePath().normalize(), AddonSource::scanUncached);
    }

    public static List<AddonSource> forRegistration(Path addonsDir, ResourceLocation builtInId) {
        List<AddonSource> sources = new ArrayList<>();
        for (AddonSource source : scan(addonsDir)) {
            List<AddonLuckyBlockDefinition> definitions = new ArrayList<>();
            for (AddonLuckyBlockDefinition definition : source.definitions()) {
                ResourceLocation id = ResourceLocation.parse(definition.id());
                if (id.equals(builtInId) || BuiltInRegistries.BLOCK.containsKey(id) || BuiltInRegistries.ITEM.containsKey(id)) {
                    Constants.LOG.warn("[Addon] Block or item {} already registered or reserved, ignoring {}", id, source.fileName());
                    continue;
                }
                definitions.add(definition);
            }
            sources.add(new AddonSource(source.path(), source.fileName(), source.rootPrefix(), source.hasPackMeta(), List.copyOf(definitions)));
        }
        return List.copyOf(sources);
    }

    private static List<AddonSource> scanUncached(Path addonsDir) {
        if (!Files.isDirectory(addonsDir)) {
            Constants.LOG.info("[Addon] No addons directory at {}, skipping.", addonsDir);
            return List.of();
        }

        List<Path> archives = new ArrayList<>();
        try (DirectoryStream<Path> stream = Files.newDirectoryStream(addonsDir)) {
            for (Path file : stream) {
                String name = file.getFileName().toString();
                if (name.startsWith(".")) continue;
                if (!name.toLowerCase(Locale.ROOT).endsWith(ZIP_EXTENSION)) {
                    Constants.LOG.warn("[Addon] Ignoring {}: only .zip archives are supported", name);
                    continue;
                }
                if (!Files.isRegularFile(file)) {
                    Constants.LOG.warn("[Addon] Ignoring {}: not a regular file", name);
                    continue;
                }
                archives.add(file);
            }
        } catch (IOException e) {
            Constants.LOG.error("[Addon] Failed to scan {}", addonsDir, e);
            return List.of();
        }

        archives.sort(Comparator.comparing(file -> file.getFileName().toString()));

        Set<ResourceLocation> seenIds = new HashSet<>();
        int maxAddons = AddonLimits.HARD_MAX_ADDONS;
        List<AddonSource> sources = new ArrayList<>(Math.min(archives.size(), maxAddons));
        for (Path archive : archives) {
            if (sources.size() >= maxAddons) {
                Constants.LOG.warn("[Addon] More than {} addon archives, ignoring the rest", maxAddons);
                break;
            }
            AddonSource source = read(archive, seenIds);
            if (source != null) sources.add(source);
        }

        int definitionCount = sources.stream().mapToInt(source -> source.definitions().size()).sum();
        Constants.LOG.info("[Addon] Loaded {} archive(s) with {} block definition(s)", sources.size(), definitionCount);
        return List.copyOf(sources);
    }

    private static AddonSource read(Path archive, Set<ResourceLocation> seenIds) {
        String fileName = archive.getFileName().toString();
        try {
            long maxArchiveBytes = AddonLimits.ARCHIVE_BYTES;
            if (Files.size(archive) > maxArchiveBytes) {
                Constants.LOG.warn("[Addon] Ignoring {}: archive is larger than {} bytes", fileName, maxArchiveBytes);
                return null;
            }
        } catch (IOException e) {
            Constants.LOG.error("[Addon] Failed to inspect {}: {}", fileName, e.getMessage());
            return null;
        }
        try (ZipFile zip = new ZipFile(archive.toFile())) {
            long maxEntries = AddonLimits.ZIP_ENTRIES;
            if (countEntries(zip, maxEntries) > maxEntries) {
                Constants.LOG.warn("[Addon] Ignoring {}: more than {} entries", fileName, maxEntries);
                return null;
            }
            String rootPrefix = detectRootPrefix(zip);
            if (rootPrefix == null) {
                Constants.LOG.warn("[Addon] {} is not an addon archive: expected pack.mcmeta, lucky/, assets/ or data/ at the root", fileName);
                return null;
            }
            boolean hasPackMeta = zip.getEntry(rootPrefix + PACK_META) != null;
            List<AddonLuckyBlockDefinition> definitions = readDefinitions(zip, rootPrefix, fileName, seenIds);
            return new AddonSource(archive, fileName, rootPrefix, hasPackMeta, definitions);
        } catch (IOException e) {
            Constants.LOG.error("[Addon] Failed to open {}: {}", fileName, e.getMessage());
            return null;
        }
    }

    private static long countEntries(ZipFile zip, long maxEntries) {
        long count = 0;
        Enumeration<? extends ZipEntry> entries = zip.entries();
        while (entries.hasMoreElements() && count <= maxEntries) {
            entries.nextElement();
            count++;
        }
        return count;
    }




    private static String detectRootPrefix(ZipFile zip) {
        boolean markerAtRoot = false;
        Set<String> wrappedDirs = new LinkedHashSet<>();

        Enumeration<? extends ZipEntry> entries = zip.entries();
        while (entries.hasMoreElements()) {
            ZipEntry entry = entries.nextElement();
            if (entry.isDirectory()) continue;
            String name = entry.getName();
            if (name.startsWith("/") || name.contains("..")) continue;

            if (isRootMarker(name)) {
                markerAtRoot = true;
                continue;
            }
            int slash = name.indexOf('/');
            if (slash > 0 && isRootMarker(name.substring(slash + 1))) {
                wrappedDirs.add(name.substring(0, slash));
            }
        }

        if (markerAtRoot) return "";
        if (wrappedDirs.size() == 1) return wrappedDirs.iterator().next() + "/";
        return null;
    }

    private static boolean isRootMarker(String path) {
        return path.equals(PACK_META)
                || path.startsWith(LUCKY_DIR)
                || path.startsWith("assets/")
                || path.startsWith(DATA_DIR);
    }

    private static List<AddonLuckyBlockDefinition> readDefinitions(ZipFile zipFile, String rootPrefix, String fileName, Set<ResourceLocation> seenIds) {
        String prefix = rootPrefix + LUCKY_DIR;
        int maxBlocks = AddonLimits.HARD_MAX_BLOCK_IDS;
        List<AddonLuckyBlockDefinition> definitions = new ArrayList<>();

        Enumeration<? extends ZipEntry> zipEntries = zipFile.entries();
        while (zipEntries.hasMoreElements()) {
            ZipEntry zipEntry = zipEntries.nextElement();
            if (zipEntry.isDirectory()) continue;

            String zipEntryName = zipEntry.getName();
            if (!zipEntryName.startsWith(prefix) || !zipEntryName.endsWith(".json")) continue;
            String relative = zipEntryName.substring(prefix.length());
            if (relative.isEmpty() || relative.indexOf('/') >= 0) continue;

            AddonLuckyBlockDefinition definition;
            try (InputStream stream = zipFile.getInputStream(zipEntry)) {
                byte[] bytes = readBounded(stream);
                if (bytes == null) {
                    Constants.LOG.warn("[Addon] Skipping {}:{}: definition is larger than {} bytes", fileName, relative, AddonLimits.DEFINITION_BYTES);
                    continue;
                }
                try (Reader reader = new BufferedReader(new InputStreamReader(new java.io.ByteArrayInputStream(bytes), StandardCharsets.UTF_8))) {
                    definition = Constants.GSON.fromJson(reader, AddonLuckyBlockDefinition.class);
                }
            } catch (Exception e) {
                Constants.LOG.error("[Addon] Failed to parse {}:{}: {}", fileName, relative, e.getMessage());
                continue;
            }

            if (definition == null || definition.id() == null || definition.id().isBlank()) {
                Constants.LOG.warn("[Addon] Skipping invalid definition {}:{}", fileName, relative);
                continue;
            }
            ResourceLocation id = ResourceLocation.tryParse(definition.id());
            if (id == null) {
                Constants.LOG.warn("[Addon] Invalid block id '{}' in {}:{}", definition.id(), fileName, relative);
                continue;
            }
            if (definition.id().length() > AddonManifest.MAX_BLOCK_ID_CHARS) {
                Constants.LOG.warn("[Addon] Skipping {}: block id '{}' exceeds {} characters", fileName, id, AddonManifest.MAX_BLOCK_ID_CHARS);
                continue;
            }

            if (!seenIds.add(id)) {
                Constants.LOG.warn("[Addon] Duplicate block id '{}' in {}, ignoring", id, fileName);
                continue;
            }

            if (definitions.size() >= maxBlocks) {
                Constants.LOG.warn("[Addon] {} defines more than {} blocks, ignoring the rest", fileName, maxBlocks);
                break;
            }
            definitions.add(definition);
            Constants.LOG.info("[Addon] Parsed block {} from {}:{}", id, fileName, relative);
        }

        return List.copyOf(definitions);
    }

    private static byte[] readBounded(InputStream stream) throws IOException {
        byte[] buffer = new byte[8192];
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        long total = 0;
        int read;
        while ((read = stream.read(buffer)) >= 0) {
            total += read;
            if (total > AddonLimits.DEFINITION_BYTES) return null;
            out.write(buffer, 0, read);
        }
        return out.toByteArray();
    }
}
