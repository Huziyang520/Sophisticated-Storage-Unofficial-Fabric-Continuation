package net.p3pp3rf1y.sophisticatedstorage.client.render;

import net.fabricmc.fabric.api.client.model.loading.v1.BlockStateResolver;
import net.fabricmc.fabric.api.client.model.loading.v1.ModelLoadingPlugin;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.p3pp3rf1y.sophisticatedstorage.init.ModBlocks;

import java.util.function.Supplier;

public final class StaticStorageModelResolver implements BlockStateResolver {
	private final boolean chest;

	private StaticStorageModelResolver(boolean chest) {
		this.chest = chest;
	}

	public static void register(ModelLoadingPlugin.Context context) {
		for (Supplier<? extends Block> block : ModBlocks.CHESTS) {
			context.registerBlockStateResolver(block.get(), new StaticStorageModelResolver(true));
		}
		for (Supplier<? extends Block> block : ModBlocks.SHULKER_BOXES) {
			context.registerBlockStateResolver(block.get(), new StaticStorageModelResolver(false));
		}
	}

	@Override
	public void resolveBlockStates(Context context) {
		for (BlockState state : context.block().getStateDefinition().getPossibleStates()) {
			context.setModel(state, chest ? new ChestBlockStateModel.Unbaked() : new ShulkerBoxBlockStateModel.Unbaked());
		}
	}
}
