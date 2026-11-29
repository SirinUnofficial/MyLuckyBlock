package io.github.sycamore0.myluckyblock.config;

public final class AddonLimits {
    public static final int HARD_MAX_ADDONS = 4096;
    public static final int HARD_MAX_BLOCK_IDS = 4096;
    public static final long DEFINITION_BYTES = 64L * 1024;
    public static final long ARCHIVE_BYTES = 64L * 1024 * 1024;
    public static final long ZIP_ENTRIES = 65536;
    public static final long RESOURCE_BYTES = 32L * 1024 * 1024;

    private AddonLimits() {
    }
}
