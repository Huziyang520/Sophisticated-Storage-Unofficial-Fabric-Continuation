package net.p3pp3rf1y.sophisticatedstorage.block;

import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.*;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.p3pp3rf1y.sophisticatedcore.inventory.InventoryHandler;
import net.p3pp3rf1y.sophisticatedcore.settings.memory.MemorySettingsCategory;
import net.p3pp3rf1y.sophisticatedcore.upgrades.voiding.VoidUpgradeWrapper;
import net.p3pp3rf1y.sophisticatedcore.util.*;
import net.p3pp3rf1y.sophisticatedstorage.init.ModBlocks;

import java.util.*;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Consumer;
import java.util.function.Predicate;

public class LimitedBarrelBlockEntity extends BarrelBlockEntity implements ICountDisplay, IFillLevelDisplay {
	private static final String SLOT_COUNTS_TAG = "slotCounts";
	private static final String SLOT_FILL_LEVELS_TAG = "slotFillLevels";
	public static final Consumer<VoidUpgradeWrapper> VOID_UPGRADE_VOIDING_OVERFLOW_OF_EVERYTHING_BY_DEFAULT = voidUpgrade -> {
		voidUpgrade.getFilterLogic().setAllowByDefault(false);
		voidUpgrade.setShouldVoidOverflowDefaultOrLoadFromNbt(true);
	};
	public static final String STORAGE_TYPE = "limited_barrel";
	private long lastDepositTime = -100;

	private final List<Integer> slotCounts = new ArrayList<>();
	private final List<Float> slotFillLevels = new ArrayList<>();
	private Map<Integer, DyeColor> slotColors = new HashMap<>();
	private boolean showCounts = true;
	private boolean showFillLevels = false;
	private boolean useLightInFrontForFrontRender = true;

	public LimitedBarrelBlockEntity(BlockPos pos, BlockState state) {
		super(pos, state, ModBlocks.LIMITED_BARREL_BLOCK_ENTITY_TYPE.get());
		registerUpgradeDefaults();
		registerClientNotificationOnCountChange();
	}

	public void setUseLightInFrontForFrontRender(boolean useLightInFrontForFrontRender) {
		this.useLightInFrontForFrontRender = useLightInFrontForFrontRender;
	}

	public boolean shouldUseLightInFrontForFrontRender() {
		return useLightInFrontForFrontRender;
	}

	private void registerUpgradeDefaults() {
		getStorageWrapper().registerUpgradeDefaultsHandler(VoidUpgradeWrapper.class, VOID_UPGRADE_VOIDING_OVERFLOW_OF_EVERYTHING_BY_DEFAULT);
	}

	private void registerClientNotificationOnCountChange() {
		getStorageWrapper().getInventoryHandler().addListener(slot -> WorldHelper.notifyBlockUpdate(this));
	}

	@Override
	protected void onUpgradeCachesInvalidated() {
		super.onUpgradeCachesInvalidated();
		registerClientNotificationOnCountChange();
	}

	@Override
	public boolean shouldShowCounts() {
		return showCounts;
	}

	@Override
	public boolean memorizesItemsWhenLocked() {
		return true;
	}

	@Override
	public boolean allowsEmptySlotsMatchingItemInsertsWhenLocked() {
		return false;
	}

	@Override
	public void toggleCountVisibility() {
		showCounts = !showCounts;
		setChanged();
		WorldHelper.notifyBlockUpdate(this);
	}

	@Override
	public List<Integer> getSlotCounts() {
		return slotCounts;
	}

	@Override
	public List<Float> getSlotFillLevels() {
		return slotFillLevels;
	}

	@Override
	public float getSlotFillPercentage(int slot) {
		return slot > -1 && slot < slotFillLevels.size() ? slotFillLevels.get(slot) : 0;
	}

	@Override
	public boolean shouldShowFillLevels() {
		return showFillLevels;
	}

	@Override
	public void toggleFillLevelVisibility() {
		showFillLevels = !showFillLevels;
		setChanged();
		WorldHelper.notifyBlockUpdate(this);
	}

	public boolean applyDye(int slot, ItemStack dyeStack, DyeColor dyeColor, boolean applyToAll) {
		if (slot < 0 || slot >= getStorageWrapper().getInventoryHandler().getSlotCount()) {
			return false;
		}

		StorageWrapper storageWrapper = getStorageWrapper();
		InventoryHandler invHandler = storageWrapper.getInventoryHandler();
		if (applyToAll) {
			boolean success = false;
			for (int i = 0; i < invHandler.getSlotCount(); i++) {
				success |= applyDye(i, dyeColor, invHandler);
			}
			if (!success) {
				return false;
			}
		} else {
			if (!applyDye(slot, dyeColor, invHandler)) {
				return false;
			}
		}
		setChanged();

		dyeStack.shrink(1);

		WorldHelper.notifyBlockUpdate(this);

		return true;
	}

	private boolean applyDye(int slot, DyeColor dyeColor, InventoryHandler invHandler) {
		ItemStack stackInSlot = invHandler.getStackInSlot(slot);
		if (stackInSlot.isEmpty() || dyeColor.equals(slotColors.get(slot))) {
			return false;
		}

		slotColors.put(slot, dyeColor);
		return true;
	}

	public int getSlotColor(int slot) {
		return slotColors.getOrDefault(slot, DyeColor.WHITE).getTextColor();
	}

	public boolean depositItem(Player player, InteractionHand hand, ItemStack stackInHand, int slot) {
		//noinspection ConstantConditions
		long gameTime = getLevel().getGameTime();
		boolean doubleClick = gameTime - lastDepositTime < 10;
		lastDepositTime = gameTime;

		StorageWrapper storageWrapper = getStorageWrapper();
		InventoryHandler invHandler = storageWrapper.getInventoryHandler();
		ItemStack stackInSlot = invHandler.getStackInSlot(slot);

		MemorySettingsCategory memorySettings = getStorageWrapper().getSettingsHandler().getTypeCategory(MemorySettingsCategory.class);

		if (doubleClick) {
			return depositFromAllOfPlayersInventory(player, slot, invHandler, stackInSlot, memorySettings);
		}

		if (stackInSlot.isEmpty()) {
			if (invHandler.isItemValid(slot, stackInHand, player)) {
				int stackLimit = invHandler.getStackLimit(slot, stackInHand);
				invHandler.setStackInSlot(slot, stackInHand.split(stackLimit));
				if (isLocked()) {
					memorySettings.selectSlot(slot);
				}
				if (stackInHand.isEmpty()) {
					player.setItemInHand(hand, ItemStack.EMPTY);
				}
				return true;
			}
		} else {
			ItemStack result = invHandler.insertItemOnlyToSlot(slot, stackInHand, true);
			if (result.getCount() != stackInHand.getCount()) {
				result = invHandler.insertItemOnlyToSlot(slot, stackInHand, false);
				if (isLocked()) {
					memorySettings.selectSlot(slot);
				}
				player.setItemInHand(hand, result);
				return true;
			}
		}

		return false;
	}

	private boolean depositFromAllOfPlayersInventory(Player player, int slot, InventoryHandler invHandler, ItemStack stackInSlot, MemorySettingsCategory memorySettings) {
		AtomicBoolean success = new AtomicBoolean(false);
		Predicate<ItemStack> memoryItemMatches = itemStack -> memorySettings.isSlotSelected(slot) && memorySettings.matchesFilter(slot, itemStack);
		CapabilityHelper.runOnItemHandler(player, inventoryHandler -> InventoryHelper.iterate(inventoryHandler, (playerSlot, playerStack) -> {
			if ((stackInSlot.isEmpty() && (memoryItemMatches.test(playerStack) || invHandler.isFilterItem(playerStack.getItem())) || (!playerStack.isEmpty() && ItemStack.isSameItemSameComponents(stackInSlot, playerStack)))) {

				ItemStack result = invHandler.insertItemOnlyToSlot(slot, playerStack, true);
				if (result.getCount() < playerStack.getCount()) {
					ItemStack extracted = inventoryHandler.extractItem(playerSlot, playerStack.getCount() - result.getCount(), true);
					if (!extracted.isEmpty()) {
						invHandler.insertItemOnlyToSlot(slot, inventoryHandler.extractItem(playerSlot, extracted.getCount(), false), false);
						success.set(true);
					}
				}
			}
		}));
		return success.get();
	}

	boolean tryToTakeItem(Player player, int slot) {
		InventoryHandler inventoryHandler = getStorageWrapper().getInventoryHandler();
		ItemStack stackInSlot = inventoryHandler.getStackInSlot(slot);
		if (stackInSlot.isEmpty()) {
			return false;
		}

		int countToTake = player.isShiftKeyDown() ? Math.min(stackInSlot.getMaxStackSize(), stackInSlot.getCount()) : 1;
		ItemStack stackTaken = inventoryHandler.extractItem(slot, countToTake, false);

		if (player.getInventory().add(stackTaken)) {
			//noinspection ConstantConditions
			getLevel().playSound(null, getBlockPos(), SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS, .2f, (RandHelper.getRandomMinusOneToOne(getLevel().getRandom()) * .7f + 1) * 2);
		} else {
			player.drop(stackTaken, false, net.minecraft.util.Prediction.PREDICTED);
		}
		return true;
	}

	@Override
	void updateOpenBlockState(BlockState state, boolean open) {
		//noop
	}

	@Override
	public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
		CompoundTag updateTag = super.getUpdateTag(registries);
		int[] counts = new int[getStorageWrapper().getInventoryHandler().getSlotCount()];
		ListTag sfl = new ListTag();
		InventoryHelper.iterate(getStorageWrapper().getInventoryHandler(), (slot, stack) -> {
			counts[slot] = stack.getCount();
			sfl.add(slot, FloatTag.valueOf(stack.getCount() / (float) getStorageWrapper().getInventoryHandler().getStackLimit(slot, stack)));
		});
		updateTag.putIntArray(SLOT_COUNTS_TAG, counts);
		updateTag.put(SLOT_FILL_LEVELS_TAG, sfl);
		return updateTag;
	}

	@Override
	public void loadSynchronizedData(ValueInput input) {
		super.loadSynchronizedData(input);
		input.getIntArray(SLOT_COUNTS_TAG).ifPresent(countsArray -> {
			if (slotCounts.size() != countsArray.length) {
				slotCounts.clear();
				for (int i = 0; i < countsArray.length; i++) {
					slotCounts.add(i, countsArray[i]);
				}
			} else {
				for (int i = 0; i < countsArray.length; i++) {
					slotCounts.set(i, countsArray[i]);
				}
			}
		});
		input.read(SLOT_FILL_LEVELS_TAG, Codec.FLOAT.listOf()).ifPresent(fillLevelsList -> {
			if (slotFillLevels.size() != fillLevelsList.size()) {
				slotFillLevels.clear();
				for (int i = 0; i < fillLevelsList.size(); i++) {
					slotFillLevels.add(i, fillLevelsList.get(i));
				}
			} else {
				for (int i = 0; i < fillLevelsList.size(); i++) {
					slotFillLevels.set(i, fillLevelsList.get(i));
				}
			}
		});
		showCounts = input.getBooleanOr("showCounts", true);
		showFillLevels = input.getBooleanOr("showFillLevels", false);
		CompoundTag tag = new CompoundTag();
		input.read("slotColors", CompoundTag.CODEC).ifPresent(slotColorsTag -> tag.put("slotColors", slotColorsTag));
		slotColors = NBTHelper.getMap(tag, "slotColors", Integer::valueOf, (tagName, t) -> t.asInt().map(DyeColor::byId)).orElseGet(HashMap::new);
	}

	@Override
	protected void saveSynchronizedData(ValueOutput output) {
		super.saveSynchronizedData(output);
		if (!showCounts) {
			output.putBoolean("showCounts", false);
		}
		if (showFillLevels) {
			output.putBoolean("showFillLevels", true);
		}
		if (!slotColors.isEmpty()) {
			CompoundTag tag = new CompoundTag();
			NBTHelper.putMap(tag, "slotColors", slotColors, String::valueOf, color -> IntTag.valueOf(color.getId()));
			output.store("slotColors", CompoundTag.CODEC, tag.getCompoundOrEmpty("slotColors"));
		}
	}

	@Override
	protected String getStorageType() {
		return STORAGE_TYPE;
	}
}
