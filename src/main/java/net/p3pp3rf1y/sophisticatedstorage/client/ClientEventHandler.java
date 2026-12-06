package net.p3pp3rf1y.sophisticatedstorage.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLevelEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.model.loading.v1.ModelLoadingPlugin;
import net.fabricmc.fabric.api.client.model.loading.v1.UnbakedModelDeserializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.rendering.v1.ClientTooltipComponentCallback;
import net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElement;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenKeyboardEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import net.fabricmc.fabric.api.event.player.AttackBlockCallback;
import net.fabricmc.fabric.api.resource.ResourceManagerHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.MouseHandler;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderers;
import net.minecraft.client.renderer.item.ItemModels;
import net.minecraft.client.renderer.special.SpecialModelRenderers;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.tooltip.TooltipComponent;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.p3pp3rf1y.sophisticatedcore.client.gui.StorageScreenBase;
import net.p3pp3rf1y.sophisticatedcore.common.gui.StorageContainerMenuBase;
import net.p3pp3rf1y.sophisticatedcore.event.client.ClientRawInputEvent;
import net.p3pp3rf1y.sophisticatedcore.util.SimpleIdentifiablePrepareableReloadListener;
import net.p3pp3rf1y.sophisticatedstorage.client.gui.StorageTranslationHelper;
import net.p3pp3rf1y.sophisticatedstorage.SophisticatedStorage;
import net.p3pp3rf1y.sophisticatedstorage.block.LimitedBarrelBlock;
import net.p3pp3rf1y.sophisticatedstorage.block.BarrelBlockEntity;
import net.p3pp3rf1y.sophisticatedstorage.block.StorageBlockBase;
import net.p3pp3rf1y.sophisticatedstorage.client.gui.PaintbrushOverlay;
import net.p3pp3rf1y.sophisticatedstorage.client.gui.ToolInfoOverlay;
import net.p3pp3rf1y.sophisticatedstorage.client.init.ModBlockColors;
import net.p3pp3rf1y.sophisticatedstorage.client.init.ModItemColors;
import net.p3pp3rf1y.sophisticatedstorage.client.init.ModParticles;
import net.p3pp3rf1y.sophisticatedstorage.client.render.BarrelBlockStateModelBase;
import net.p3pp3rf1y.sophisticatedstorage.client.render.BarrelBlockStateModelResolver;
import net.p3pp3rf1y.sophisticatedstorage.client.render.BarrelItemModel;
import net.p3pp3rf1y.sophisticatedstorage.client.render.BarrelRenderer;
import net.p3pp3rf1y.sophisticatedstorage.client.render.BarrelUnbakedModel;
import net.p3pp3rf1y.sophisticatedstorage.client.render.BarrelUnbakedModelBase;
import net.p3pp3rf1y.sophisticatedstorage.client.render.ChestItemRenderer;
import net.p3pp3rf1y.sophisticatedstorage.client.render.ChestRenderer;
import net.p3pp3rf1y.sophisticatedstorage.client.render.ClientStorageContentsTooltip;
import net.p3pp3rf1y.sophisticatedstorage.client.render.ControllerRenderer;
import net.p3pp3rf1y.sophisticatedstorage.client.render.DecorationTableRenderer;
import net.p3pp3rf1y.sophisticatedstorage.client.render.LimitedBarrelRenderer;
import net.p3pp3rf1y.sophisticatedstorage.client.render.LimitedBarrelUnbakedModel;
import net.p3pp3rf1y.sophisticatedstorage.client.render.ShulkerBoxItemRenderer;
import net.p3pp3rf1y.sophisticatedstorage.client.render.ShulkerBoxRenderer;
import net.p3pp3rf1y.sophisticatedstorage.client.render.SimpleCompositeUnbakedModel;
import net.p3pp3rf1y.sophisticatedstorage.client.render.StaticStorageModelResolver;
import net.p3pp3rf1y.sophisticatedstorage.init.ModBlocks;
import net.p3pp3rf1y.sophisticatedstorage.init.ModCompat;
import net.p3pp3rf1y.sophisticatedstorage.init.ModItems;
import net.p3pp3rf1y.sophisticatedstorage.item.PaintbrushItem;
import net.p3pp3rf1y.sophisticatedstorage.item.StorageContentsTooltip;
import net.p3pp3rf1y.sophisticatedstorage.network.RequestPlayerSettingsPayload;
import net.p3pp3rf1y.sophisticatedstorage.network.ScrolledToolPayload;
import net.fabricmc.fabric.api.networking.v1.PacketSender;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.multiplayer.ClientPacketListener;
import org.jspecify.annotations.Nullable;

import java.util.HashSet;
import java.util.Set;
import java.util.function.Predicate;
import java.util.function.Supplier;

public class ClientEventHandler {
	private static final int MIDDLE_BUTTON = 2;
	private static final KeyMapping.Category KEYBIND_CATEGORY = KeyMapping.Category.register(SophisticatedStorage.getIdentifier("main"));
	public static final KeyMapping SORT_KEYBIND = new KeyMapping(StorageTranslationHelper.INSTANCE.translKeybind("sort"),
			InputConstants.Type.MOUSE, MIDDLE_BUTTON, KEYBIND_CATEGORY);

	private static final Set<Predicate<StorageScreenBase<?>>> SORT_SCREEN_MATCHERS = new HashSet<>();
	static {
		SORT_SCREEN_MATCHERS.add(StorageScreenBase.class::isInstance);
	}

	private static final Identifier CHEST_RL = SophisticatedStorage.getIdentifier("chest");
	private static final Identifier CHEST_LEFT_RL = SophisticatedStorage.getIdentifier("chest_left");
	private static final Identifier CHEST_RIGHT_RL = SophisticatedStorage.getIdentifier("chest_right");
	public static final ModelLayerLocation CHEST_LAYER = new ModelLayerLocation(CHEST_RL, "main");
	public static final ModelLayerLocation CHEST_LEFT_LAYER = new ModelLayerLocation(CHEST_LEFT_RL, "main");
	public static final ModelLayerLocation CHEST_RIGHT_LAYER = new ModelLayerLocation(CHEST_RIGHT_RL, "main");
	public static final ModelLayerLocation CHEST_LOCK_LAYER = new ModelLayerLocation(CHEST_RL, "lock");
	public static final ModelLayerLocation CHEST_LOCK_LEFT_LAYER = new ModelLayerLocation(CHEST_LEFT_RL, "lock");
	public static final ModelLayerLocation CHEST_LOCK_RIGHT_LAYER = new ModelLayerLocation(CHEST_RIGHT_RL, "lock");

	private ClientEventHandler() {
	}

	public static void addSortScreenMatcher(Predicate<StorageScreenBase<?>> matcher) {
		SORT_SCREEN_MATCHERS.add(matcher);
	}

	public static void registerHandlers() {
		registerModelDeserializers();
		ModelLoadingPlugin.register(ClientEventHandler::onInitializeModelLoader);
		registerKeyMappings();
		registerLayers();
		registerTooltipComponent();
		registerOverlay();
		registerEntityRenderers();
		ModParticles.registerProviders();
		ModItemColors.registerItemColorHandlers();
		ModBlockColors.registerBlockColorHandlers();
		registerStorageLayerLoader();
		registerItemModelCodecs();
		registerSpecialModelRenderers();
		registerReloadListeners();

		ClientLevelEvents.AFTER_CLIENT_LEVEL_CHANGE.register(ClientStorageContentsTooltip::onWorldLoad);
		ScreenEvents.BEFORE_INIT.register((client, screen, scaledWidth, scaledHeight) -> {
			ScreenKeyboardEvents.allowKeyPress(screen).register(ClientEventHandler::handleGuiKeyPress);
			ScreenMouseEvents.allowMouseClick(screen).register(ClientEventHandler::handleGuiMouseKeyPress);
		});
		AttackBlockCallback.EVENT.register(ClientEventHandler::onLimitedBarrelClicked);
		ClientRawInputEvent.MOUSE_SCROLLED.register(ClientEventHandler::onMouseScrolled);
		ClientPlayConnectionEvents.JOIN.register(ClientEventHandler::onPlayerLoggingIn);
	}

	private static void registerModelDeserializers() {
		// Registered once at client init: the deserializer registry is a persistent static map that
		// rejects duplicate ids, and the JSON deserializers must exist before any resource reload reads model json.
		UnbakedModelDeserializer.register(SophisticatedStorage.getIdentifier("barrel"),
				(json, deserializationContext) -> BarrelUnbakedModel.Loader.INSTANCE.read(json, deserializationContext));
		UnbakedModelDeserializer.register(SophisticatedStorage.getIdentifier("limited_barrel"),
				(json, deserializationContext) -> LimitedBarrelUnbakedModel.Loader.INSTANCE.read(json, deserializationContext));
		UnbakedModelDeserializer.register(SophisticatedStorage.getIdentifier("simple_composite"),
				(json, deserializationContext) -> SimpleCompositeUnbakedModel.Loader.INSTANCE.read(json, deserializationContext));
	}

	private static void onInitializeModelLoader(ModelLoadingPlugin.Context context) {
		BarrelBlockStateModelResolver.register(context);
		StaticStorageModelResolver.register(context);
	}

	private static void onPlayerLoggingIn(ClientPacketListener clientPacketListener, PacketSender packetSender, Minecraft minecraft) {
		net.p3pp3rf1y.sophisticatedcore.network.PacketDistributor.sendToServer(new RequestPlayerSettingsPayload());
	}

	private static InteractionResult onMouseScrolled(Minecraft mc, double deltaX, double deltaY) {
		if (mc.gui.screen() != null) {
			return InteractionResult.PASS;
		}
		LocalPlayer player = mc.player;
		if (player == null || !player.isShiftKeyDown()) {
			return InteractionResult.PASS;
		}
		ItemStack stack = player.getMainHandItem();
		if (stack.getItem() != ModItems.STORAGE_TOOL.get()) {
			return InteractionResult.PASS;
		}
		net.p3pp3rf1y.sophisticatedcore.network.PacketDistributor.sendToServer(new ScrolledToolPayload(deltaY > 0));
		return InteractionResult.SUCCESS;
	}

	private static InteractionResult onLimitedBarrelClicked(Player player, Level level, InteractionHand hand, BlockPos pos, Direction direction) {
		BlockState state = level.getBlockState(pos);
		if (!(state.getBlock() instanceof LimitedBarrelBlock limitedBarrel)) {
			return InteractionResult.PASS;
		}
		if (limitedBarrel.isLookingAtFront(player, pos, state)) {
			if (player.isCreative()) {
				return InteractionResult.SUCCESS;
			}
			if (player.getDestroySpeed(state) < 2) {
				limitedBarrel.attack(state, level, pos, player);
				Minecraft.getInstance().gameMode.destroyDelay = 5;
			}
			return InteractionResult.SUCCESS;
		}
		return InteractionResult.PASS;
	}

	public static boolean handleGuiKeyPress(Screen screen, KeyEvent event) {
		return !SORT_KEYBIND.matches(event) || !tryCallSort(screen);
	}

	public static boolean handleGuiMouseKeyPress(Screen screen, MouseButtonEvent event) {
		return !SORT_KEYBIND.matchesMouse(event) || !tryCallSort(screen);
	}

	public static boolean tryCallSort(Screen gui) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.player != null && mc.player.containerMenu instanceof StorageContainerMenuBase<?> container && gui instanceof StorageScreenBase<?> screen
				&& SORT_SCREEN_MATCHERS.stream().anyMatch(matcher -> matcher.test(screen))) {
			MouseHandler mouseHandler = mc.mouseHandler;
			double mouseX = mouseHandler.xpos() * mc.getWindow().getGuiScaledWidth() / mc.getWindow().getScreenWidth();
			double mouseY = mouseHandler.ypos() * mc.getWindow().getGuiScaledHeight() / mc.getWindow().getScreenHeight();
			net.minecraft.world.inventory.Slot selectedSlot = screen.sophisticatedCore_findSlot(mouseX, mouseY);
			if (selectedSlot == null || container.isNotPlayersInventorySlot(selectedSlot.index)) {
				container.sort();
				return true;
			}
		}
		return false;
	}

	private static void registerStorageLayerLoader() {
		ResourceManagerHelper.get(PackType.CLIENT_RESOURCES).registerReloadListener(StorageTextureManager.INSTANCE);
	}

	private static void registerReloadListeners() {
		ResourceManagerHelper.get(PackType.CLIENT_RESOURCES)
				.registerReloadListener(new SimpleIdentifiablePrepareableReloadListener<Object>(SophisticatedStorage.getRL("barrel_cache_invalidation")) {
					@Override
					protected Object prepare(ResourceManager resourceManager, ProfilerFiller profiler) {
						BarrelUnbakedModelBase.invalidateCache();
						BarrelBlockStateModelBase.invalidateCache();
						return new Object();
					}

					@Override
					protected void apply(Object object, ResourceManager resourceManager, ProfilerFiller profiler) {
						// noop
					}
				});
	}

	private static void registerLayers() {
		ModelLayerRegistry.registerModelLayer(CHEST_LAYER, ChestRenderer::createSingleBodyLayer);
		ModelLayerRegistry.registerModelLayer(CHEST_LEFT_LAYER, ChestRenderer::createDoubleBodyLeftLayer);
		ModelLayerRegistry.registerModelLayer(CHEST_RIGHT_LAYER, ChestRenderer::createDoubleBodyRightLayer);
		ModelLayerRegistry.registerModelLayer(CHEST_LOCK_LAYER, ChestRenderer::createSingleLockLayer);
		ModelLayerRegistry.registerModelLayer(CHEST_LOCK_LEFT_LAYER, ChestRenderer::createDoubleLockLeftLayer);
		ModelLayerRegistry.registerModelLayer(CHEST_LOCK_RIGHT_LAYER, ChestRenderer::createDoubleLockRightLayer);
	}

	private static void registerKeyMappings() {
		KeyMappingHelper.registerKeyMapping(SORT_KEYBIND);
	}

	private static void registerTooltipComponent() {
		ClientTooltipComponentCallback.EVENT.register(ClientEventHandler::getClientTooltipComponent);
	}

	@Nullable
	private static ClientTooltipComponent getClientTooltipComponent(TooltipComponent data) {
		if (data instanceof StorageContentsTooltip storageContentsTooltip) {
			return new ClientStorageContentsTooltip(storageContentsTooltip);
		}
		return null;
	}

	private static void registerOverlay() {
		HudElement paintbrushOverlay = (guiGraphics, deltaTracker) -> PaintbrushOverlay.extract(guiGraphics);
		HudElement toolInfoOverlay = (guiGraphics, deltaTracker) -> ToolInfoOverlay.extract(guiGraphics);
		HudElementRegistry.addLast(SophisticatedStorage.getIdentifier("paintbrush_info"), paintbrushOverlay);
		HudElementRegistry.addLast(SophisticatedStorage.getIdentifier("storage_tool_info"), toolInfoOverlay);
	}

	private static void registerEntityRenderers() {
		BlockEntityRenderers.register(ModBlocks.BARREL_BLOCK_ENTITY_TYPE.get(), context -> new BarrelRenderer<BarrelBlockEntity>(context));
		BlockEntityRenderers.register(ModBlocks.LIMITED_BARREL_BLOCK_ENTITY_TYPE.get(), context -> new LimitedBarrelRenderer(context));
		BlockEntityRenderers.register(ModBlocks.CHEST_BLOCK_ENTITY_TYPE.get(), ChestRenderer::new);
		BlockEntityRenderers.register(ModBlocks.SHULKER_BOX_BLOCK_ENTITY_TYPE.get(), ShulkerBoxRenderer::new);
		BlockEntityRenderers.register(ModBlocks.CONTROLLER_BLOCK_ENTITY_TYPE.get(), context -> new ControllerRenderer());
		BlockEntityRenderers.register(ModBlocks.DECORATION_TABLE_BLOCK_ENTITY_TYPE.get(), DecorationTableRenderer::new);
	}

	private static void registerItemModelCodecs() {
		ItemModels.ID_MAPPER.put(SophisticatedStorage.getIdentifier("barrel"), BarrelItemModel.Unbaked.MAP_CODEC);
	}

	private static void registerSpecialModelRenderers() {
		SpecialModelRenderers.ID_MAPPER.put(BuiltInRegistries.ITEM.getKey(ModBlocks.CHEST_ITEM.get()), ChestItemRenderer.Unbaked.MAP_CODEC);
		SpecialModelRenderers.ID_MAPPER.put(BuiltInRegistries.ITEM.getKey(ModBlocks.SHULKER_BOX_ITEM.get()), ShulkerBoxItemRenderer.Unbaked.MAP_CODEC);
	}
}
