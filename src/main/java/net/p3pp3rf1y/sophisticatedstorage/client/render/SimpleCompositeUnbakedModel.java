package net.p3pp3rf1y.sophisticatedstorage.client.render;

import com.google.common.collect.ImmutableMap;
import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonPrimitive;
import com.mojang.datafixers.util.Either;
import net.minecraft.client.renderer.block.dispatch.ModelState;
import net.minecraft.client.resources.model.ModelBaker;
import net.minecraft.client.resources.model.ModelDebugName;
import net.minecraft.client.resources.model.ResolvableModel;
import net.minecraft.client.resources.model.ResolvedModel;
import net.minecraft.client.resources.model.UnbakedModel;
import net.minecraft.client.resources.model.cuboid.CuboidModel;
import net.minecraft.client.resources.model.cuboid.CuboidModelElement;
import net.minecraft.client.resources.model.cuboid.UnbakedCuboidGeometry;
import net.minecraft.client.resources.model.geometry.QuadCollection;
import net.minecraft.client.resources.model.geometry.UnbakedGeometry;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.client.resources.model.sprite.TextureSlots;
import net.minecraft.resources.Identifier;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class SimpleCompositeUnbakedModel implements UnbakedModel, ResolvableModel {
	private final ImmutableMap<String, Either<Identifier, UnbakedModel>> children;
	@Nullable
	private final Identifier parent;
	private final TextureSlots.Data textureSlots;

	private SimpleCompositeUnbakedModel(ImmutableMap<String, Either<Identifier, UnbakedModel>> children, @Nullable Identifier parent,
			TextureSlots.Data textureSlots) {
		this.children = children;
		this.parent = parent;
		this.textureSlots = textureSlots;
	}

	@Nullable
	@Override
	public Identifier parent() {
		return parent;
	}

	@Override
	public TextureSlots.Data textureSlots() {
		return textureSlots;
	}

	@Override
	public UnbakedGeometry geometry() {
		return new SimpleCompositeUnbakedGeometry(children);
	}

	public Map<String, Either<Identifier, UnbakedModel>> children() {
		return children;
	}

	@Override
	public void resolveDependencies(ResolvableModel.Resolver resolver) {
		if (parent != null) {
			resolver.markDependency(parent);
		}

		children.forEach((key, child) -> child
				.ifLeft(resolver::markDependency)
				.ifRight(inlineModel -> {
					Identifier inlineParent = inlineModel.parent();
					if (inlineParent != null) {
						resolver.markDependency(inlineParent);
					}
					if (inlineModel instanceof ResolvableModel resolvableModel) {
						resolvableModel.resolveDependencies(resolver);
					}
				}));
	}

	private static class SimpleCompositeUnbakedGeometry implements UnbakedGeometry {
		private final ImmutableMap<String, Either<Identifier, UnbakedModel>> children;

		private SimpleCompositeUnbakedGeometry(ImmutableMap<String, Either<Identifier, UnbakedModel>> children) {
			this.children = children;
		}

		@Override
		public QuadCollection bake(TextureSlots slots, ModelBaker baker, ModelState state, ModelDebugName debugName) {
			List<CuboidModelElement> allElements = new ArrayList<>();
			addAllChildElements(baker, debugName, allElements);
			return UnbakedCuboidGeometry.bake(allElements, slots, baker, state, debugName);
		}

		private void addAllChildElements(ModelBaker baker, ModelDebugName debugName, List<CuboidModelElement> elements) {
			children.forEach((key, value) -> value.ifLeft(modelLocation -> addModelElements(baker, debugName, elements, baker.getModel(modelLocation)))
					.ifRight(inlineModel -> {
						if (inlineModel instanceof CuboidModel cuboidModel && cuboidModel.geometry() instanceof UnbakedCuboidGeometry geometry) {
							elements.addAll(geometry.elements());
						}
						Identifier parent = inlineModel.parent();
						if (parent != null) {
							addModelElements(baker, debugName, elements, baker.getModel(parent));
						}
					}));
		}

		private void addModelElements(ModelBaker baker, ModelDebugName debugName, List<CuboidModelElement> elements, ResolvedModel child) {
			if (child.wrapped() instanceof SimpleCompositeUnbakedModel compositeModel
					&& compositeModel.geometry() instanceof SimpleCompositeUnbakedGeometry geometry) {
				geometry.addAllChildElements(baker, debugName, elements);
			} else if (child.wrapped() instanceof CuboidModel cuboidModel && cuboidModel.geometry() instanceof UnbakedCuboidGeometry geometry) {
				elements.addAll(geometry.elements());
			}

			ResolvedModel modelParent = child.parent();
			if (modelParent != null) {
				addModelElements(baker, debugName, elements, modelParent);
			}
		}
	}

	public static final class Loader {
		public static final Loader INSTANCE = new Loader();

		private Loader() {
		}

		public SimpleCompositeUnbakedModel read(JsonObject jsonObject, JsonDeserializationContext deserializationContext) {
			ImmutableMap.Builder<String, Either<Identifier, UnbakedModel>> childrenBuilder = ImmutableMap.builder();
			readChildren(jsonObject, "parts", childrenBuilder, deserializationContext);
			ImmutableMap<String, Either<Identifier, UnbakedModel>> children = childrenBuilder.build();
			if (children.isEmpty()) {
				throw new JsonParseException("Simple Composite model requires a \"parts\" element with at least one element.");
			}

			Identifier parent = jsonObject.has("parent") ? Identifier.parse(jsonObject.get("parent").getAsString()) : null;
			ModelDependencyRegistry.record(parent);
			TextureSlots.Data.Builder textures = new TextureSlots.Data.Builder();
			if (jsonObject.has("textures")) {
				JsonObject texturesJson = jsonObject.getAsJsonObject("textures");
				for (Map.Entry<String, JsonElement> entry : texturesJson.entrySet()) {
					if (!entry.getValue().isJsonPrimitive()) {
						continue;
					}
					String texture = entry.getValue().getAsString();
					if (texture.startsWith("#")) {
						textures.addReference(entry.getKey(), texture.substring(1));
					} else {
						textures.addTexture(entry.getKey(), new Material(Identifier.parse(texture)));
					}
				}
			}

			return new SimpleCompositeUnbakedModel(children, parent, textures.build());
		}

		private static void readChildren(JsonObject jsonObject, String name, ImmutableMap.Builder<String, Either<Identifier, UnbakedModel>> children,
				JsonDeserializationContext context) {
			if (jsonObject.has(name)) {
				JsonObject childrenJsonObject = jsonObject.getAsJsonObject(name);

				for (Map.Entry<String, JsonElement> entry : childrenJsonObject.entrySet()) {
					JsonElement jsonElement = entry.getValue();
					Either<Identifier, UnbakedModel> child = switch (jsonElement) {
						case JsonPrimitive reference -> {
							Identifier referenceLocation = Identifier.parse(reference.getAsString());
							ModelDependencyRegistry.record(referenceLocation);
							yield Either.left(referenceLocation);
						}
						case JsonObject inline -> {
							UnbakedModel inlineModel = context.deserialize(inline, UnbakedModel.class);
							ModelDependencyRegistry.record(inlineModel.parent());
							yield Either.right(inlineModel);
						}
						default -> throw new IllegalArgumentException("Invalid composite child " + entry.getKey());
					};

					children.put(entry.getKey(), child);
				}
			}
		}
	}
}
