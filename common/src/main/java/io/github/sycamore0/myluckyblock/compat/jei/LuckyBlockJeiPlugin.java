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
import mezz.jei.api.ingredients.subtypes.IIngredientSubtypeInterpreter;
import mezz.jei.api.ingredients.subtypes.UidContext;
import mezz.jei.api.registration.IRecipeRegistration;
import mezz.jei.api.registration.ISubtypeRegistration;
import net.minecraft.client.Minecraft;
import net.minecraft.core.NonNullList;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.ShapelessRecipe;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

@JeiPlugin
public class LuckyBlockJeiPlugin implements IModPlugin {
    @Override
    public ResourceLocation getPluginUid() {
        return ResourceLocation.fromNamespaceAndPath(Constants.MOD_ID, ModRecipesCommon.ID);
    }

    @Override
    public void registerItemSubtypes(ISubtypeRegistration registration) {
        for (Item item : BuiltInRegistries.ITEM) {
            if (item instanceof LuckyBlockItem) {
                registration.registerSubtypeInterpreter(item, LuckyBlockJeiPlugin::getLuckSubtype);
            }
        }
    }

    private static String getLuckSubtype(ItemStack stack, UidContext context) {
        if (context == UidContext.Ingredient) {
            LuckyBlockData data = LuckyBlockData.fromItemStack(stack);
            if (!data.isEmpty()) return data.toTag().toString();
        }
        return IIngredientSubtypeInterpreter.NONE;
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        var connection = Minecraft.getInstance().getConnection();
        if (connection != null) {
            registration.addRecipes(RecipeTypes.CRAFTING, createExamples(connection.getRecipeManager().getRecipes()));
        }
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
                Ingredient luckyBlock = Ingredient.of(luckyStack);
                for (LuckyBlockModifierRecipe.Modifier modifier : recipe.modifiers()) {
                    NonNullList<Ingredient> ingredients = NonNullList.of(Ingredient.EMPTY, luckyBlock, modifier.ingredient());
                    ItemStack result = LuckyBlockModifierRecipe.applyLuck(luckyStack, modifier.luckDelta());
                    ShapelessRecipe example = new ShapelessRecipe("", CraftingBookCategory.MISC, result, ingredients);
                    examples.add(new RecipeHolder<>(holder.id().withSuffix("/jei/" + exampleIndex++), example));
                }
            }
        }
        return examples;
    }
}
