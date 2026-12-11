package io.github.sycamore0.myluckyblock.utils.helper;

import com.mojang.brigadier.StringReader;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import io.github.sycamore0.myluckyblock.Constants;
import net.minecraft.commands.arguments.ParticleArgument;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.nbt.TagParser;
import net.minecraft.resources.RegistryOps;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.ValueInput;
import org.jetbrains.annotations.Nullable;

public class NbtHelper {
    // generate NBT from string
    public static ValueInput generateNbt(@Nullable String nbtStr, ServerLevel serverLevel) {
        try {
            if (nbtStr != null) {
                CompoundTag nbt = TagParser.parseCompoundFully(nbtStr);
                if (nbt instanceof CompoundTag) {
                    return TagValueInput.create(Constants.problemreporter$scopedcollector, serverLevel.registryAccess(), nbt);
                } else {
                    throw new IllegalArgumentException("Parsed NBT data is not a compound tag");
                }
            }
        } catch (Exception e) {
            throw new IllegalArgumentException("Failed to parse NBT data: " + e.getMessage(), e);
        }
        return null;
    }

    @Deprecated
    public static ValueInput generateItemEntityNbt(String itemId, int count, @Nullable String itemNbtStr, ServerLevel serverLevel) {
        if (itemNbtStr != null) {
            String nbtStr = "{Item:"
                    + "{id:\""
                    + itemId
                    + "\",count:"
                    + count
                    + ","
                    + "components:{"
                    + itemNbtStr
                    + "}}}";
            return generateNbt(nbtStr, serverLevel);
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
        // StringReader reader = new StringReader(particleSpec);
        // return ParticleArgument.readParticle(reader, registries);
        Constants.LOG.warn("Particle not supported in 2.9.0-26.4 yet, pls wait for 3.0.0-26.4");
        return ParticleTypes.END_ROD;
    }
}