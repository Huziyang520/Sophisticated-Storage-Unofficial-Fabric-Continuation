package net.p3pp3rf1y.sophisticatedstorage.client.render;

import com.mojang.math.Quadrant;
import net.fabricmc.fabric.api.client.model.loading.v1.BlockStateResolver;
import net.fabricmc.fabric.api.client.model.loading.v1.ModelLoadingPlugin;
import net.minecraft.client.renderer.block.dispatch.Variant;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.p3pp3rf1y.sophisticatedstorage.SophisticatedStorage;
import net.p3pp3rf1y.sophisticatedstorage.block.BarrelBlock;
import net.p3pp3rf1y.sophisticatedstorage.block.LimitedBarrelBlock;
import net.p3pp3rf1y.sophisticatedstorage.block.VerticalFacing;
import net.p3pp3rf1y.sophisticatedstorage.init.ModBlocks;

import java.util.function.Supplier;

public final class BarrelBlockStateModelResolver implements BlockStateResolver {
	private static final Quadrant R0 = Quadrant.R0;
	private static final Quadrant R90 = Quadrant.R90;
	private static final Quadrant R180 = Quadrant.R180;
	private static final Quadrant R270 = Quadrant.R270;

	private final boolean limited;

	private BarrelBlockStateModelResolver(boolean limited) {
		this.limited = limited;
	}

	public static void register(ModelLoadingPlugin.Context context) {
		for (Supplier<? extends BarrelBlock> barrel : ModBlocks.BARRELS) {
			register(context, barrel.get(), new BarrelBlockStateModelResolver(false));
		}
		for (Supplier<? extends BarrelBlock> barrel : ModBlocks.LIMITED_BARRELS) {
			register(context, barrel.get(), new BarrelBlockStateModelResolver(true));
		}
	}

	private static void register(ModelLoadingPlugin.Context context, Block block, BarrelBlockStateModelResolver resolver) {
		context.registerBlockStateResolver(block, resolver);
	}

	@Override
	public void resolveBlockStates(Context context) {
		Block block = context.block();
		for (BlockState state : block.getStateDefinition().getPossibleStates()) {
			context.setModel(state, new BarrelUnbakedModelBase.UnbakedBlockStateModel(createVariant(block, state)));
		}
	}

	private Variant createVariant(Block block, BlockState state) {
		String name = net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(block).getPath();
		boolean flatTop = state.hasProperty(BarrelBlock.FLAT_TOP) && state.getValue(BarrelBlock.FLAT_TOP);
		Identifier modelLocation = SophisticatedStorage.getIdentifier("block/" + (flatTop ? "flat/" : "") + name);

		Quadrant x;
		Quadrant y;
		if (limited) {
			Direction horizontal = state.getValue(LimitedBarrelBlock.HORIZONTAL_FACING);
			VerticalFacing vertical = state.getValue(LimitedBarrelBlock.VERTICAL_FACING);
			x = vertical == VerticalFacing.DOWN ? R180 : vertical == VerticalFacing.UP ? R0 : R90;
			y = horizontalY(horizontal);
		} else {
			Direction facing = state.getValue(BarrelBlock.FACING);
			if (facing == Direction.DOWN) {
				x = R180;
				y = R0;
			} else if (facing == Direction.UP) {
				x = R0;
				y = R0;
			} else {
				x = R90;
				y = horizontalY(facing);
			}
		}

		return new Variant(modelLocation, new Variant.SimpleModelState(x, y, R0, false));
	}

	private static Quadrant horizontalY(Direction direction) {
		return switch (direction) {
			case EAST -> R90;
			case SOUTH -> R180;
			case WEST -> R270;
			default -> R0;
		};
	}
}
