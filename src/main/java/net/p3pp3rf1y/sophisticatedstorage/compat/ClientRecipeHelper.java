package net.p3pp3rf1y.sophisticatedstorage.compat;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.item.crafting.ShapelessRecipe;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.function.Function;

/**
 * Recipe lookup helpers for the JEI and REI recipe displays, built against the 26.3 recipe access API.
 */
public final class ClientRecipeHelper {
	private ClientRecipeHelper() {
	}

	@SuppressWarnings("unchecked")
	public static <T extends Recipe<?>> Optional<RecipeHolder<T>> getCraftingRecipeByKey(RecipeType<T> type, ResourceKey<Recipe<?>> recipeKey) {
		ClientLevel level = Minecraft.getInstance().level;
		if (level == null) {
			return Optional.empty();
		}
		RecipeHolder<?> holder = level.recipeAccess().getSynchronizedRecipes().get(recipeKey);
		return holder != null && holder.value().getType().equals(type) ? Optional.of((RecipeHolder<T>) holder) : Optional.empty();
	}

	public static <T extends Recipe<?>, U extends Recipe<?>> List<RecipeHolder<T>> transformAllRecipesOfType(RecipeType<T> recipeType,
			Class<U> filterRecipeClass, Function<U, T> transformRecipe) {
		ClientLevel level = Minecraft.getInstance().level;
		if (level == null) {
			return Collections.emptyList();
		}
		return allOfType(recipeType).stream()
				.filter(holder -> filterRecipeClass.isInstance(holder.value()))
				.map(holder -> new RecipeHolder<>(holder.id(), transformRecipe.apply(filterRecipeClass.cast(holder.value()))))
				.toList();
	}

	public static <T extends Recipe<?>, U extends Recipe<?>> List<RecipeHolder<T>> transformAllRecipesOfTypeIntoMultiple(RecipeType<T> recipeType,
			Class<U> filterRecipeClass, Function<U, List<RecipeHolder<T>>> transformRecipe) {
		ClientLevel level = Minecraft.getInstance().level;
		if (level == null) {
			return Collections.emptyList();
		}
		return allOfType(recipeType).stream()
				.filter(holder -> filterRecipeClass.isInstance(holder.value()))
				.flatMap(holder -> transformRecipe.apply(filterRecipeClass.cast(holder.value())).stream())
				.toList();
	}

	public static CraftingRecipe copyShapedRecipe(ShapedRecipe recipe) {
		return new ShapedRecipe(new Recipe.CommonInfo(recipe.showNotification()),
				new CraftingRecipe.CraftingBookInfo(recipe.category(), recipe.group()), recipe.pattern, recipe.result);
	}

	public static CraftingRecipe copyShapelessRecipe(CraftingRecipe recipe) {
		return new ShapelessRecipe(new Recipe.CommonInfo(recipe.showNotification()),
				new CraftingRecipe.CraftingBookInfo(recipe.category(), recipe.group()),
				ItemStackTemplate.fromNonEmptyStack(recipe.assemble(CraftingInput.EMPTY)), recipe.placementInfo().ingredients());
	}

	public static <I extends RecipeInput> ItemStack assemble(Recipe<I> recipe, I input) {
		return recipe.assemble(input);
	}

	public static List<Ingredient> ingredientsOf(CraftingRecipe recipe) {
		return new ArrayList<>(recipe.placementInfo().ingredients());
	}

	@SuppressWarnings({"rawtypes", "unchecked"})
	private static List<RecipeHolder<?>> allOfType(RecipeType<?> recipeType) {
		ClientLevel level = Minecraft.getInstance().level;
		if (level == null) {
			return Collections.emptyList();
		}
		return new ArrayList<>(level.recipeAccess().getSynchronizedRecipes().getAllOfType((RecipeType) recipeType));
	}}
