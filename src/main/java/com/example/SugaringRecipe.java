package com.example;

import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.recipe.RecipeSerializer;
import net.minecraft.recipe.SpecialCraftingRecipe;
import net.minecraft.recipe.SpecialRecipeSerializer;
import net.minecraft.recipe.book.CraftingRecipeCategory;
import net.minecraft.recipe.input.CraftingRecipeInput;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.util.Identifier;
import net.minecraft.world.World;

public class SugaringRecipe extends SpecialCraftingRecipe {

    public static final RecipeSerializer<SugaringRecipe> SERIALIZER = Registry.register(
            Registries.RECIPE_SERIALIZER,
            Identifier.of("foodrot", "sugaring"),
            new SpecialRecipeSerializer<>(SugaringRecipe::new)
    );

    public SugaringRecipe(CraftingRecipeCategory category) {
        super(category);
    }

    public static void init() {
    }

    @Override
    public boolean matches(CraftingRecipeInput input, World world) {
        boolean hasFood = false;
        boolean hasSugar = false;

        for (int i = 0; i < input.getSize(); i++) {
            ItemStack stack = input.getStackInSlot(i);
            if (stack.isEmpty()) continue;

            if (stack.isOf(Items.SUGAR)) {
                if (hasSugar) return false;
                hasSugar = true;
            } else if (FoodRotLogic.canRot(stack) && !FoodRotLogic.isSugared(stack)) {
                if (hasFood) return false;
                hasFood = true;
            } else {
                return false;
            }
        }
        return hasFood && hasSugar;
    }

    @Override
    public ItemStack craft(CraftingRecipeInput input, RegistryWrapper.WrapperLookup lookup) {
        ItemStack foodStack = ItemStack.EMPTY;

        for (int i = 0; i < input.getSize(); i++) {
            ItemStack stack = input.getStackInSlot(i);
            if (!stack.isEmpty() && FoodRotLogic.canRot(stack)) {
                foodStack = stack.copyWithCount(1);
                break;
            }
        }

        if (!foodStack.isEmpty()) {
            FoodRotLogic.applySugaring(foodStack);
        }
        return foodStack;
    }

    @Override
    public boolean fits(int width, int height) {
        return width * height >= 2;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return SERIALIZER;
    }
}
