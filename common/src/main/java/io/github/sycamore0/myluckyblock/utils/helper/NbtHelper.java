package io.github.sycamore0.myluckyblock.utils.helper;

import com.mojang.brigadier.StringReader;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.DynamicCommandExceptionType;
import io.github.sycamore0.myluckyblock.Constants;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.nbt.TagParser;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.RegistryOps;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import org.jetbrains.annotations.Nullable;

public class NbtHelper {
    private static final DynamicCommandExceptionType UNKNOWN_PARTICLE = new DynamicCommandExceptionType(id -> Component.translatableEscape("particle.notFound", id));
    private static final DynamicCommandExceptionType INVALID_PARTICLE_OPTIONS = new DynamicCommandExceptionType(message -> Component.translatableEscape("particle.invalidOptions", message));

    // generate NBT from string
    public static CompoundTag generateNbt(@Nullable String nbtStr) {
        try {
            if (nbtStr != null) {
                CompoundTag nbt = TagParser.parseCompoundFully(nbtStr);
                if (nbt instanceof CompoundTag) {
                    return nbt;
                } else {
                    throw new IllegalArgumentException("Parsed NBT data is not a compound tag");
                }
            }
        } catch (Exception e) {
            throw new IllegalArgumentException("Failed to parse NBT data: " + e.getMessage(), e);
        }
        return null;
    }

    public static ItemStack createItemStackWithNBT(ItemStack itemStack, String nbtStr, RegistryAccess registryAccess) {
        if (nbtStr == null || nbtStr.isEmpty()) {
            return itemStack;
        }

        try {
            CompoundTag nbt = TagParser.parseCompoundFully(nbtStr);
            RegistryOps<Tag> registryOps = RegistryOps.create(NbtOps.INSTANCE, registryAccess);
            DataComponentPatch patch = DataComponentPatch.CODEC
                    .parse(registryOps, nbt)
                    .result()
                    .orElse(DataComponentPatch.EMPTY);

            if (!patch.equals(DataComponentPatch.EMPTY)) {
                itemStack.applyComponents(patch);
            } else {
                itemStack.set(DataComponents.CUSTOM_DATA, CustomData.of(nbt));
            }

        } catch (CommandSyntaxException e) {
            Constants.LOG.error("Failed to parse SNBT syntax: {}", nbtStr);
        }

        return itemStack;
    }

    public static ParticleOptions parseParticleOptions(HolderLookup.Provider registries, String particleSpec) throws CommandSyntaxException {
        StringReader reader = new StringReader(particleSpec);
        ResourceLocation id = ResourceLocation.read(reader);
        ResourceKey<ParticleType<?>> key = ResourceKey.create(Registries.PARTICLE_TYPE, id);
        ParticleType<?> particleType = registries.lookupOrThrow(Registries.PARTICLE_TYPE).get(key)
                .orElseThrow(() -> UNKNOWN_PARTICLE.createWithContext(reader, id))
                .value();
        CompoundTag options = reader.canRead() && reader.peek() == '{' ? TagParser.parseCompoundAsArgument(reader) : new CompoundTag();
        return particleType.codec().codec().parse(registries.createSerializationContext(NbtOps.INSTANCE), options).getOrThrow(INVALID_PARTICLE_OPTIONS::create);
    }
}