package io.github.sycamore0.myluckyblock.compat.jei;

import io.github.sycamore0.myluckyblock.Constants;
import io.github.sycamore0.myluckyblock.block.LuckyBlock;
import io.github.sycamore0.myluckyblock.block.LuckyBlockData;
import io.github.sycamore0.myluckyblock.item.LuckyBlockItem;
import io.github.sycamore0.myluckyblock.recipe.LuckyBlockModifierRecipe;
import io.github.sycamore0.myluckyblock.recipe.ModRecipesCommon;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.constants.RecipeTypes;
import mezz.jei.api.ingredients.subtypes.UidContext;
import mezz.jei.api.registration.IRecipeRegistration;
import mezz.jei.api.registration.ISubtypeRegistration;
import mezz.jei.common.Internal;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.ShapelessRecipe;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

@JeiPlugin
public class LuckyBlockJeiPlugin implements IModPlugin {
    @Override
    public Identifier getPluginUid() {
        return Identifier.fromNamespaceAndPath(Constants.MOD_ID, ModRecipesCommon.ID);
    }

    @Override
    public void registerItemSubtypes(ISubtypeRegistration registration) {
        for (Item item : BuiltInRegistries.ITEM) {
            if (item instanceof LuckyBlockItem) {
                registration.registerSubtypeInterpreter(item, LuckyBlockJeiPlugin::getLuckSubtype);
            }
        }
    }

    @Nullable
    private static LuckyBlockData getLuckSubtype(ItemStack stack, UidContext context) {
        if (context == UidContext.Ingredient) {
            LuckyBlockData data = LuckyBlockData.fromItemStack(stack);
            if (!data.isEmpty()) return data;
        }
        return null;
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        registration.addRecipes(RecipeTypes.CRAFTING, createExamples(Internal.getClientSyncedRecipes().values()));
    }

    private static List<RecipeHolder<CraftingRecipe>> createExamples(Collection<RecipeHolder<?>> recipes) {
        List<ItemStack> luckyStacks = BuiltInRegistries.ITEM.stream()
                .filter(item -> item instanceof BlockItem blockItem
                        && blockItem.getBlock() instanceof LuckyBlock luckyBlock && luckyBlock.supportsLuckModifiers())
                .map(ItemStack::new)
                .toList();
        List<RecipeHolder<CraftingRecipe>> examples = new ArrayList<>();
        for (RecipeHolder<?> holder : recipes) {
            if (!(holder.value() instanceof LuckyBlockModifierRecipe recipe)) continue;

            int exampleIndex = 0;
            for (ItemStack luckyStack : luckyStacks) {
                Ingredient luckyBlock = Ingredient.of(luckyStack.getItem());
                for (LuckyBlockModifierRecipe.Modifier modifier : recipe.modifiers()) {
                    List<Ingredient> ingredients = List.of(luckyBlock, modifier.ingredient());
                    ItemStack result = LuckyBlockModifierRecipe.applyLuck(luckyStack, modifier.luckDelta());
                    ShapelessRecipe example = new ShapelessRecipe(new Recipe.CommonInfo(true), new CraftingRecipe.CraftingBookInfo(CraftingBookCategory.MISC, ""), ItemStackTemplate.fromNonEmptyStack(result), ingredients);
                    Identifier id = holder.id().identifier().withSuffix("/jei/" + exampleIndex++);
                    examples.add(new RecipeHolder<>(ResourceKey.create(Registries.RECIPE, id), example));
                }
            }
        }
        return examples;
    }
}
