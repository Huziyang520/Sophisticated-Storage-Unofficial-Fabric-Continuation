package net.p3pp3rf1y.sophisticatedstorage.compat.jei;

import net.minecraft.core.registries.Registries;
import net.minecraft.data.recipes.RecipeBuilder;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.TransientCraftingContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.item.crafting.ShapedRecipePattern;
import net.p3pp3rf1y.sophisticatedcore.compat.jei.subtypes.PropertyBasedSubtypeInterpreter;
import net.p3pp3rf1y.sophisticatedstorage.SophisticatedStorage;
import net.p3pp3rf1y.sophisticatedstorage.compat.ClientRecipeHelper;
import net.p3pp3rf1y.sophisticatedstorage.crafting.ShulkerBoxFromChestRecipe;
import net.p3pp3rf1y.sophisticatedstorage.item.ChestBlockItem;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Function;

public class ShulkerBoxFromChestRecipesMaker {
	private ShulkerBoxFromChestRecipesMaker() {
	}

	public static List<RecipeHolder<CraftingRecipe>> getRecipes(Function<ItemStack, Optional<PropertyBasedSubtypeInterpreter>> getSubtypeInterpreter) {
		return ClientRecipeHelper.transformAllRecipesOfTypeIntoMultiple(RecipeType.CRAFTING, ShulkerBoxFromChestRecipe.class, originalRecipe -> {
			List<RecipeHolder<CraftingRecipe>> recipes = new ArrayList<>();
			getChestItems(originalRecipe).forEach(chestItem -> {
				TransientCraftingContainer craftinginventory = new TransientCraftingContainer(new AbstractContainerMenu(null, -1) {
					@Override
					public ItemStack quickMoveStack(Player player, int index) {
						return ItemStack.EMPTY;
					}

					public boolean stillValid(Player playerIn) {
						return false;
					}
				}, 3, 3);

				List<Optional<Ingredient>> ingredients = originalRecipe.getIngredients();
				List<Optional<Ingredient>> ingredientsCopy = new ArrayList<>(ingredients.size());
				int i = 0;
				for (Optional<Ingredient> optionalIngredient : ingredients) {
					if (optionalIngredient.isEmpty()) {
						ingredientsCopy.add(Optional.empty());
						i++;
						continue;
					}
					Ingredient ingredient = optionalIngredient.get();
					List<ItemStack> ingredientItems = ingredient.items().map(holder -> new ItemStack(holder.value())).toList();
					boolean isChestIngredient = ingredientItems.stream().anyMatch(stack -> stack.getItem() instanceof ChestBlockItem);
					if (isChestIngredient) {
						ingredientsCopy.add(Optional.of(Ingredient.of(chestItem.getItem())));
						craftinginventory.setItem(i, chestItem.copy());
					} else {
						ingredientsCopy.add(optionalIngredient);
						if (!ingredientItems.isEmpty()) {
							craftinginventory.setItem(i, ingredientItems.getFirst());
						}
					}
					i++;
				}
				ItemStack result = ClientRecipeHelper.assemble(originalRecipe, craftinginventory.asCraftInput());
				Identifier newId = Identifier.fromNamespaceAndPath(SophisticatedStorage.MOD_ID, "shulker_from_"
						+ getSubtypeInterpreter.apply(chestItem).map(interpreter -> interpreter.getRegistrySanitizedItemString(chestItem)).orElse(""));
				ShapedRecipePattern pattern = new ShapedRecipePattern(originalRecipe.getWidth(), originalRecipe.getHeight(), ingredientsCopy, Optional.empty());

				recipes.add(new RecipeHolder<>(ResourceKey.create(Registries.RECIPE, newId), new ShapedRecipe(
						RecipeBuilder.createCraftingCommonInfo(true), new CraftingRecipe.CraftingBookInfo(CraftingBookCategory.MISC, ""),
						pattern, ItemStackTemplate.fromNonEmptyStack(result))));
			});
			return recipes;
		});
	}

	private static List<ItemStack> getChestItems(ShapedRecipe recipe) {
		List<ItemStack> chestItems = new ArrayList<>();
		for (Optional<Ingredient> optionalIngredient : recipe.getIngredients()) {
			if (optionalIngredient.isEmpty()) {
				continue;
			}
			optionalIngredient.get().items().map(holder -> new ItemStack(holder.value())).forEach(ingredientItem -> {
				if (ingredientItem.getItem() instanceof ChestBlockItem chestBlockItem) {
					chestBlockItem.addCreativeTabItems(chestItems::add);
				}
			});
		}
		return chestItems;
	}
}
