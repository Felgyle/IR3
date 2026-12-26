package com.felgyle.ir.ic2.block;

import com.felgyle.ir.ic2.Ic2BlockEntities;
import com.felgyle.ir.ic2.Ic2Sounds;
import com.felgyle.ir.ic2.armor.Ic2ArmorHandler;
import com.felgyle.ir.ic2.energy.EuTier;
import com.felgyle.ir.ic2.energy.IEuConductor;
import com.felgyle.ir.ic2.energy.IEuInspectable;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

/**
 * Block entity for IC2 Classic cables: conducts EU, tracks EU/t for EU-Reader,
 * melts on voltage overload, drives Detector Cable redstone output, and shocks on uninsulated live wire.
 */
public class Ic2CableBlockEntity extends BlockEntity implements IEuConductor, IEuInspectable {
	private int euThisTick = 0;
	private int lastTickEu = 0;
	private int peakPacketThisTick = 0;
	private int shockCooldown = 0;

	public Ic2CableBlockEntity(final BlockPos pos, final BlockState state) {
		super(Ic2BlockEntities.CABLE, pos, state);
	}

	public CableType getCableType() {
		if (this.getBlockState().getBlock() instanceof Ic2CableBlock cable) {
			return cable.getCableType();
		}
		return CableType.COPPER_INSULATED;
	}

	public static void serverTick(final Level level, final BlockPos pos, final BlockState state, final Ic2CableBlockEntity be) {
		if (!(level instanceof ServerLevel serverLevel)) {
			return;
		}
		be.lastTickEu = be.euThisTick;
		int packetV = be.peakPacketThisTick;
		be.euThisTick = 0;
		be.peakPacketThisTick = 0;

		CableType type = be.getCableType();
		if (type.special() == CableType.Special.DETECTOR) {
			boolean active = be.lastTickEu > 0;
			if (state.getValue(Ic2CableBlock.POWERED) != active) {
				serverLevel.setBlock(pos, state.setValue(Ic2CableBlock.POWERED, active), Block.UPDATE_ALL);
			}
		}

		if (be.shockCooldown > 0) {
			be.shockCooldown--;
		}
		if (!type.isFullyInsulated() && be.lastTickEu > 0 && be.shockCooldown == 0) {
			AABB box = new AABB(pos).inflate(0.15);
			List<LivingEntity> victims = serverLevel.getEntitiesOfClass(LivingEntity.class, box, LivingEntity::isAlive);
			if (!victims.isEmpty()) {
				float damage = packetV >= EuTier.HV.maxPacket() ? 6.0F : (packetV >= EuTier.MV.maxPacket() ? 4.0F : 2.0F);
				for (LivingEntity victim : victims) {
					if (!Ic2ArmorHandler.isCableInsulated(victim)) {
						victim.hurtServer(serverLevel, serverLevel.damageSources().lightningBolt(), damage);
					}
				}
				serverLevel.sendParticles(ParticleTypes.ELECTRIC_SPARK, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 6, 0.25, 0.25, 0.25, 0.08);
				be.shockCooldown = 10;
			}
		}
	}

	@Override
	public boolean canConnectEu(final Direction side) {
		return true;
	}

	@Override
	public int getMaxPacket() {
		return this.getCableType().maxPacket();
	}

	@Override
	public double getEuLossPerBlock() {
		return this.getCableType().lossPerBlock();
	}

	@Override
	public boolean isConducting() {
		CableType type = this.getCableType();
		if (type.special() == CableType.Special.SPLITTER) {
			return !this.getBlockState().getValue(Ic2CableBlock.POWERED);
		}
		return true;
	}

	@Override
	public boolean isInsulated() {
		return this.getCableType().isFullyInsulated();
	}

	@Override
	public void onEuPassed(final int euDelivered, final int packetVoltage) {
		this.euThisTick += euDelivered;
		if (packetVoltage > this.peakPacketThisTick) {
			this.peakPacketThisTick = packetVoltage;
		}
	}

	@Override
	public void onCableOverload(final int packetVoltage) {
		if (this.level instanceof ServerLevel serverLevel) {
			serverLevel.playSound(null, this.worldPosition, Ic2Sounds.OVERLOAD, SoundSource.BLOCKS, 0.9F, 1.15F);
			serverLevel.sendParticles(
				ParticleTypes.FLAME,
				this.worldPosition.getX() + 0.5,
				this.worldPosition.getY() + 0.5,
				this.worldPosition.getZ() + 0.5,
				10,
				0.25,
				0.25,
				0.25,
				0.04
			);
			serverLevel.setBlockAndUpdate(this.worldPosition, Blocks.AIR.defaultBlockState());
		}
	}

	@Override
	public Component getEuReaderReport() {
		CableType type = this.getCableType();
		EuTier tier = EuTier.forPacket(type.maxPacket());
		return Component.literal(String.format(
			"EU/t: %d | Max: %d EU/t (%s) | Loss: %.3f/blk",
			this.lastTickEu,
			type.maxPacket(),
			tier.shortName(),
			type.lossPerBlock()
		)).withStyle(tier.color());
	}
}
