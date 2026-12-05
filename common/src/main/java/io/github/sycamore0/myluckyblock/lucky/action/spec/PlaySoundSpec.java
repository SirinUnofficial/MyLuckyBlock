package io.github.sycamore0.myluckyblock.lucky.action.spec;

import com.google.gson.annotations.SerializedName;

import java.util.Locale;

public class PlaySoundSpec {
    private static final String DEFAULT_PLAYBACK_TARGET = "player";
    private static final String DEFAULT_SOUND_CATEGORY = "blocks";

    @SerializedName("id")
    protected String id;

    @SerializedName("pos")
    protected PositionSpec pos = new PositionSpec();

    @SerializedName("volume")
    protected float volume = 1.0f;

    @SerializedName("pitch")
    protected float pitch = 1.0f;

    @SerializedName("playback_target")
    protected String playbackTarget = DEFAULT_PLAYBACK_TARGET;

    @SerializedName("sound_category")
    protected String soundCategory = DEFAULT_SOUND_CATEGORY;

    public String getId() {
        return id;
    }

    public float getVolume() {
        return volume;
    }

    public float getPitch() {
        return pitch;
    }

    public PositionSpec getPos() {
        return pos == null ? PositionSpec.DEFAULT : pos;
    }

    public String getPlaybackTarget() {
        return playbackTarget == null ? DEFAULT_PLAYBACK_TARGET : playbackTarget.trim().toLowerCase(Locale.ROOT);
    }

    public String getSoundCategory() {
        return soundCategory == null ? DEFAULT_SOUND_CATEGORY : soundCategory;
    }
}
