package net.p3pp3rf1y.sophisticatedstorage.client.render;

import net.minecraft.client.resources.model.ResolvableModel;
import net.minecraft.resources.Identifier;
import org.jspecify.annotations.Nullable;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Collects barrel part models while model JSONs are deserialized so that the roots referencing them can mark them all
 * as dependencies; the model loader only walks dependencies declared by the roots themselves.
 */
final class ModelDependencyRegistry {
	private static final Set<Identifier> DEPENDENCIES = ConcurrentHashMap.newKeySet();

	private ModelDependencyRegistry() {
	}

	static void record(@Nullable Identifier location) {
		if (location != null) {
			DEPENDENCIES.add(location);
		}
	}

	static void markAll(ResolvableModel.Resolver resolver) {
		DEPENDENCIES.forEach(resolver::markDependency);
	}
}
