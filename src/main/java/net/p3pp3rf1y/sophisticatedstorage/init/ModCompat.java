package net.p3pp3rf1y.sophisticatedstorage.init;

import net.p3pp3rf1y.sophisticatedcore.compat.CompatInfo;
import net.p3pp3rf1y.sophisticatedcore.compat.CompatRegistry;
import net.p3pp3rf1y.sophisticatedstorage.SophisticatedStorage;
import net.p3pp3rf1y.sophisticatedstorage.compat.sb.SBCompat;

public class ModCompat {
	private static final String SB_MOD_ID = "sophisticatedbackpacks";
	private ModCompat() {
	}

	public static void register() {
		// Chipped / Litematica / Tom's Storage have no 26.3 Fabric build; their packages are parked until they do.
		CompatRegistry.getRegistry(SophisticatedStorage.MOD_ID).registerCompat(new CompatInfo(SB_MOD_ID, null), () -> new SBCompat());
	}
}
