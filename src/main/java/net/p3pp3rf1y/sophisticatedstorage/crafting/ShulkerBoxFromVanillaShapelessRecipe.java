package net.p3pp3rf1y.sophisticatedstorage.crafting;

import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.PlacementInfo;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.ShapelessRecipe;
import net.minecraft.world.item.crafting.display.RecipeDisplay;
import net.minecraft.world.level.Level;
import net.p3pp3rf1y.sophisticatedcore.crafting.IWrapperRecipe;
import net.p3pp3rf1y.sophisticatedcore.crafting.RecipeWrapperSerializer;
import net.p3pp3rf1y.sophisticatedstorage.init.ModBlocks;
import net.p3pp3rf1y.sophisticatedstorage.item.StackStorageWrapper;
import net.p3pp3rf1y.sophisticatedstorage.item.WoodStorageBlockItem;

import java.util.List;
import java.util.Optional;

/**
 * 26.3 keeps the wrapped shapeless recipe's result and ingredients private, so this delegates
 * to the wrapped recipe instead of rebuilding it in the constructor.
 */
public class ShulkerBoxFromVanillaShapelessRecipe extends ShapelessRecipe implements IWrapperRecipe<ShapelessRecipe> {
	private final ShapelessRecipe compose;

	public ShulkerBoxFromVanillaShapelessRecipe(ShapelessRecipe compose) {
		super(new Recipe.CommonInfo(compose.showNotification()), new CraftingRecipe.CraftingBookInfo(compose.category(), compose.group()),
				compose.result, compose.ingredients);
		this.compose = compose;
	}

	@Override
	public boolean matches(CraftingInput input, Level level) {
		return compose.matches(input, level) && getVanillaShulkerBox(input).map(storage -> !(storage.getItem() instanceof WoodStorageBlockItem) || !WoodStorageBlockItem.isPacked(storage)).orElse(false);
	}

	@Override
	public ShapelessRecipe getCompose() {
		return compose;
	}

	@Override
	protected PlacementInfo createPlacementInfo() {
		return compose.placementInfo();
	}

	@Override
	public ItemStack assemble(CraftingInput input) {
		ItemStack upgradedStorage = compose.assemble(input);
		getVanillaShulkerBox(input).ifPresent(vanillaShulkerBox -> {
			ItemContainerContents contents = vanillaShulkerBox.get(DataComponents.CONTAINER);
			if (contents == null) {
				return;
			}
			StackStorageWrapper wrapper = StackStorageWrapper.fromStack(upgradedStorage);
			contents.nonEmptyItemCopyStream().forEach(stack -> {
				if (!stack.isEmpty()) {
					wrapper.getInventoryHandler().insertItem(stack, false);
				}
			});
		});
		return upgradedStorage;
	}

	@Override
	public boolean isSpecial() {
		return true;
	}

	@Override
	public List<RecipeDisplay> display() {
		return compose.display();
	}

	private Optional<ItemStack> getVanillaShulkerBox(CraftingInput input) {
		for (int slot = 0; slot < input.size(); slot++) {
			ItemStack slotStack = input.getItem(slot);
			if (slotStack.getItem() instanceof BlockItem blockItem && blockItem.getBlock() instanceof net.minecraft.world.level.block.ShulkerBoxBlock) {
				return Optional.of(slotStack);
			}
		}

		return Optional.empty();
	}

	@Override
	@SuppressWarnings("unchecked")
	public RecipeSerializer<ShapelessRecipe> getSerializer() {
		return (RecipeSerializer<ShapelessRecipe>) (RecipeSerializer<?>) ModBlocks.SHULKER_BOX_FROM_VANILLA_SHAPELESS_RECIPE_SERIALIZER.get();
	}

	public static RecipeSerializer<ShulkerBoxFromVanillaShapelessRecipe> createSerializer() {
		return RecipeWrapperSerializer.create(ShulkerBoxFromVanillaShapelessRecipe::new, ShapelessRecipe.SERIALIZER);
	}
}
