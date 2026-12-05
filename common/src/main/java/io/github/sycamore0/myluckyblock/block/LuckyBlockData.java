package io.github.sycamore0.myluckyblock.block;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.sycamore0.myluckyblock.component.ModDataComponentsCommon;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

public record LuckyBlockData(int luckyValue, boolean isLimitedOutcomes, List<String> limitedOutcomes) {
    public static final int MIN_LUCKY_VALUE = -100;
    public static final int MAX_LUCKY_VALUE = 100;

    private static final String NBT_LUCKY_VALUE = "lucky_value";
    private static final String NBT_IS_LIMITED_OUTCOMES = "is_limited_outcomes";
    private static final String NBT_LIMITED_OUTCOMES = "limited_outcomes";

    public static final LuckyBlockData DEFAULT = new LuckyBlockData(0, false, List.of());

    public static final Codec<LuckyBlockData> CODEC = RecordCodecBuilder.create(inst -> inst.group(
            Codec.INT.optionalFieldOf(NBT_LUCKY_VALUE, 0).forGetter(LuckyBlockData::luckyValue),
            Codec.BOOL.optionalFieldOf(NBT_IS_LIMITED_OUTCOMES, false).forGetter(LuckyBlockData::isLimitedOutcomes),
            Codec.STRING.listOf().optionalFieldOf(NBT_LIMITED_OUTCOMES, List.of()).forGetter(LuckyBlockData::limitedOutcomes)
    ).apply(inst, LuckyBlockData::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, LuckyBlockData> STREAM_CODEC =
            ByteBufCodecs.fromCodecWithRegistries(CODEC);

    public LuckyBlockData {
        luckyValue = Mth.clamp(luckyValue, MIN_LUCKY_VALUE, MAX_LUCKY_VALUE);
        limitedOutcomes = limitedOutcomes == null ? List.of() : List.copyOf(limitedOutcomes);
    }

    public static EventProbabilities probabilitiesFor(int luckyValue) {
        int value = Mth.clamp(luckyValue, MIN_LUCKY_VALUE, MAX_LUCKY_VALUE);
        int magnitude = Math.abs(value);

        int lucky;
        int ultraLucky;
        if (magnitude <= 50) {
            lucky = 10 + magnitude;
            ultraLucky = 1;
        } else if (magnitude <= 86) {
            lucky = 10 + magnitude;
            ultraLucky = Math.min(4, (magnitude - 40) / 10);
        } else if (magnitude <= 90) {
            lucky = 96 - Math.round((magnitude - 86) * 1.5f);
            ultraLucky = 4 + Math.round((magnitude - 86) * 1.5f);
        } else {
            lucky = 90 - (magnitude - 90);
            ultraLucky = 10 + (magnitude - 90);
        }

        int unlucky = magnitude <= 50 ? Math.round(10 - 0.2f * magnitude) : 0;
        int ultraUnlucky = magnitude <= 50 ? Math.round(1 - magnitude / 50.0f) : 0;
        int common = Math.max(0, 100 - lucky - unlucky - ultraLucky - ultraUnlucky);

        if (value < 0) {
            return new EventProbabilities(common, unlucky, lucky, ultraUnlucky, ultraLucky);
        }
        return new EventProbabilities(common, lucky, unlucky, ultraLucky, ultraUnlucky);
    }

    public static LuckyBlockData fromItemStack(ItemStack itemStack) {
        LuckyBlockData luckyBlockData = itemStack.get(ModDataComponentsCommon.luckyBlockData());
        return luckyBlockData != null ? luckyBlockData : DEFAULT;
    }

    public static LuckyBlockData fromTag(CompoundTag compoundTag) {
        if (compoundTag == null || compoundTag.isEmpty()) return DEFAULT;
        int luckyValue = compoundTag.getInt(NBT_LUCKY_VALUE);
        boolean isLimitedOutcomes = compoundTag.getBoolean(NBT_IS_LIMITED_OUTCOMES);
        List<String> parsedOutcomes = List.of();
        if (compoundTag.contains(NBT_LIMITED_OUTCOMES, Tag.TAG_LIST)) {
            ListTag nbtOutcomes = compoundTag.getList(NBT_LIMITED_OUTCOMES, Tag.TAG_STRING);
            List<String> tmp = new ArrayList<>(nbtOutcomes.size());
            for (int i = 0; i < nbtOutcomes.size(); i++) tmp.add(nbtOutcomes.getString(i));
            parsedOutcomes = List.copyOf(tmp);
        }
        return new LuckyBlockData(luckyValue, isLimitedOutcomes, parsedOutcomes);
    }

    public CompoundTag toTag() {
        CompoundTag compoundTag = new CompoundTag();
        compoundTag.putInt(NBT_LUCKY_VALUE, luckyValue);
        compoundTag.putBoolean(NBT_IS_LIMITED_OUTCOMES, isLimitedOutcomes);
        if (!limitedOutcomes.isEmpty()) {
            ListTag outcome = new ListTag();
            for (String o : limitedOutcomes) outcome.add(StringTag.valueOf(o));
            compoundTag.put(NBT_LIMITED_OUTCOMES, outcome);
        }
        return compoundTag;
    }

    public boolean isEmpty() {
        return luckyValue == 0 && !isLimitedOutcomes && limitedOutcomes.isEmpty();
    }

    public record EventProbabilities(int common, int lucky, int unlucky, int ultraLucky, int ultraUnlucky) {}
}
