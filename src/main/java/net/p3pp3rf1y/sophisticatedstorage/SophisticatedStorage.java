package net.p3pp3rf1y.sophisticatedstorage;

import fuzs.forgeconfigapiport.fabric.api.v5.ConfigRegistry;
import net.fabricmc.api.ModInitializer;
import net.minecraft.resources.Identifier;
import net.neoforged.fml.config.ModConfig;
import net.p3pp3rf1y.sophisticatedcore.compat.CompatRegistry;
import net.p3pp3rf1y.sophisticatedstorage.common.CommonEventHandler;
import net.p3pp3rf1y.sophisticatedstorage.init.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class SophisticatedStorage implements ModInitializer {
	public static final String MOD_ID = "sophisticatedstorage";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);
	private final CommonEventHandler commonEventHandler = new CommonEventHandler();

	@SuppressWarnings("java:S1118") //needs to be public for mod to work
	public SophisticatedStorage() {
	}

	@Override
	public void onInitialize() {
		ConfigRegistry.INSTANCE.register(MOD_ID, ModConfig.Type.SERVER, Config.SERVER_SPEC);
		ConfigRegistry.INSTANCE.register(MOD_ID, ModConfig.Type.CLIENT, Config.CLIENT_SPEC);
		ConfigRegistry.INSTANCE.register(MOD_ID, ModConfig.Type.COMMON, Config.COMMON_SPEC);
		Config.SERVER.initListeners();
		commonEventHandler.registerHandlers();
		ModCompat.register();
		CompatRegistry.getRegistry(MOD_ID).initCompats();
		ModBlocks.registerHandlers();
		ModItems.registerHandlers();
		ModPayloads.registerPayloads();
		SophisticatedStorage.setup();
		ModParticles.registerParticles();

		CompatRegistry.getRegistry(MOD_ID).setupCompats();
	}

	private static void setup() {
		ModBlocks.registerDispenseBehavior();
		ModBlocks.registerCauldronInteractions();
	}

	public static Identifier getRL(String regName) {
		return Identifier.parse(getRegistryName(regName));
	}

	public static Identifier getIdentifier(String path) {
		return getRL(path);
	}

	public static String getRegistryName(String regName) {
		return MOD_ID + ":" + regName;
	}
}
