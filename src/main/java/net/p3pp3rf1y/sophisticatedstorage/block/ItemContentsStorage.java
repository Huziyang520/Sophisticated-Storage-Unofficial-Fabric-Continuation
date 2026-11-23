package net.p3pp3rf1y.sophisticatedstorage.block;

import com.mojang.serialization.Codec;
import net.minecraft.SharedConstants;
import net.minecraft.core.UUIDUtil;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.IntArrayTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraft.world.level.storage.SavedDataStorage;
import net.p3pp3rf1y.sophisticatedcore.SophisticatedCore;
import net.p3pp3rf1y.sophisticatedstorage.SophisticatedStorage;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class ItemContentsStorage extends SavedData {
	/**
	 * 26.3 persists saved data through a codec instead of {@code save}/{@code load}.
	 * The tag layout stays identical so the legacy file can be read straight into the codec.
	 */
	private static final Codec<ItemContentsStorage> CODEC = CompoundTag.CODEC.xmap(
			ItemContentsStorage::load,
			ItemContentsStorage::save);

	private static final SavedDataType<ItemContentsStorage> TYPE = new SavedDataType<>(
			SophisticatedStorage.getRL("item_contents"),
			ItemContentsStorage::new,
			CODEC,
			DataFixTypes.LEVEL);

	private final Map<UUID, CompoundTag> storageContents = new HashMap<>();
	private static final ItemContentsStorage clientStorageCopy = new ItemContentsStorage();

	private ItemContentsStorage() {
	}

	public static ItemContentsStorage get() {
		if (SophisticatedCore.isLogicalServerThread()) {
			MinecraftServer server = SophisticatedCore.getCurrentServer();
			if (server != null) {
				ServerLevel overworld = server.getLevel(Level.OVERWORLD);
				//noinspection ConstantConditions - by this time overworld is loaded
				SavedDataStorage storage = overworld.getDataStorage();
				ItemContentsStorage cached = storage.get(TYPE);
				if (cached != null) {
					return cached;
				}
				ItemContentsStorage migrated = readLegacyStorage(storage, server);
				if (migrated != null) {
					storage.set(TYPE, migrated);
					return migrated;
				}
				return storage.computeIfAbsent(TYPE);
			}
		}
		return clientStorageCopy;
	}

	/**
	 * The 1.21.1 build stored this map at {@code data/sophisticatedstorage.dat}; keeping the contents
	 * means reading that file once and publishing it under the new id.
	 */
	private static ItemContentsStorage readLegacyStorage(SavedDataStorage storage, MinecraftServer server) {
		Path dataDir = server.getWorldPath(LevelResource.DATA);
		Path currentFile = dataDir.resolve(SophisticatedStorage.MOD_ID).resolve("item_contents.dat");
		Path legacyFile = dataDir.resolve(SophisticatedStorage.MOD_ID + ".dat");
		if (Files.exists(currentFile) || !Files.exists(legacyFile)) {
			return null;
		}
		try {
			CompoundTag root = storage.readTagFromDisk(legacyFile, DataFixTypes.LEVEL,
					SharedConstants.getCurrentVersion().dataVersion().version());
			CompoundTag payload = root.getCompoundOrEmpty("data");
			CompoundTag source = payload.isEmpty() ? root : payload;
			return CODEC.parse(NbtOps.INSTANCE, source).resultOrPartial(
					error -> SophisticatedStorage.LOGGER.error("Failed to migrate storage contents: {}", error)).orElse(null);
		} catch (Exception e) {
			SophisticatedStorage.LOGGER.error("Failed to migrate storage contents", e);
			return null;
		}
	}

	private static ItemContentsStorage load(CompoundTag nbt) {
		ItemContentsStorage storage = new ItemContentsStorage();
		readStorageContents(nbt, storage);
		return storage;
	}

	private static void readStorageContents(CompoundTag nbt, ItemContentsStorage storage) {
		ListTag storageContents = nbt.getListOrEmpty(nbt.contains("shulkerBoxContents") ? "shulkerBoxContents" : "storageContents");
		for (int i = 0; i < storageContents.size(); i++) {
			CompoundTag uuidContentsPair = storageContents.getCompoundOrEmpty(i);
			UUID uuid = UUIDUtil.uuidFromIntArray(uuidContentsPair.getIntArray("uuid").orElseThrow(() -> new IllegalArgumentException("Missing storage uuid")));
			CompoundTag contents = uuidContentsPair.getCompoundOrEmpty("contents");
			storage.storageContents.put(uuid, contents);
		}
	}

	private static CompoundTag save(ItemContentsStorage storage) {
		CompoundTag ret = new CompoundTag();
		storage.writeStorageContents(ret);
		return ret;
	}

	private void writeStorageContents(CompoundTag ret) {
		ListTag storageContentsNbt = new ListTag();
		for (Map.Entry<UUID, CompoundTag> entry : storageContents.entrySet()) {
			CompoundTag uuidContentsPair = new CompoundTag();
			uuidContentsPair.put("uuid", new IntArrayTag(UUIDUtil.uuidToIntArray(entry.getKey())));
			uuidContentsPair.put("contents", entry.getValue());
			storageContentsNbt.add(uuidContentsPair);
		}
		ret.put("storageContents", storageContentsNbt);
	}

	public CompoundTag getOrCreateStorageContents(UUID storageUuid) {
		return storageContents.computeIfAbsent(storageUuid, uuid -> {
			setDirty();
			return new CompoundTag();
		});
	}

	public void removeStorageContents(UUID storageUuid) {
		storageContents.remove(storageUuid);
		setDirty();
	}

	public void setStorageContents(UUID storageUuid, CompoundTag contents) {
		storageContents.put(storageUuid, contents);
		setDirty();
	}
}
