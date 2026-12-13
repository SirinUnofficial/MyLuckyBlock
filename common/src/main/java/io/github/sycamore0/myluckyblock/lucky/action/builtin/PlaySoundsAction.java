package io.github.sycamore0.myluckyblock.lucky.action.builtin;

import com.google.gson.JsonObject;
import io.github.sycamore0.myluckyblock.Constants;
import io.github.sycamore0.myluckyblock.lucky.action.ActionContext;
import io.github.sycamore0.myluckyblock.lucky.action.LuckyAction;
import io.github.sycamore0.myluckyblock.lucky.action.LuckyActions;
import io.github.sycamore0.myluckyblock.lucky.action.spec.PlaySoundSpec;
import io.github.sycamore0.myluckyblock.utils.helper.PosHelper;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import java.util.Locale;

public final class PlaySoundsAction implements LuckyAction {
    private static final String TARGET_WORLD = "world";
    private static final String TARGET_PLAYER = "player";

    @Override
    public void execute(ActionContext context, JsonObject step) {
        for (PlaySoundSpec sound : LuckyActions.spec(step, PlaySoundSpec.class)) {
            playSound(context, sound);
        }
    }

    @Override
    public void validate(JsonObject step) {
        for (PlaySoundSpec spec : LuckyActions.spec(step, PlaySoundSpec.class)) {
            String soundId = spec.getId();
            ResourceLocation key = soundId == null ? null : ResourceLocation.tryParse(soundId);
            if (key == null || !BuiltInRegistries.SOUND_EVENT.containsKey(key)) {
                Constants.LOG.warn("Unknown sound id '{}' in 'play_sounds'.", soundId);
            }
            if (!TARGET_PLAYER.equals(spec.getPlaybackTarget()) && !TARGET_WORLD.equals(spec.getPlaybackTarget())) {
                Constants.LOG.warn("Unknown 'play_sounds' playback_target '{}'.", spec.getPlaybackTarget());
            }
        }
    }

    private static void playSound(ActionContext context, PlaySoundSpec spec) {
        String soundId = spec.getId();
        if (soundId == null || soundId.isEmpty()) {
            Constants.LOG.error("Missing sound id, skipping 'play_sounds' entry.");
            return;
        }

        ResourceLocation key = ResourceLocation.tryParse(soundId);
        if (key == null || !BuiltInRegistries.SOUND_EVENT.containsKey(key)) {
            Constants.LOG.error("Unknown sound id '{}', skipping 'play_sounds' entry.", soundId);
            return;
        }
        SoundEvent soundEvent = BuiltInRegistries.SOUND_EVENT.getValue(key);

        SoundSource soundCategory = parseSoundCategory(spec.getSoundCategory());
        ServerLevel serverLevel = context.serverLevel();
        Vec3 pos = spec.getPos().isDefault() ? null : context.resolve(spec.getPos());
        String playbackTarget = spec.getPlaybackTarget();

        if (TARGET_WORLD.equals(playbackTarget)) {
            Vec3 at = pos == null ? PosHelper.parseBlockPos(context.pos()) : pos;
            serverLevel.playSound(null, at.x, at.y, at.z, soundEvent, soundCategory, spec.getVolume(), spec.getPitch());
            return;
        }

        if (!TARGET_PLAYER.equals(playbackTarget)) {
            Constants.LOG.warn("Unknown 'play_sounds' playback_target '{}', using '{}'.", playbackTarget, TARGET_PLAYER);
        }

        Player player = context.player();
        if (player == null) {
            Constants.LOG.debug("Skipping 'play_sounds' for a missing player, soundId: {}.", soundId);
            return;
        }

        if (pos == null) {
            player.playNotifySound(soundEvent, soundCategory, spec.getVolume(), spec.getPitch());
            return;
        }

        if (player instanceof ServerPlayer serverPlayer) {
            serverPlayer.connection.send(new ClientboundSoundPacket(
                    BuiltInRegistries.SOUND_EVENT.wrapAsHolder(soundEvent),
                    soundCategory, pos.x, pos.y, pos.z,
                    spec.getVolume(), spec.getPitch(), serverLevel.getRandom().nextLong()));
        }
    }

    private static SoundSource parseSoundCategory(String name) {
        String normalized = name.trim().toUpperCase(Locale.ROOT);
        for (String candidate : new String[]{normalized, normalized + "S", normalized.endsWith("S") ? normalized.substring(0, normalized.length() - 1) : normalized}) {
            try {
                return SoundSource.valueOf(candidate);
            } catch (IllegalArgumentException ignored) {
            }
        }
        Constants.LOG.warn("Unknown sound_category '{}', using BLOCKS.", name);
        return SoundSource.BLOCKS;
    }
}
