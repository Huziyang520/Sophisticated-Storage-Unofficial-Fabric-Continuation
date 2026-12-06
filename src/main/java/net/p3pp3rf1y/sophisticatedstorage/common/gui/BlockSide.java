package net.p3pp3rf1y.sophisticatedstorage.common.gui;

import com.google.common.collect.ImmutableMap;
import net.minecraft.core.Direction;
import net.minecraft.util.StringRepresentable;
import net.p3pp3rf1y.sophisticatedstorage.block.VerticalFacing;

import java.util.Map;

public enum BlockSide implements StringRepresentable {
	TOP("top"),
	BOTTOM("bottom"),
	FRONT("front"),
	BACK("back"),
	LEFT("left"),
	RIGHT("right");

	private final String name;

	BlockSide(String name) {
		this.name = name;
	}

	@Override
	public String getSerializedName() {
		return name;
	}

	private static final Map<String, BlockSide> NAME_VALUES;

	static {
		ImmutableMap.Builder<String, BlockSide> builder = new ImmutableMap.Builder<>();
		for (BlockSide value : BlockSide.values()) {
			builder.put(value.getSerializedName(), value);
		}
		NAME_VALUES = builder.build();
	}

	public static BlockSide fromName(String name) {
		return NAME_VALUES.getOrDefault(name, FRONT);
	}

	public static BlockSide fromDirection(Direction direction, Direction baseHorizontalDirection, VerticalFacing baseVerticalFacing) {
		if (direction == baseHorizontalDirection.getClockWise()) {
			return LEFT;
		} else if (direction == baseHorizontalDirection.getCounterClockWise()) {
			return RIGHT;
		}

		if (baseVerticalFacing == VerticalFacing.NO) {
			if (direction == Direction.UP) {
				return TOP;
			} else if (direction == Direction.DOWN) {
				return BOTTOM;
			} else if (direction == baseHorizontalDirection) {
				return FRONT;
			} else if (direction == baseHorizontalDirection.getOpposite()) {
				return BACK;
			}
		}

		if (direction == baseVerticalFacing.getDirection()) {
			return FRONT;
		} else if (direction == baseVerticalFacing.getDirection().getOpposite()) {
			return BACK;
		}

		if (baseVerticalFacing == VerticalFacing.UP) {
			if (direction == baseHorizontalDirection) {
				return BOTTOM;
			} else if (direction == baseHorizontalDirection.getOpposite()) {
				return TOP;
			}
		}

		if (direction == baseHorizontalDirection) {
			return TOP;
		}
		return BOTTOM;
	}

	public Direction toDirection(Direction baseHorizontalDirection, VerticalFacing baseVerticalFacing) {
		// TOP/BOTTOM are anchored to the world's up/down so the advanced hopper's default faces are
		// always up (input) and down (output), independent of how the storage block is rotated.
		return switch (this) {
			case TOP -> Direction.UP;
			case BOTTOM -> Direction.DOWN;
			case FRONT -> baseHorizontalDirection;
			case BACK -> baseHorizontalDirection.getOpposite();
			case LEFT -> baseHorizontalDirection.getAxis() == Direction.Axis.Y ? Direction.EAST : baseHorizontalDirection.getClockWise();
			case RIGHT -> baseHorizontalDirection.getAxis() == Direction.Axis.Y ? Direction.WEST : baseHorizontalDirection.getCounterClockWise();
		};
	}
}
