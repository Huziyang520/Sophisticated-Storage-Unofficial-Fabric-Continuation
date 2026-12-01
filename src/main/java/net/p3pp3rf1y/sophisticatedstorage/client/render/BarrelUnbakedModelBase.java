package net.p3pp3rf1y.sophisticatedstorage.client.render;

import com.google.common.collect.ImmutableMap;
import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.minecraft.client.renderer.block.dispatch.BlockModelRotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.renderer.block.dispatch.ModelState;
import net.minecraft.client.renderer.block.dispatch.Variant;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.ModelBaker;
import net.minecraft.client.resources.model.ModelDebugName;
import net.minecraft.client.resources.model.ResolvableModel;
import net.minecraft.client.resources.model.ResolvedModel;
import net.minecraft.client.resources.model.UnbakedModel;
import net.minecraft.client.resources.model.cuboid.UnbakedCuboidGeometry;
import net.minecraft.client.resources.model.geometry.QuadCollection;
import net.minecraft.client.resources.model.geometry.UnbakedGeometry;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.client.resources.model.sprite.TextureSlots;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.p3pp3rf1y.sophisticatedstorage.SophisticatedStorage;
import net.p3pp3rf1y.sophisticatedstorage.block.WoodStorageBlockBase;
import org.joml.Matrix4fc;
import org.jspecify.annotations.Nullable;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

public abstract class BarrelUnbakedModelBase implements UnbakedModel {
	private static final Map<BakedPartKey, QuadCollection> BAKED_PART_MODELS = new ConcurrentHashMap<>();
	private static final String REFERENCE_PREFIX = "reference/";

	public static void invalidateCache() {
		BAKED_PART_MODELS.clear();
	}

	private final Map<String, Map<BarrelModelPart, BarrelModelPartDefinition>> woodModelPartDefinitions;

	@Nullable
	private final Identifier parentLocation;

	private final Map<DynamicBarrelBakingData.DynamicPart, Identifier> dynamicPartModels;
	private final Map<String, Map<BarrelModelPart, BarrelModelPartDefinition>> woodPartitionedModelPartDefinitions;

	protected BarrelUnbakedModelBase(@Nullable Identifier parentLocation, Map<String, Map<BarrelModelPart, BarrelModelPartDefinition>> woodModelPartDefinitions,
			Map<DynamicBarrelBakingData.DynamicPart, Identifier> dynamicPartModels,
			Map<String, Map<BarrelModelPart, BarrelModelPartDefinition>> woodPartitionedModelPartDefinitions) {
		this.parentLocation = parentLocation;
		this.woodModelPartDefinitions = woodModelPartDefinitions;
		this.dynamicPartModels = dynamicPartModels;
		this.woodPartitionedModelPartDefinitions = woodPartitionedModelPartDefinitions;
	}

	@Nullable
	@Override
	public Identifier parent() {
		return parentLocation;
	}

	private void copyAndResolveTextures(Map<String, Map<BarrelModelPart, BarrelModelPartDefinition>> woodOverrides,
			Map<String, Map<BarrelModelPart, BarrelModelPartDefinition>> partitionedWoodOverrides) {
		copyTextures(woodOverrides, partitionedWoodOverrides);
		resolveTextureReferences(partitionedWoodOverrides);
	}

	private static void resolveTextureReferences(Map<String, Map<BarrelModelPart, BarrelModelPartDefinition>> partitionedWoodOverrides) {
		partitionedWoodOverrides.values().forEach(partDefinitions -> partDefinitions.values().forEach(definition -> {
			Map<String, Material> replacements = new HashMap<>();
			definition.textures.forEach((key, value) -> {
				String path = value.sprite().getPath();
				if (value.sprite().getNamespace().equals("minecraft") && path.startsWith(REFERENCE_PREFIX)) {
					String referredTextureName = path.substring(REFERENCE_PREFIX.length());
					if (definition.textures().containsKey(referredTextureName)) {
						replacements.put(key, definition.textures.get(referredTextureName));
					}
				}
			});
			definition.textures.putAll(replacements);
		}));
	}

	private static void copyTextures(Map<String, Map<BarrelModelPart, BarrelModelPartDefinition>> woodOverrides,
			Map<String, Map<BarrelModelPart, BarrelModelPartDefinition>> partitionedWoodOverrides) {
		woodOverrides.forEach((woodType, partDefinitions) -> {
			if (partitionedWoodOverrides.containsKey(woodType)) {
				Map<BarrelModelPart, BarrelModelPartDefinition> partitionedWoodOverride = partitionedWoodOverrides.get(woodType);
				partDefinitions.forEach((part, definition) -> {
					if (partitionedWoodOverride.containsKey(part)) {
						partitionedWoodOverride.get(part).textures.putAll(definition.textures);
					} else {
						partitionedWoodOverride.put(part, new BarrelModelPartDefinition(null, new ConcurrentHashMap<>(definition.textures())));
					}
				});
			}
		});
	}

	private Map<String, Map<BarrelModelPart, ResolvedModel>> createUnbakedWoodModelParts(
			Map<String, Map<BarrelModelPart, BarrelModelPartDefinition>> definitions, ModelBaker baker) {
		ImmutableMap.Builder<String, Map<BarrelModelPart, ResolvedModel>> woodModelsBuilder = ImmutableMap.builder();

		definitions.forEach((woodName, woodDefinitions) -> {
			ImmutableMap.Builder<BarrelModelPart, ResolvedModel> modelsBuilder = ImmutableMap.builder();
			woodDefinitions.forEach((barrelPart, barrelPartDefinition) -> barrelPartDefinition.modelLocation()
					.ifPresent(partModelLocation -> modelsBuilder.put(barrelPart, baker.getModel(partModelLocation))));
			woodModelsBuilder.put(woodName, modelsBuilder.build());
		});

		return woodModelsBuilder.build();
	}

	private Map<String, Map<BarrelModelPart, QuadCollection>> bakeWoodModelParts(ModelBaker baker, ModelState modelState,
			Map<String, Map<BarrelModelPart, ResolvedModel>> woodModels,
			Map<String, Map<BarrelModelPart, BarrelModelPartDefinition>> definitions) {
		ImmutableMap.Builder<String, Map<BarrelModelPart, QuadCollection>> builder = ImmutableMap.builder();
		woodModels.forEach((woodName, partModels) -> {
			ImmutableMap.Builder<BarrelModelPart, QuadCollection> partBuilder = ImmutableMap.builder();
			partModels.forEach((part, model) -> {
				TextureSlots textureSlots = resolvePartTextureSlots(model, definitions.get(woodName).get(part).textures(), baker);
				UnbakedGeometry geometry = model.getTopGeometry();
				QuadCollection quads;
				if (geometry instanceof UnbakedCuboidGeometry cuboidGeometry) {
					quads = UnbakedCuboidGeometry.bake(cuboidGeometry.elements(), textureSlots, baker, modelState, model);
				} else {
					quads = geometry.bake(textureSlots, baker, modelState, model);
				}
				if (!quads.getAll().isEmpty()) {
					partBuilder.put(part, quads);
				}
			});
			builder.put(woodName, partBuilder.build());
		});

		return builder.build();
	}

	private TextureSlots resolvePartTextureSlots(ResolvedModel model, Map<String, Material> textureOverrides, ModelBaker baker) {
		TextureSlots.Data.Builder overridesBuilder = new TextureSlots.Data.Builder();
		textureOverrides.forEach(overridesBuilder::addTexture);
		TextureSlots.Resolver resolver = new TextureSlots.Resolver();
		// Added first so it is resolved last and wins over the model's own slots.
		resolver.addLast(overridesBuilder.build());
		addTextureSlots(resolver, model, baker);
		return resolver.resolve(model);
	}

	private TextureSlots findTopTextureSlots(ResolvedModel model, ModelBaker baker) {
		TextureSlots.Resolver resolver = new TextureSlots.Resolver();
		addTextureSlots(resolver, model, baker);
		return resolver.resolve(model);
	}

	private void addTextureSlots(TextureSlots.Resolver resolver, ResolvedModel model, ModelBaker baker) {
		ResolvedModel resolvedModel = model;
		while (resolvedModel != null) {
			resolver.addLast(resolvedModel.wrapped().textureSlots());
			if (resolvedModel.wrapped() instanceof SimpleCompositeUnbakedModel simpleCompositeModel) {
				simpleCompositeModel.children().forEach((key, childModel) -> {
					childModel.ifLeft(modelLocation -> addTextureSlots(resolver, baker.getModel(modelLocation), baker));
					childModel.ifRight(inlineModel -> {
						resolver.addLast(inlineModel.textureSlots());
						Identifier inlineParent = inlineModel.parent();
						if (inlineParent != null) {
							addTextureSlots(resolver, baker.getModel(inlineParent), baker);
						}
					});
				});
			}
			resolvedModel = resolvedModel.parent();
		}
	}

	private Map<String, Map<DynamicBarrelBakingData.DynamicPart, DynamicBarrelBakingData>> getDynamicBakingData(ModelState modelTransform,
			ModelDebugName modelDebugName, Map<DynamicBarrelBakingData.DynamicPart, ResolvedModel> resolvedDynamicPartModels) {
		Map<String, Map<DynamicBarrelBakingData.DynamicPart, DynamicBarrelBakingData>> woodDynamicBakingData = new HashMap<>();
		woodModelPartDefinitions.forEach((woodName, partDefinitions) -> {
			Map<DynamicBarrelBakingData.DynamicPart, DynamicBarrelBakingData> dynamicPartBakingData = new EnumMap<>(DynamicBarrelBakingData.DynamicPart.class);
			dynamicPartModels.forEach((dynamicPart, dynamicPartModel) -> dynamicPartBakingData.put(dynamicPart,
					new DynamicBarrelBakingData(resolvedDynamicPartModels.get(dynamicPart).wrapped(), partDefinitions.get(BarrelModelPart.BASE).textures(),
							modelTransform, modelDebugName)));
			woodDynamicBakingData.put(woodName, dynamicPartBakingData);
		});
		return woodDynamicBakingData;
	}

	private static List<Map<String, TextureSlots.SlotContents>> textureDependencies(ResolvedModel model) {
		List<Map<String, TextureSlots.SlotContents>> textures = new ArrayList<>();
		for (ResolvedModel current = model; current != null; current = current.parent()) {
			textures.add(Map.copyOf(current.wrapped().textureSlots().values()));
		}
		return List.copyOf(textures);
	}

	static final class BakedPartKey {
		private final BarrelModelPart part;
		private final UnbakedGeometry geometry;
		private final List<Map<String, TextureSlots.SlotContents>> textures;
		private final ModelStateKey modelState;

		BakedPartKey(BarrelModelPart part, UnbakedGeometry geometry, List<Map<String, TextureSlots.SlotContents>> textures, ModelStateKey modelState) {
			this.part = part;
			this.geometry = geometry;
			this.textures = List.copyOf(textures.stream().map(Map::copyOf).toList());
			this.modelState = modelState;
		}

		@Override
		public boolean equals(Object other) {
			return other instanceof BakedPartKey key && part == key.part && geometry == key.geometry && textures.equals(key.textures)
					&& modelState.equals(key.modelState);
		}

		@Override
		public int hashCode() {
			return Objects.hash(part, System.identityHashCode(geometry), textures, modelState);
		}
	}

	record ModelStateKey(List<List<Float>> matrices) {
		ModelStateKey {
			matrices = List.copyOf(matrices.stream().map(List::copyOf).toList());
		}

		static ModelStateKey of(ModelState state) {
			List<List<Float>> matrices = new ArrayList<>();
			matrices.add(matrixValues(state.transformation().getMatrix()));
			for (Direction direction : Direction.values()) {
				matrices.add(matrixValues(state.faceTransformation(direction)));
				matrices.add(matrixValues(state.inverseFaceTransformation(direction)));
			}
			return new ModelStateKey(matrices);
		}

		private static List<Float> matrixValues(Matrix4fc matrix) {
			return List.of(matrix.m00(), matrix.m01(), matrix.m02(), matrix.m03(), matrix.m10(), matrix.m11(), matrix.m12(), matrix.m13(), matrix.m20(),
					matrix.m21(), matrix.m22(), matrix.m23(), matrix.m30(), matrix.m31(), matrix.m32(), matrix.m33());
		}
	}

	protected abstract BarrelBlockStateModelBase instantiateBlockStateModel(ModelBaker baker, Map<String, Map<BarrelModelPart, QuadCollection>> woodModelParts,
			Map<String, Map<BarrelModelPart, TextureAtlasSprite>> particleIcons,
			Map<String, Map<DynamicBarrelBakingData.DynamicPart, DynamicBarrelBakingData>> woodDynamicBakingData,
			Map<String, Map<BarrelModelPart, QuadCollection>> woodPartitionedModelParts);

	private Map<DynamicBarrelBakingData.DynamicPart, ResolvedModel> createUnbakedDynamicPartModels(ModelBaker baker) {
		ImmutableMap.Builder<DynamicBarrelBakingData.DynamicPart, ResolvedModel> dynamicPartModelsBuilder = ImmutableMap.builder();

		dynamicPartModels.forEach((part, modelLocation) -> dynamicPartModelsBuilder.put(part, baker.getModel(modelLocation)));

		return dynamicPartModelsBuilder.build();
	}

	private void updateDynamicPartModelsFromModel(BarrelUnbakedModelBase model) {
		model.dynamicPartModels.forEach((dynamicPart, dynamicPartModel) -> {
			if (!dynamicPartModels.containsKey(dynamicPart)) {
				dynamicPartModels.put(dynamicPart, dynamicPartModel);
			}
		});
	}

	private void updateDefinitionsFromParents(ModelBaker baker) {
		if (parentLocation == null) {
			return;
		}
		ResolvedModel resolvedModel = baker.getModel(parentLocation);
		while (resolvedModel != null && resolvedModel.wrapped() instanceof BarrelUnbakedModelBase barrelUnbakedModel) {
			updateWoodModelPartDefinitionsFromModel(barrelUnbakedModel);
			updateWoodPartitionedModelPartDefinitionsFromModel(barrelUnbakedModel);
			updateDynamicPartModelsFromModel(barrelUnbakedModel);
			resolvedModel = resolvedModel.parent();
		}
	}

	private void updateWoodModelPartDefinitionsFromModel(BarrelUnbakedModelBase model) {
		model.woodModelPartDefinitions.forEach((woodType, parentModelDefinitions) -> {
			if (!woodModelPartDefinitions.containsKey(woodType)) {
				woodModelPartDefinitions.put(woodType,
						parentModelDefinitions.entrySet().stream().collect(Collectors.toMap(Map.Entry::getKey, e -> e.getValue().copy())));
			} else {
				parentModelDefinitions.forEach((part, definition) -> {
					if (!woodModelPartDefinitions.get(woodType).containsKey(part)) {
						woodModelPartDefinitions.get(woodType).put(part, definition.copy());
					} else {
						woodModelPartDefinitions.get(woodType).get(part).mergeMissing(definition);
					}
				});
			}
		});
	}

	private void updateWoodPartitionedModelPartDefinitionsFromModel(BarrelUnbakedModelBase model) {
		model.woodPartitionedModelPartDefinitions.forEach((woodType, parentModelDefinitions) -> {
			if (!woodPartitionedModelPartDefinitions.containsKey(woodType)) {
				woodPartitionedModelPartDefinitions.put(woodType,
						parentModelDefinitions.entrySet().stream().collect(Collectors.toMap(Map.Entry::getKey, e -> e.getValue().copy())));
			} else {
				parentModelDefinitions.forEach((part, definition) -> {
					if (!woodPartitionedModelPartDefinitions.get(woodType).containsKey(part)) {
						woodPartitionedModelPartDefinitions.get(woodType).put(part, definition.copy());
					} else {
						woodPartitionedModelPartDefinitions.get(woodType).get(part).mergeMissing(definition);
					}
				});
			}
		});
	}

	public BarrelBlockStateModelBase bakeBlockStateModel(ModelBaker baker, ResolvedModel resolvedModel, ModelState modelState) {
		updateDefinitionsFromParents(baker);
		copyAndResolveTextures(woodModelPartDefinitions, woodPartitionedModelPartDefinitions);

		Map<String, Map<BarrelModelPart, ResolvedModel>> resolvedWoodModelParts = createUnbakedWoodModelParts(woodModelPartDefinitions, baker);
		Map<String, Map<BarrelModelPart, ResolvedModel>> resolvedWoodPartitionedModelParts = createUnbakedWoodModelParts(woodPartitionedModelPartDefinitions,
				baker);
		Map<DynamicBarrelBakingData.DynamicPart, ResolvedModel> resolvedDynamicPartModels = createUnbakedDynamicPartModels(baker);

		Map<String, Map<BarrelModelPart, QuadCollection>> woodModelParts = bakeWoodModelParts(baker, modelState, resolvedWoodModelParts,
				woodModelPartDefinitions);
		Map<String, Map<DynamicBarrelBakingData.DynamicPart, DynamicBarrelBakingData>> woodDynamicBakingData = getDynamicBakingData(modelState, resolvedModel,
				resolvedDynamicPartModels);
		Map<String, Map<BarrelModelPart, QuadCollection>> woodPartitionedModelParts = bakeWoodModelParts(baker, modelState, resolvedWoodPartitionedModelParts,
				woodPartitionedModelPartDefinitions);

		Map<String, Map<BarrelModelPart, TextureAtlasSprite>> particleIcons = getParticleIcons(baker, resolvedWoodModelParts);

		return instantiateBlockStateModel(baker, woodModelParts, particleIcons, woodDynamicBakingData, woodPartitionedModelParts);
	}

	private Map<String, Map<BarrelModelPart, TextureAtlasSprite>> getParticleIcons(ModelBaker baker,
			Map<String, Map<BarrelModelPart, ResolvedModel>> resolvedWoodModelParts) {
		Map<String, Map<BarrelModelPart, TextureAtlasSprite>> particleIcons = new HashMap<>();
		resolvedWoodModelParts.forEach((woodName, modelParts) -> {
			Map<BarrelModelPart, TextureAtlasSprite> textures = new EnumMap<>(BarrelModelPart.class);
			Map<BarrelModelPart, BarrelModelPartDefinition> definitions = woodModelPartDefinitions.getOrDefault(woodName, Collections.emptyMap());
			modelParts.forEach((part, model) -> {
				if (part == BarrelModelPart.BASE || part == BarrelModelPart.TINTABLE_MAIN) {
					BarrelModelPartDefinition definition = definitions.get(part);
					TextureSlots textureSlots = definition == null
							? findTopTextureSlots(model, baker)
							: resolvePartTextureSlots(model, definition.textures(), baker);
					textures.put(part, model.resolveParticleMaterial(textureSlots, baker).sprite());
				}
			});
			particleIcons.put(woodName, textures);
		});
		return particleIcons;
	}

	public abstract static class Loader<T extends BarrelUnbakedModelBase> {
		public T read(JsonObject modelContents, JsonDeserializationContext deserializationContext) {
			Identifier parentLocation = null;
			if (modelContents.has("parent")) {
				parentLocation = Identifier.parse(modelContents.get("parent").getAsString());
				ModelDependencyRegistry.record(parentLocation);
			}

			Map<BarrelModelPart, BarrelModelPartDefinition> modelParts = readModelParts(modelContents, "model_parts");
			Map<BarrelModelPart, BarrelModelPartDefinition> partitionedModelParts = readModelParts(modelContents, "partitioned_model_parts");
			Map<DynamicBarrelBakingData.DynamicPart, Identifier> dynamicPartModels = readDynamicPartModels(modelContents);
			Map<String, Map<BarrelModelPart, BarrelModelPartDefinition>> woodOverrides = readWoodOverrides(modelContents);

			if (parentLocation == null && modelParts.isEmpty() && woodOverrides.isEmpty() && dynamicPartModels.isEmpty()) {
				SophisticatedStorage.LOGGER.warn("None of 'parent', 'model_parts' and 'wood_overrides' present in model definition");
			}

			mergeModelPartDefinitionsIntoWoodOnes(modelParts, woodOverrides);

			Map<String, Map<BarrelModelPart, BarrelModelPartDefinition>> woodPartitionedModelPartDefinitions = readWoodOverrides(modelContents,
					Set.of(BarrelModelPart.BASE, BarrelModelPart.BASE_OPEN));
			mergeModelPartDefinitionsIntoWoodOnes(partitionedModelParts, woodPartitionedModelPartDefinitions);

			return instantiateModel(parentLocation, woodOverrides, dynamicPartModels, woodPartitionedModelPartDefinitions);
		}

		private static Map<String, Map<BarrelModelPart, BarrelModelPartDefinition>> readWoodOverrides(JsonObject modelContents) {
			return readWoodOverrides(modelContents, Collections.emptySet());
		}

		private static Map<String, Map<BarrelModelPart, BarrelModelPartDefinition>> readWoodOverrides(JsonObject modelContents,
				Set<BarrelModelPart> partsToIgnore) {
			Map<String, Map<BarrelModelPart, BarrelModelPartDefinition>> woodOverrides = new HashMap<>();
			if (modelContents.has("wood_overrides")) {
				JsonObject woodOverridesJson = modelContents.getAsJsonObject("wood_overrides");
				for (Map.Entry<String, JsonElement> entry : woodOverridesJson.entrySet()) {
					JsonObject woodOverrideJson = entry.getValue().getAsJsonObject();
					Map<BarrelModelPart, BarrelModelPartDefinition> woodOverride = new EnumMap<>(BarrelModelPart.class);
					for (Map.Entry<String, JsonElement> woodModelParts : woodOverrideJson.entrySet()) {
						JsonObject modelPartJson = woodModelParts.getValue().getAsJsonObject();
						BarrelModelPart.getByNameOptional(woodModelParts.getKey()).ifPresent(part -> {
							if (partsToIgnore.contains(part)) {
								return;
							}
							woodOverride.put(part, BarrelModelPartDefinition.deserialize(modelPartJson));
						});
					}
					woodOverrides.put(entry.getKey(), woodOverride);
				}
			}
			return woodOverrides;
		}

		private static Map<DynamicBarrelBakingData.DynamicPart, Identifier> readDynamicPartModels(JsonObject modelContents) {
			Map<DynamicBarrelBakingData.DynamicPart, Identifier> dynamicPartModels = new EnumMap<>(DynamicBarrelBakingData.DynamicPart.class);
			if (modelContents.has("dynamic_part_models")) {
				JsonObject dynamicPartsJson = modelContents.getAsJsonObject("dynamic_part_models");
				for (Map.Entry<String, JsonElement> entry : dynamicPartsJson.entrySet()) {
					DynamicBarrelBakingData.DynamicPart.getByNameOptional(entry.getKey())
							.ifPresent(part -> {
								Identifier modelLocation = Identifier.parse(entry.getValue().getAsString());
								ModelDependencyRegistry.record(modelLocation);
								dynamicPartModels.put(part, modelLocation);
							});
				}
			}
			return dynamicPartModels;
		}

		private static Map<BarrelModelPart, BarrelModelPartDefinition> readModelParts(JsonObject modelContents, String memberName) {
			Map<BarrelModelPart, BarrelModelPartDefinition> modelParts = new EnumMap<>(BarrelModelPart.class);
			if (modelContents.has(memberName)) {
				JsonObject modelPartsJson = modelContents.getAsJsonObject(memberName);
				for (Map.Entry<String, JsonElement> entry : modelPartsJson.entrySet()) {
					JsonObject modelPartJson = entry.getValue().getAsJsonObject();
					BarrelModelPart.getByNameOptional(entry.getKey())
							.ifPresent(part -> modelParts.put(part, BarrelModelPartDefinition.deserialize(modelPartJson)));
				}
			}
			return modelParts;
		}

		private void mergeModelPartDefinitionsIntoWoodOnes(Map<BarrelModelPart, BarrelModelPartDefinition> modelPartDefinitions,
				Map<String, Map<BarrelModelPart, BarrelModelPartDefinition>> woodModelPartdefinitions) {
			for (BarrelModelPart part : BarrelModelPart.values()) {
				if (modelPartDefinitions.containsKey(part)) {
					WoodStorageBlockBase.CUSTOM_TEXTURE_WOOD_TYPES.keySet().forEach(woodType -> {
						String woodName = woodType.name().toLowerCase(Locale.ROOT);
						if (woodModelPartdefinitions.containsKey(woodName)) {
							Map<BarrelModelPart, BarrelModelPartDefinition> definitions = woodModelPartdefinitions.get(woodName);
							if (definitions.containsKey(part)) {
								definitions.get(part).mergeMissing(modelPartDefinitions.get(part));
							} else {
								definitions.put(part, modelPartDefinitions.get(part).copy());
							}
						} else {
							woodModelPartdefinitions.put(woodName, new EnumMap<>(Map.of(part, modelPartDefinitions.get(part).copy())));
						}
					});
				}
			}
		}

		protected abstract T instantiateModel(@Nullable Identifier parentLocation, Map<String, Map<BarrelModelPart, BarrelModelPartDefinition>> woodOverrides,
				Map<DynamicBarrelBakingData.DynamicPart, Identifier> dynamicPartModels,
				Map<String, Map<BarrelModelPart, BarrelModelPartDefinition>> partitionedWoodOverrides);
	}

	public static final class BarrelModelPartDefinition {
		@Nullable
		private Identifier modelLocation;
		private final Map<String, Material> textures;

		private BarrelModelPartDefinition(@Nullable Identifier modelLocation, Map<String, Material> textures) {
			this.modelLocation = modelLocation;
			this.textures = textures;
		}

		public BarrelModelPartDefinition copy() {
			return new BarrelModelPartDefinition(modelLocation, new ConcurrentHashMap<>(textures));
		}

		public void mergeMissing(BarrelModelPartDefinition other) {
			if (other.modelLocation != null && modelLocation == null) {
				modelLocation = other.modelLocation;
			}

			other.textures.forEach((key, value) -> {
				if (!textures.containsKey(key)) {
					textures.put(key, value);
				}
			});
		}

		public static BarrelModelPartDefinition deserialize(JsonObject json) {
			Identifier modelLocation = null;
			if (json.has("model")) {
				modelLocation = Identifier.parse(json.get("model").getAsString());
				ModelDependencyRegistry.record(modelLocation);
			}
			Map<String, Material> textures = new ConcurrentHashMap<>();
			if (json.has("textures")) {
				JsonObject texturesJson = json.getAsJsonObject("textures");
				for (Map.Entry<String, JsonElement> entry : texturesJson.entrySet()) {
					String textureName = entry.getValue().getAsString();
					if (textureName.startsWith("#")) {
						textureName = REFERENCE_PREFIX + textureName.substring(1);
					}
					textures.put(entry.getKey(), new Material(Identifier.parse(textureName)));
				}
			}
			return new BarrelModelPartDefinition(modelLocation, textures);
		}

		public Optional<Identifier> modelLocation() {
			return Optional.ofNullable(modelLocation);
		}

		public Map<String, Material> textures() {
			return textures;
		}

		@Override
		public boolean equals(Object obj) {
			if (obj == this) {
				return true;
			}
			if (obj == null || obj.getClass() != getClass()) {
				return false;
			}
			var that = (BarrelModelPartDefinition) obj;
			return Objects.equals(modelLocation, that.modelLocation) && Objects.equals(textures, that.textures);
		}

		@Override
		public int hashCode() {
			return Objects.hash(modelLocation, textures);
		}

		@Override
		public String toString() {
			return "BarrelModelPartDefinition[" + "modelLocation=" + modelLocation + ", " + "textures=" + textures + ']';
		}
	}

	public record UnbakedBlockStateModel(Variant variant) implements BlockStateModel.UnbakedRoot {
						@Override
		public BlockStateModel bake(BlockState state, ModelBaker modelBaker) {
			ResolvedModel resolvedModel = modelBaker.getModel(variant.modelLocation());
			if (resolvedModel.wrapped() instanceof BarrelUnbakedModelBase model) {
				return model.bakeBlockStateModel(modelBaker, resolvedModel, variant.modelState().asModelState());
			}

			throw new IllegalStateException(
					"Expected BarrelUnbakedModelBase but got " + resolvedModel.wrapped().getClass().getName() + " for model " + variant.modelLocation());
		}

		@Override
		public void resolveDependencies(ResolvableModel.Resolver resolver) {
			resolver.markDependency(variant.modelLocation());
			ModelDependencyRegistry.markAll(resolver);
		}

		@Override
		public Object visualEqualityGroup(BlockState state) {
			return variant;
		}
	}
}
