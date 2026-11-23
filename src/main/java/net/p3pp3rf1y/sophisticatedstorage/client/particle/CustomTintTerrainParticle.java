package net.p3pp3rf1y.sophisticatedstorage.client.particle;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.TerrainParticle;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.p3pp3rf1y.sophisticatedcore.util.WorldHelper;
import net.p3pp3rf1y.sophisticatedstorage.block.BarrelBlock;
import net.p3pp3rf1y.sophisticatedstorage.block.BarrelBlockEntity;
import net.p3pp3rf1y.sophisticatedstorage.client.render.BarrelBlockStateModelBase;

import org.jspecify.annotations.Nullable;


@Environment(EnvType.CLIENT)
public class CustomTintTerrainParticle extends TerrainParticle {
	public CustomTintTerrainParticle(ClientLevel level, double x, double y, double z, double xSpeed, double ySpeed, double zSpeed, BlockState state, BlockPos pos) {
		super(level, x, y, z, xSpeed, ySpeed, zSpeed, state);

		int color = -1;
		if (state.getBlock() instanceof BarrelBlock) {
			color = WorldHelper.getBlockEntity(level, pos, BarrelBlockEntity.class)
					.map(be -> BarrelBlockStateModelBase.getMaterialParticleTintColor(be.getMaterials(), level, pos)).orElse(-1);
			if (color != -1) {
				rCol = 0.6F;
				gCol = 0.6F;
				bCol = 0.6F;
			}
		}
		rCol *= (color >> 16 & 255) / 255.0F;
		gCol *= (color >> 8 & 255) / 255.0F;
		bCol *= (color & 255) / 255.0F;
	}

	public static class Factory implements ParticleProvider<CustomTintTerrainParticleData> {
		@Nullable
		@Override
		public Particle createParticle(CustomTintTerrainParticleData type, ClientLevel level, double x, double y, double z, double xSpeed, double ySpeed, double zSpeed, net.minecraft.util.RandomSource random) {
			BlockPos pos = type.getPos();
			BlockState state = type.getState();
			CustomTintTerrainParticle particle = new CustomTintTerrainParticle(level, x, y, z, xSpeed, ySpeed, zSpeed, state, pos);
			particle.sophisticatedCore_updateSprite(state, pos);
			return particle;
		}
	}
}
