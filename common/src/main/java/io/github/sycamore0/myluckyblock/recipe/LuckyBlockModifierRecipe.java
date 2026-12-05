package io.github.sycamore0.myluckyblock.recipe;

import com.mojang.datafixers.util.Either;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.sycamore0.myluckyblock.block.LuckyBlock;
import io.github.sycamore0.myluckyblock.block.LuckyBlockData;
import io.github.sycamore0.myluckyblock.block.ModBlocksCommon;
import io.github.sycamore0.myluckyblock.component.ModDataComponentsCommon;
import net.minecraft.core.HolderLookup;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public record LuckyBlockModifierRecipe(List<Modifier> modifiers) implements CraftingRecipe {
    public LuckyBlockModifierRecipe {
        modifiers = List.copyOf(modifiers);
    }

    @Override
    public boolean matches(@NotNull CraftingInput input, @NotNull Level level) {
        return findInputs(input) != null;
    }

    @Nullable
    private Inputs findInputs(CraftingInput input) {
        if (input.ingredientCount() < 2) return null;
        ItemStack luckyStack = ItemStack.EMPTY;
        long luckDelta = 0;
        for (ItemStack itemStack : input.items()) {
            if (itemStack.isEmpty()) continue;

            if (itemStack.getItem() instanceof BlockItem blockItem && blockItem.getBlock() instanceof LuckyBlock luckyBlock) {
                if (!luckyStack.isEmpty() || !luckyBlock.supportsLuckModifiers()) return null;
                luckyStack = itemStack;
                continue;
            }

            Modifier modifier = findModifier(itemStack);
            if (modifier == null) return null;
            luckDelta += modifier.luckDelta();
        }
        return luckyStack.isEmpty() ? null : new Inputs(luckyStack, luckDelta);
    }

    @Nullable
    private Modifier findModifier(ItemStack itemStack) {
        for (Modifier modifier : modifiers) {
            if (modifier.ingredient().test(itemStack)) {
                return modifier;
            }
        }
        return null;
    }

    @Override
    public @NotNull ItemStack assemble(@NotNull CraftingInput input, @NotNull HolderLookup.Provider registries) {
        Inputs inputs = findInputs(input);
        return inputs == null ? ItemStack.EMPTY : applyLuck(inputs.luckyStack(), inputs.luckDelta());
    }

    public static ItemStack applyLuck(ItemStack luckyStack, long luckDelta) {
        LuckyBlockData oldData = LuckyBlockData.fromItemStack(luckyStack);
        int newValue = Math.clamp(oldData.luckyValue() + luckDelta, LuckyBlockData.MIN_LUCKY_VALUE, LuckyBlockData.MAX_LUCKY_VALUE);

        ItemStack result = luckyStack.copyWithCount(1);
        LuckyBlockData newData = new LuckyBlockData(newValue, oldData.isLimitedOutcomes(), oldData.limitedOutcomes());
        if (newData.isEmpty()) {
            result.remove(ModDataComponentsCommon.luckyBlockData());
        } else {
            result.set(ModDataComponentsCommon.luckyBlockData(), newData);
        }
        return result;
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return width * height >= 2;
    }

    @Override
    public @NotNull ItemStack getResultItem(@NotNull HolderLookup.Provider registries) {
        return new ItemStack(ModBlocksCommon.luckyBlock().asItem());
    }

    @Override
    public @NotNull RecipeSerializer<? extends CraftingRecipe> getSerializer() {
        return ModRecipesCommon.LUCKY_BLOCK_MODIFIER_SERIALIZER;
    }

    @Override
    public @NotNull CraftingBookCategory category() {
        return CraftingBookCategory.MISC;
    }

    @Override
    public boolean isSpecial() {
        return true;
    }

    private record Inputs(ItemStack luckyStack, long luckDelta) {}

    public record Modifier(Ingredient ingredient, int luckDelta) {
        private static final MapCodec<Modifier> CODEC = RecordCodecBuilder.mapCodec(inst -> inst.group(
                Ingredient.CODEC_NONEMPTY.fieldOf("modifier").forGetter(Modifier::ingredient),
                Codec.INT.fieldOf("delta").forGetter(Modifier::luckDelta)
        ).apply(inst, Modifier::new));

        private static final StreamCodec<RegistryFriendlyByteBuf, Modifier> STREAM_CODEC =
                StreamCodec.composite(
                        Ingredient.CONTENTS_STREAM_CODEC, Modifier::ingredient,
                        ByteBufCodecs.VAR_INT, Modifier::luckDelta,
                        Modifier::new
                );
    }

    public static class Serializer implements RecipeSerializer<LuckyBlockModifierRecipe> {
        public static final MapCodec<LuckyBlockModifierRecipe> CODEC = Codec.mapEither(
                Modifier.CODEC.codec().listOf(1, Integer.MAX_VALUE).fieldOf("modifiers"), Modifier.CODEC
        ).xmap(
                encoded -> encoded.map(LuckyBlockModifierRecipe::new, modifier -> new LuckyBlockModifierRecipe(List.of(modifier))),
                recipe -> Either.left(recipe.modifiers())
        );

        public static final StreamCodec<RegistryFriendlyByteBuf, LuckyBlockModifierRecipe> STREAM_CODEC =
                Modifier.STREAM_CODEC.apply(ByteBufCodecs.list())
                        .map(LuckyBlockModifierRecipe::new, LuckyBlockModifierRecipe::modifiers);

        @Override
        public @NotNull MapCodec<LuckyBlockModifierRecipe> codec() {
            return CODEC;
        }

        @Override
        public @NotNull StreamCodec<RegistryFriendlyByteBuf, LuckyBlockModifierRecipe> streamCodec() {
            return STREAM_CODEC;
        }
    }
}
