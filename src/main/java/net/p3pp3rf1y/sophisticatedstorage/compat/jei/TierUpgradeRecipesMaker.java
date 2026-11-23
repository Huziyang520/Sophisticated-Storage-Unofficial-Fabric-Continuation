package net.p3pp3rf1y.sophisticatedstorage.compat.jei;

import net.minecraft.core.registries.Registries;
import net.minecraft.data.recipes.RecipeBuilder;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.TransientCraftingContainer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.item.crafting.ShapedRecipePattern;
import net.minecraft.world.item.crafting.ShapelessRecipe;
import net.p3pp3rf1y.sophisticatedcore.compat.jei.subtypes.PropertyBasedSubtypeInterpreter;
import net.p3pp3rf1y.sophisticatedstorage.SophisticatedStorage;
import net.p3pp3rf1y.sophisticatedstorage.compat.ClientRecipeHelper;
import net.p3pp3rf1y.sophisticatedstorage.crafting.DoubleChestTierUpgradeRecipe;
import net.p3pp3rf1y.sophisticatedstorage.crafting.DoubleChestTierUpgradeShapelessRecipe;
import net.p3pp3rf1y.sophisticatedstorage.crafting.StorageTierUpgradeRecipe;
import net.p3pp3rf1y.sophisticatedstorage.crafting.StorageTierUpgradeShapelessRecipe;
import net.p3pp3rf1y.sophisticatedstorage.item.ChestBlockItem;
import net.p3pp3rf1y.sophisticatedstorage.item.StorageBlockItem;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.function.Function;

public class TierUpgradeRecipesMaker {
	private TierUpgradeRecipesMaker() {
	}

	public static List<RecipeHolder<CraftingRecipe>> getShapedCraftingRecipes(Function<ItemStack, Optional<PropertyBasedSubtypeInterpreter>> subtypeInterpreterGetter) {
		List<RecipeHolder<CraftingRecipe>> craftingRecipes = new ArrayList<>(getCraftingRecipes(StorageTierUpgradeRecipe.class,
				TierUpgradeRecipesMaker::getStorageItems, subtypeInterpreterGetter, true));
		craftingRecipes.addAll(getCraftingRecipes(DoubleChestTierUpgradeRecipe.class,
				TierUpgradeRecipesMaker::getDoubleChestItems, subtypeInterpreterGetter, true));
		return craftingRecipes;
	}

	public static List<RecipeHolder<CraftingRecipe>> getShapelessCraftingRecipes(Function<ItemStack, Optional<PropertyBasedSubtypeInterpreter>> getSubtypeInterpreter) {
		List<RecipeHolder<CraftingRecipe>> craftingRecipes = new ArrayList<>(getCraftingRecipes(StorageTierUpgradeShapelessRecipe.class,
				TierUpgradeRecipesMaker::getStorageItems, getSubtypeInterpreter, false));
		craftingRecipes.addAll(getCraftingRecipes(DoubleChestTierUpgradeShapelessRecipe.class,
				TierUpgradeRecipesMaker::getDoubleChestItems, getSubtypeInterpreter, false));
		return craftingRecipes;
	}

	private static <T extends CraftingRecipe> List<RecipeHolder<CraftingRecipe>> getCraftingRecipes(Class<T> originalRecipeClass,
			Function<CraftingRecipe, List<ItemStack>> getStorageItems,
			Function<ItemStack, Optional<PropertyBasedSubtypeInterpreter>> getSubtypeInterpreter, boolean shaped) {
		return ClientRecipeHelper.transformAllRecipesOfTypeIntoMultiple(RecipeType.CRAFTING, originalRecipeClass, recipe -> {
			List<RecipeHolder<CraftingRecipe>> itemGroupRecipes = new ArrayList<>();
			getStorageItems.apply(recipe).forEach(storageItem -> {
				TransientCraftingContainer craftinginventory = new TransientCraftingContainer(new AbstractContainerMenu(null, -1) {
					@Override
					public ItemStack quickMoveStack(Player player, int index) {
						return ItemStack.EMPTY;
					}

					public boolean stillValid(Player playerIn) {
						return false;
					}
				}, 3, 3);

				List<Ingredient> sourceIngredients = recipe.placementInfo().ingredients();
				boolean isShapedRecipe = shaped && recipe instanceof ShapedRecipe;
				List<Optional<Ingredient>> fullIngredients = isShapedRecipe
						? expandShapedIngredients(recipe, ((ShapedRecipe) recipe).getWidth(), ((ShapedRecipe) recipe).getHeight())
						: sourceIngredients.stream().map(Optional::of).toList();
				List<Ingredient> ingredientsCopy = new ArrayList<>(sourceIngredients.size());
				for (int slot = 0; slot < fullIngredients.size(); slot++) {
					Optional<Ingredient> optionalIngredient = fullIngredients.get(slot);
					if (optionalIngredient.isEmpty()) {
						if (isShapedRecipe) {
							ingredientsCopy.add(Ingredient.of());
						}
						continue;
					}
					Ingredient ingredient = optionalIngredient.get();
					int inventorySlot = isShapedRecipe ? toCraftingInventorySlot(slot, ((ShapedRecipe) recipe).getWidth()) : slot;
					List<ItemStack> ingredientItems = ingredient.items().map(holder -> new ItemStack(holder.value())).toList();
					if (ingredientItems.size() == 1 && storageItem.getItem() == ingredientItems.getFirst().getItem()) {
						ingredientsCopy.add(Ingredient.of(storageItem.getItem()));
						craftinginventory.setItem(inventorySlot, storageItem.copy());
					} else {
						ingredientsCopy.add(ingredient);
						if (!ingredient.isEmpty() && !ingredientItems.isEmpty()) {
							craftinginventory.setItem(inventorySlot, ingredientItems.getFirst());
						}
					}
				}
				ItemStack result = ClientRecipeHelper.assemble(recipe, craftinginventory.asCraftInput());
				Identifier id = Identifier.fromNamespaceAndPath(SophisticatedStorage.MOD_ID,
						"tier_upgrade_"
								+ getSubtypeInterpreter.apply(storageItem).map(interpreter -> interpreter.getRegistrySanitizedItemString(storageItem)).orElse("")
								+ "_to_"
								+ getSubtypeInterpreter.apply(result).map(interpreter -> interpreter.getRegistrySanitizedItemString(result)).orElse("")
				);

				CraftingRecipe displayRecipe;
				if (isShapedRecipe) {
					ShapedRecipe shapedRecipe = (ShapedRecipe) recipe;
					displayRecipe = new ShapedRecipe(RecipeBuilder.createCraftingCommonInfo(true),
							new CraftingRecipe.CraftingBookInfo(CraftingBookCategory.MISC, ""),
							new ShapedRecipePattern(shapedRecipe.getWidth(), shapedRecipe.getHeight(), fullIngredients, Optional.empty()),
							ItemStackTemplate.fromNonEmptyStack(result));
				} else {
					displayRecipe = new ShapelessRecipe(RecipeBuilder.createCraftingCommonInfo(true),
							new CraftingRecipe.CraftingBookInfo(CraftingBookCategory.MISC, ""), ItemStackTemplate.fromNonEmptyStack(result), ingredientsCopy);
				}
				itemGroupRecipes.add(new RecipeHolder<>(ResourceKey.create(Registries.RECIPE, id), displayRecipe));
			});
			return itemGroupRecipes;
		});
	}

	private static List<Optional<Ingredient>> expandShapedIngredients(CraftingRecipe recipe, int width, int height) {
		List<Optional<Ingredient>> fullIngredients = new ArrayList<>(Collections.nCopies(width * height, Optional.<Ingredient>empty()));
		List<Ingredient> compactIngredients = recipe.placementInfo().ingredients();
		var slotMap = recipe.placementInfo().slotsToIngredientIndex();
		for (int slot = 0; slot < Math.min(slotMap.size(), fullIngredients.size()); slot++) {
			int ingredientIndex = slotMap.getInt(slot);
			if (ingredientIndex >= 0 && ingredientIndex < compactIngredients.size()) {
				fullIngredients.set(slot, Optional.of(compactIngredients.get(ingredientIndex)));
			}
		}
		return fullIngredients;
	}

	private static int toCraftingInventorySlot(int patternSlot, int width) {
		return (patternSlot / width) * 3 + patternSlot % width;
	}

	private static List<ItemStack> getDoubleChestItems(CraftingRecipe recipe) {
		List<ItemStack> doubleChestItems = new ArrayList<>();
		for (Ingredient ingredient : recipe.placementInfo().ingredients()) {
			ingredient.items().map(holder -> new ItemStack(holder.value())).forEach(ingredientItem -> {
				Item item = ingredientItem.getItem();
				if (item instanceof ChestBlockItem chestBlockItem) {
					chestBlockItem.addCreativeTabItems(stack -> {
						ChestBlockItem.setDoubleChest(stack, true);
						doubleChestItems.add(stack);
					});
				}
			});
		}
		return doubleChestItems;
	}

	private static List<ItemStack> getStorageItems(CraftingRecipe recipe) {
		List<ItemStack> storageItems = new ArrayList<>();
		for (Ingredient ingredient : recipe.placementInfo().ingredients()) {
			ingredient.items().map(holder -> new ItemStack(holder.value())).forEach(ingredientItem -> {
				Item item = ingredientItem.getItem();
				if (item instanceof StorageBlockItem storageBlockItem) {
					storageBlockItem.addCreativeTabItems(storageItems::add);
				}
			});
		}
		return storageItems;
	}
}
