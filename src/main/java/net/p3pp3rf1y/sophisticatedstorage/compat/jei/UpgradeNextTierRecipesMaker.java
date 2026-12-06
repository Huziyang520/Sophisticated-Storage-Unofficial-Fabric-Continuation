package net.p3pp3rf1y.sophisticatedstorage.compat.jei;

import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.recipes.RecipeBuilder;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.item.crafting.ShapedRecipePattern;
import net.p3pp3rf1y.sophisticatedstorage.SophisticatedStorage;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Synthetic JEI recipes for upgrade tier upgrades.
 * <p>
 * These are special shaped recipes that 26.3 does not expose to the client, so they are rebuilt
 * locally from the same patterns the datapack generator writes.
 */
public final class UpgradeNextTierRecipesMaker {
	private UpgradeNextTierRecipesMaker() {
	}

	public static List<RecipeHolder<CraftingRecipe>> getRecipes() {
		List<RecipeHolder<CraftingRecipe>> recipes = new ArrayList<>();
		add(recipes, "advanced_compacting_upgrade", Map.of('C', ingredient("sophisticatedstorage:compacting_upgrade"), 'D', ingredient("#c:gems/diamond"), 'G', ingredient("#c:ingots/gold"), 'R', ingredient("#c:dusts/redstone")),
				List.of(" D ", "GCG", "RRR"), "sophisticatedstorage:advanced_compacting_upgrade");
		add(recipes, "advanced_feeding_upgrade", Map.of('D', ingredient("#c:gems/diamond"), 'G', ingredient("#c:ingots/gold"), 'R', ingredient("#c:dusts/redstone"), 'V', ingredient("sophisticatedstorage:feeding_upgrade")),
				List.of(" D ", "GVG", "RRR"), "sophisticatedstorage:advanced_feeding_upgrade");
		add(recipes, "advanced_filter_upgrade", Map.of('G', ingredient("#c:ingots/gold"), 'P', ingredient("sophisticatedstorage:filter_upgrade"), 'R', ingredient("#c:dusts/redstone")),
				List.of("GPG", "RRR"), "sophisticatedstorage:advanced_filter_upgrade");
		add(recipes, "advanced_hopper_upgrade", Map.of('D', ingredient("#c:gems/diamond"), 'G', ingredient("#c:ingots/gold"), 'H', ingredient("sophisticatedstorage:hopper_upgrade"), 'O', ingredient("minecraft:dropper"), 'R', ingredient("#c:dusts/redstone")),
				List.of(" D ", "GHG", "ROR"), "sophisticatedstorage:advanced_hopper_upgrade");
		add(recipes, "advanced_magnet_upgrade_from_basic", Map.of('D', ingredient("#c:gems/diamond"), 'G', ingredient("#c:ingots/gold"), 'M', ingredient("sophisticatedstorage:magnet_upgrade"), 'R', ingredient("#c:dusts/redstone")),
				List.of(" D ", "GMG", "RRR"), "sophisticatedstorage:advanced_magnet_upgrade");
		add(recipes, "advanced_magnet_upgrade", Map.of('E', ingredient("#c:ender_pearls"), 'I', ingredient("#c:ingots/iron"), 'L', ingredient("#c:gems/lapis"), 'P', ingredient("sophisticatedstorage:advanced_pickup_upgrade"), 'R', ingredient("#c:dusts/redstone")),
				List.of("EIE", "IPI", "R L"), "sophisticatedstorage:advanced_magnet_upgrade");
		add(recipes, "advanced_pickup_upgrade", Map.of('D', ingredient("#c:gems/diamond"), 'G', ingredient("#c:ingots/gold"), 'P', ingredient("sophisticatedstorage:pickup_upgrade"), 'R', ingredient("#c:dusts/redstone")),
				List.of(" D ", "GPG", "RRR"), "sophisticatedstorage:advanced_pickup_upgrade");
		add(recipes, "advanced_void_upgrade", Map.of('D', ingredient("#c:gems/diamond"), 'G', ingredient("#c:ingots/gold"), 'R', ingredient("#c:dusts/redstone"), 'V', ingredient("sophisticatedstorage:void_upgrade")),
				List.of(" D ", "GVG", "RRR"), "sophisticatedstorage:advanced_void_upgrade");
		add(recipes, "auto_blasting_upgrade", Map.of('D', ingredient("#c:gems/diamond"), 'G', ingredient("#c:ingots/gold"), 'H', ingredient("minecraft:hopper"), 'R', ingredient("#c:dusts/redstone"), 'S', ingredient("sophisticatedstorage:blasting_upgrade")),
				List.of("DHD", "RSH", "GHG"), "sophisticatedstorage:auto_blasting_upgrade");
		add(recipes, "auto_smelting_upgrade", Map.of('D', ingredient("#c:gems/diamond"), 'G', ingredient("#c:ingots/gold"), 'H', ingredient("minecraft:hopper"), 'R', ingredient("#c:dusts/redstone"), 'S', ingredient("sophisticatedstorage:smelting_upgrade")),
				List.of("DHD", "RSH", "GHG"), "sophisticatedstorage:auto_smelting_upgrade");
		add(recipes, "auto_smoking_upgrade", Map.of('D', ingredient("#c:gems/diamond"), 'G', ingredient("#c:ingots/gold"), 'H', ingredient("minecraft:hopper"), 'R', ingredient("#c:dusts/redstone"), 'S', ingredient("sophisticatedstorage:smoking_upgrade")),
				List.of("DHD", "RSH", "GHG"), "sophisticatedstorage:auto_smoking_upgrade");
		add(recipes, "magnet_upgrade", Map.of('E', ingredient("#c:ender_pearls"), 'I', ingredient("#c:ingots/iron"), 'L', ingredient("#c:gems/lapis"), 'P', ingredient("sophisticatedstorage:pickup_upgrade"), 'R', ingredient("#c:dusts/redstone")),
				List.of("EIE", "IPI", "R L"), "sophisticatedstorage:magnet_upgrade");
		return recipes;
	}

	private static void add(List<RecipeHolder<CraftingRecipe>> recipes, String name,
			Map<Character, Ingredient> key, List<String> rows, String resultId) {
		ItemStack result = new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.parse(resultId)));
		if (result.isEmpty()) {
			return;
		}
		ShapedRecipePattern pattern = ShapedRecipePattern.of(key, rows);
		Identifier id = Identifier.fromNamespaceAndPath(SophisticatedStorage.MOD_ID, "jei/upgrade_next_tier/" + name);
		recipes.add(new RecipeHolder<>(ResourceKey.create(Registries.RECIPE, id),
				new ShapedRecipe(RecipeBuilder.createCraftingCommonInfo(true),
						new CraftingRecipe.CraftingBookInfo(CraftingBookCategory.MISC, ""),
						pattern, ItemStackTemplate.fromNonEmptyStack(result))));
	}

	private static Ingredient ingredient(String value) {
		if (value.startsWith("#")) {
			TagKey<Item> tag = TagKey.create(Registries.ITEM, Identifier.parse(value.substring(1)));
			List<Holder<Item>> holders = new ArrayList<>();
			BuiltInRegistries.ITEM.getTagOrEmpty(tag).forEach(holders::add);
			return Ingredient.of(HolderSet.direct(holders));
		}
		return Ingredient.of(BuiltInRegistries.ITEM.getValue(Identifier.parse(value)));
	}
}
