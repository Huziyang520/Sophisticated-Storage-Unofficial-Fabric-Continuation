package net.p3pp3rf1y.sophisticatedstorage.client.init;

import net.fabricmc.fabric.api.client.rendering.v1.BlockColorRegistry;
import net.minecraft.client.color.block.BlockTintSource;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.p3pp3rf1y.sophisticatedcore.util.WorldHelper;
import net.p3pp3rf1y.sophisticatedstorage.block.StorageBlockEntity;
import net.p3pp3rf1y.sophisticatedstorage.init.ModBlocks;

import java.util.ArrayList;
import java.util.List;

public class ModBlockColors {
	private static final BlockTintSource MAIN_COLOR_TINT = new BlockTintSource() {
		@Override
		public int color(BlockState state) {
			return -1;
		}

		@Override
		public int colorInWorld(BlockState state, BlockAndTintGetter level, BlockPos pos) {
			return WorldHelper.getBlockEntity(level, pos, StorageBlockEntity.class)
					.map(be -> be.getStorageWrapper().getMainColor())
					.orElse(-1);
		}

		@Override
		public int colorAsTerrainParticle(BlockState state, BlockAndTintGetter level, BlockPos pos) {
			return colorInWorld(state, level, pos);
		}
	};

	private ModBlockColors() {
	}

	public static void registerBlockColorHandlers() {
		List<Block> blocks = new ArrayList<>();
		ModBlocks.ALL_BARRELS.forEach(barrel -> blocks.add(barrel.get()));
		ModBlocks.CHESTS.forEach(chest -> blocks.add(chest.get()));
		ModBlocks.SHULKER_BOXES.forEach(shulkerBox -> blocks.add(shulkerBox.get()));
		BlockColorRegistry.register(List.of(MAIN_COLOR_TINT), blocks.toArray(Block[]::new));
	}
}
