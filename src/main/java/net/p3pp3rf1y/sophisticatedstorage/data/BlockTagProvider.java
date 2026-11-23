package net.p3pp3rf1y.sophisticatedstorage.data;

import net.fabricmc.fabric.api.tag.convention.v2.ConventionalBlockTags;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.references.BlockItemId;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.Block;
import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricTagsProvider;
import net.p3pp3rf1y.sophisticatedstorage.init.ModBlocks;

import java.util.concurrent.CompletableFuture;

public class BlockTagProvider extends FabricTagsProvider.BlockTagsProvider {

	public BlockTagProvider(FabricPackOutput output, CompletableFuture<HolderLookup.Provider> registriesFuture) {
		super(output, registriesFuture);
	}

	@Override
	protected void addTags(HolderLookup.Provider registries) {
		builder(BlockTags.MINEABLE_WITH_AXE).add(
				id(ModBlocks.BARREL.get()), id(ModBlocks.COPPER_BARREL.get()), id(ModBlocks.IRON_BARREL.get()), id(ModBlocks.GOLD_BARREL.get()), id(ModBlocks.DIAMOND_BARREL.get()), id(ModBlocks.NETHERITE_BARREL.get()),
				id(ModBlocks.LIMITED_BARREL_1.get()), id(ModBlocks.LIMITED_COPPER_BARREL_1.get()), id(ModBlocks.LIMITED_IRON_BARREL_1.get()), id(ModBlocks.LIMITED_GOLD_BARREL_1.get()), id(ModBlocks.LIMITED_DIAMOND_BARREL_1.get()), id(ModBlocks.LIMITED_NETHERITE_BARREL_1.get()),
				id(ModBlocks.LIMITED_BARREL_2.get()), id(ModBlocks.LIMITED_COPPER_BARREL_2.get()), id(ModBlocks.LIMITED_IRON_BARREL_2.get()), id(ModBlocks.LIMITED_GOLD_BARREL_2.get()), id(ModBlocks.LIMITED_DIAMOND_BARREL_2.get()), id(ModBlocks.LIMITED_NETHERITE_BARREL_2.get()),
				id(ModBlocks.LIMITED_BARREL_3.get()), id(ModBlocks.LIMITED_COPPER_BARREL_3.get()), id(ModBlocks.LIMITED_IRON_BARREL_3.get()), id(ModBlocks.LIMITED_GOLD_BARREL_3.get()), id(ModBlocks.LIMITED_DIAMOND_BARREL_3.get()), id(ModBlocks.LIMITED_NETHERITE_BARREL_3.get()),
				id(ModBlocks.LIMITED_BARREL_4.get()), id(ModBlocks.LIMITED_COPPER_BARREL_4.get()), id(ModBlocks.LIMITED_IRON_BARREL_4.get()), id(ModBlocks.LIMITED_GOLD_BARREL_4.get()), id(ModBlocks.LIMITED_DIAMOND_BARREL_4.get()), id(ModBlocks.LIMITED_NETHERITE_BARREL_4.get()),
				id(ModBlocks.CHEST.get()), id(ModBlocks.COPPER_CHEST.get()), id(ModBlocks.IRON_CHEST.get()), id(ModBlocks.GOLD_CHEST.get()), id(ModBlocks.DIAMOND_CHEST.get()), id(ModBlocks.NETHERITE_CHEST.get()),
				id(ModBlocks.DECORATION_TABLE.get())
		);
		builder(BlockTags.MINEABLE_WITH_PICKAXE).add(
				id(ModBlocks.SHULKER_BOX.get()), id(ModBlocks.COPPER_SHULKER_BOX.get()), id(ModBlocks.IRON_SHULKER_BOX.get()), id(ModBlocks.GOLD_SHULKER_BOX.get()), id(ModBlocks.DIAMOND_SHULKER_BOX.get()), id(ModBlocks.NETHERITE_SHULKER_BOX.get()),
				id(ModBlocks.CONTROLLER.get()), id(ModBlocks.STORAGE_LINK.get()), id(ModBlocks.STORAGE_IO.get()), id(ModBlocks.STORAGE_INPUT.get()), id(ModBlocks.STORAGE_OUTPUT.get())
		);
		builder(BlockTags.GUARDED_BY_PIGLINS).add(
				id(ModBlocks.BARREL.get()), id(ModBlocks.COPPER_BARREL.get()), id(ModBlocks.IRON_BARREL.get()), id(ModBlocks.GOLD_BARREL.get()), id(ModBlocks.DIAMOND_BARREL.get()), id(ModBlocks.NETHERITE_BARREL.get()),
				id(ModBlocks.LIMITED_BARREL_1.get()), id(ModBlocks.LIMITED_COPPER_BARREL_1.get()), id(ModBlocks.LIMITED_IRON_BARREL_1.get()), id(ModBlocks.LIMITED_GOLD_BARREL_1.get()), id(ModBlocks.LIMITED_DIAMOND_BARREL_1.get()), id(ModBlocks.LIMITED_NETHERITE_BARREL_1.get()),
				id(ModBlocks.LIMITED_BARREL_2.get()), id(ModBlocks.LIMITED_COPPER_BARREL_2.get()), id(ModBlocks.LIMITED_IRON_BARREL_2.get()), id(ModBlocks.LIMITED_GOLD_BARREL_2.get()), id(ModBlocks.LIMITED_DIAMOND_BARREL_2.get()), id(ModBlocks.LIMITED_NETHERITE_BARREL_2.get()),
				id(ModBlocks.LIMITED_BARREL_3.get()), id(ModBlocks.LIMITED_COPPER_BARREL_3.get()), id(ModBlocks.LIMITED_IRON_BARREL_3.get()), id(ModBlocks.LIMITED_GOLD_BARREL_3.get()), id(ModBlocks.LIMITED_DIAMOND_BARREL_3.get()), id(ModBlocks.LIMITED_NETHERITE_BARREL_3.get()),
				id(ModBlocks.LIMITED_BARREL_4.get()), id(ModBlocks.LIMITED_COPPER_BARREL_4.get()), id(ModBlocks.LIMITED_IRON_BARREL_4.get()), id(ModBlocks.LIMITED_GOLD_BARREL_4.get()), id(ModBlocks.LIMITED_DIAMOND_BARREL_4.get()), id(ModBlocks.LIMITED_NETHERITE_BARREL_4.get()),
				id(ModBlocks.CHEST.get()), id(ModBlocks.COPPER_CHEST.get()), id(ModBlocks.IRON_CHEST.get()), id(ModBlocks.GOLD_CHEST.get()), id(ModBlocks.DIAMOND_CHEST.get()), id(ModBlocks.NETHERITE_CHEST.get()),
				id(ModBlocks.SHULKER_BOX.get()), id(ModBlocks.COPPER_SHULKER_BOX.get()), id(ModBlocks.IRON_SHULKER_BOX.get()), id(ModBlocks.GOLD_SHULKER_BOX.get()), id(ModBlocks.DIAMOND_SHULKER_BOX.get()), id(ModBlocks.NETHERITE_SHULKER_BOX.get())
		);
		builder(ConventionalBlockTags.CHESTS).add(id(ModBlocks.CHEST.get()), id(ModBlocks.COPPER_CHEST.get()), id(ModBlocks.IRON_CHEST.get()), id(ModBlocks.GOLD_CHEST.get()), id(ModBlocks.DIAMOND_CHEST.get()), id(ModBlocks.NETHERITE_CHEST.get()));
		builder(ConventionalBlockTags.WOODEN_CHESTS).add(id(ModBlocks.CHEST.get()));
		builder(ConventionalBlockTags.BARRELS).add(id(ModBlocks.BARREL.get()), id(ModBlocks.COPPER_BARREL.get()), id(ModBlocks.IRON_BARREL.get()), id(ModBlocks.GOLD_BARREL.get()), id(ModBlocks.DIAMOND_BARREL.get()), id(ModBlocks.NETHERITE_BARREL.get()));
		builder(ConventionalBlockTags.WOODEN_BARRELS).add(id(ModBlocks.BARREL.get()));
	}

	private static BlockItemId id(Block block) {
		Identifier location = BuiltInRegistries.BLOCK.getKey(block);
		return BlockItemId.create(location, location);
	}
}
