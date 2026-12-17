package net.p3pp3rf1y.sophisticatedstorage.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.p3pp3rf1y.sophisticatedcore.util.InventoryHelper;
import net.p3pp3rf1y.sophisticatedstorage.block.ControllerBlockEntity;
import net.p3pp3rf1y.sophisticatedstorage.init.ModItems;
import net.p3pp3rf1y.sophisticatedstorage.item.StorageToolItem;
import org.joml.Quaternionf;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.stream.Stream;

public class ControllerRenderer implements BlockEntityRenderer<ControllerBlockEntity, ControllerRenderer.ControllerRenderState> {
	private static final RenderType LINES = RenderTypes.lines();

	@Override
	public ControllerRenderState createRenderState() {
		return new ControllerRenderState();
	}

	@Override
	public void extractRenderState(ControllerBlockEntity controller, ControllerRenderState renderState, float partialTick, Vec3 cameraPos,
			ModelFeatureRenderer.@Nullable CrumblingOverlay crumblingOverlay) {
		BlockEntityRenderer.super.extractRenderState(controller, renderState, partialTick, cameraPos, crumblingOverlay);

		Minecraft mc = Minecraft.getInstance();
		LocalPlayer player = mc.player;
		if (player == null) {
			return;
		}
		ClientLevel level = mc.level;
		if (level == null) {
			return;
		}

		InventoryHelper.getItemFromEitherHand(player, ModItems.DEBUG_TOOL.get()).ifPresent(storageTool -> {
			renderState.storagePositions = controller.getStoragePositions();
			renderState.storageSlots = new ArrayList<>();
			for (int i = 0; i < renderState.storagePositions.size(); i++) {
				renderState.storageSlots.add(controller.getSlots(i));
			}
		});

		InventoryHelper.getItemFromEitherHand(player, ModItems.STORAGE_TOOL.get()).ifPresent(storageTool -> {
			if (StorageToolItem.getMode(storageTool) != StorageToolItem.Mode.LINK) {
				return;
			}

			renderState.linkedBlocks = controller.getLinkedBlocks().stream().flatMap(pos -> {
				VoxelShape shape = level.getBlockState(pos).getShape(level, pos);
				if (shape.isEmpty()) {
					return Stream.empty();
				}
				return Stream.of(new ControllerRenderState.LinkedBlockInfo(pos, shape.bounds().getCenter()));
			}).toList();

			renderState.showControllerOutline = StorageToolItem.getControllerLink(storageTool)
					.map(toolControllerPos -> toolControllerPos.equals(controller.getBlockPos())).orElse(false);
		});
	}

	@Override
	public void submit(ControllerRenderState renderState, PoseStack poseStack, SubmitNodeCollector submitNodeCollector,
			CameraRenderState cameraRenderState) {
		LocalPlayer player = Minecraft.getInstance().player;
		if (player == null) {
			return;
		}

		submitConnectedStorageBlocksInfo(submitNodeCollector, Direction.orderedByNearest(player)[0].getOpposite(), poseStack, renderState.storagePositions,
				renderState.storageSlots, renderState.blockPos);
		renderState.linkedBlocks.forEach(linkedBlockInfo -> submitLineBetweenBlocks(submitNodeCollector, renderState.blockPos, linkedBlockInfo.pos,
				linkedBlockInfo.center, poseStack, DyeColor.LIME.getTextColor()));
		if (renderState.showControllerOutline) {
			submitBlockOutline(submitNodeCollector, poseStack, renderState.blockPos, DyeColor.LIGHT_BLUE.getTextColor());
		}
	}

	private void submitConnectedStorageBlocksInfo(SubmitNodeCollector submitNodeCollector, Direction playerLookDirection, PoseStack poseStack,
			List<BlockPos> storagePositions, List<Integer> storageSlots, BlockPos controllerPos) {
		double zScale = 0.001;
		float scale = 0.015f;
		int storageOrder = 1;
		for (BlockPos position : storagePositions) {
			double translateX = position.getX() + 0.5 - controllerPos.getX() + 0.501 * playerLookDirection.getUnitVec3i().getX();
			double translateY = position.getY() + 0.5 - controllerPos.getY() + 0.501 * playerLookDirection.getUnitVec3i().getY();
			double translateZ = position.getZ() + 0.5 - controllerPos.getZ() + 0.501 * playerLookDirection.getUnitVec3i().getZ();

			poseStack.pushPose();
			poseStack.translate(translateX, translateY, translateZ);
			Quaternionf rotation = playerLookDirection.getRotation();
			rotation.mul(Axis.XP.rotationDegrees(-90.0F));
			poseStack.rotate(rotation);
			poseStack.translate(-0.45f, 0.45f, 0);

			poseStack.scale(scale, -scale, (float) zScale);
			submitNodeCollector.submitText(poseStack, 0, 0, Component.literal("Order: " + storageOrder).getVisualOrderText(), false, Font.DisplayMode.NORMAL,
					15728880, DyeColor.WHITE.getTextColor(), 0, 0);
			poseStack.translate(0, 10, 0);
			submitNodeCollector.submitText(poseStack, 0, 0, Component.literal("Slots: " + storageSlots.get(storageOrder - 1)).getVisualOrderText(), false,
					Font.DisplayMode.NORMAL, 15728880, DyeColor.WHITE.getTextColor(), 0, 0);
			poseStack.popPose();

			storageOrder++;
		}
	}

	private void submitLineBetweenBlocks(SubmitNodeCollector submitNodeCollector, BlockPos initialPos, BlockPos pos, Vec3 center, PoseStack poseStack,
			int color) {
		int red = color >> 16 & 255;
		int green = color >> 8 & 255;
		int blue = color & 255;

		float normalX = (float) (pos.getX() - initialPos.getX() + (0.5F - center.x()));
		float normalY = (float) (pos.getY() - initialPos.getY() + (0.5F - center.y()));
		float normalZ = (float) (pos.getZ() - initialPos.getZ() + (0.5F - center.z()));
		submitNodeCollector.submitCustomGeometry(poseStack, LINES, (pose, buffer) -> {
			buffer.addVertex(pose, 0.5F, 0.5F, 0.5F).setColor(red, green, blue, 255).setNormal(pose, normalX, normalY, normalZ).setLineWidth(2);
			buffer.addVertex(pose, (float) (pos.getX() - initialPos.getX() + center.x()), (float) (pos.getY() - initialPos.getY() + center.y()),
					(float) (pos.getZ() - initialPos.getZ() + center.z())).setColor(red, green, blue, 255).setNormal(pose, normalX, normalY, normalZ)
					.setLineWidth(2);
		});
	}

	private static void submitBlockOutline(SubmitNodeCollector submitNodeCollector, PoseStack poseStack, BlockPos pos, int color) {
		int red = color >> 16 & 255;
		int green = color >> 8 & 255;
		int blue = color & 255;
		submitNodeCollector.submitCustomGeometry(poseStack, LINES, (pose, buffer) -> {
			float minX = pos.getX();
			float minY = pos.getY();
			float minZ = pos.getZ();
			float maxX = minX + 1;
			float maxY = minY + 1;
			float maxZ = minZ + 1;
			addLine(buffer, pose, minX, minY, minZ, maxX, minY, minZ, red, green, blue);
			addLine(buffer, pose, maxX, minY, minZ, maxX, minY, maxZ, red, green, blue);
			addLine(buffer, pose, maxX, minY, maxZ, minX, minY, maxZ, red, green, blue);
			addLine(buffer, pose, minX, minY, maxZ, minX, minY, minZ, red, green, blue);
			addLine(buffer, pose, minX, maxY, minZ, maxX, maxY, minZ, red, green, blue);
			addLine(buffer, pose, maxX, maxY, minZ, maxX, maxY, maxZ, red, green, blue);
			addLine(buffer, pose, maxX, maxY, maxZ, minX, maxY, maxZ, red, green, blue);
			addLine(buffer, pose, minX, maxY, maxZ, minX, maxY, minZ, red, green, blue);
			addLine(buffer, pose, minX, minY, minZ, minX, maxY, minZ, red, green, blue);
			addLine(buffer, pose, maxX, minY, minZ, maxX, maxY, minZ, red, green, blue);
			addLine(buffer, pose, maxX, minY, maxZ, maxX, maxY, maxZ, red, green, blue);
			addLine(buffer, pose, minX, minY, maxZ, minX, maxY, maxZ, red, green, blue);
		});
	}

	private static void addLine(com.mojang.blaze3d.vertex.VertexConsumer buffer, PoseStack.Pose pose, float x1, float y1, float z1, float x2, float y2, float z2,
			int red, int green, int blue) {
		float normalX = x2 - x1;
		float normalY = y2 - y1;
		float normalZ = z2 - z1;
		buffer.addVertex(pose, x1, y1, z1).setColor(red, green, blue, 255).setNormal(pose, normalX, normalY, normalZ).setLineWidth(2);
		buffer.addVertex(pose, x2, y2, z2).setColor(red, green, blue, 255).setNormal(pose, normalX, normalY, normalZ).setLineWidth(2);
	}

	@Override
	public boolean shouldRenderOffScreen() {
		return true;
	}

	public static class ControllerRenderState extends BlockEntityRenderState {
		public List<BlockPos> storagePositions = Collections.emptyList();
		public List<Integer> storageSlots = Collections.emptyList();
		public List<LinkedBlockInfo> linkedBlocks = Collections.emptyList();
		public boolean showControllerOutline;

		public record LinkedBlockInfo(BlockPos pos, Vec3 center) {
		}
	}
}
