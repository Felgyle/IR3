package com.felgyle.ir.ic2.block;

import com.felgyle.ir.ic2.Ic2BlockEntities;
import com.felgyle.ir.ic2.Ic2Sounds;
import com.felgyle.ir.ic2.energy.EuTier;
import com.felgyle.ir.ic2.energy.IEuInspectable;
import com.felgyle.ir.ic2.energy.IEuSink;
import java.util.List;
import java.util.Set;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import org.jspecify.annotations.Nullable;

/**
 * Classic IC2 High-Voltage Teleporter:
 * - Link two Teleporters using a Frequency Transmitter.
 * - Accepts EV EU (up to 1,000,000 EU buffer) and teleports entities standing on top when powered by Redstone!
 */
public class Ic2TeleporterBlockEntity extends BlockEntity implements IEuSink, IEuInspectable {
	public static final int MAX_ENERGY = 1_000_000;

	private int storedEu = 0;
	private boolean hasTarget = false;
	private BlockPos targetPos = BlockPos.ZERO;
	private String targetDim = "minecraft:overworld";
	private int cooldown = 0;

	public Ic2TeleporterBlockEntity(final BlockPos pos, final BlockState state) {
		super(Ic2BlockEntities.TELEPORTER, pos, state);
	}

	public void setTarget(final ResourceKey<Level> dimension, final BlockPos pos) {
		this.hasTarget = true;
		this.targetDim = dimension.identifier().toString();
		this.targetPos = pos.immutable();
		this.setChanged();
	}

	public boolean hasTarget() {
		return this.hasTarget;
	}

	public BlockPos getTargetPos() {
		return this.targetPos;
	}

	public int getStoredEu() {
		return this.storedEu;
	}

	public static void serverTick(final Level level, final BlockPos pos, final BlockState state, final Ic2TeleporterBlockEntity be) {
		if (!(level instanceof ServerLevel serverLevel)) {
			return;
		}
		if (be.cooldown > 0) {
			be.cooldown--;
		}
		boolean linkedAndPowered = be.hasTarget && serverLevel.hasNeighborSignal(pos);
		if (state.getValue(Ic2TeleporterBlock.ACTIVE) != linkedAndPowered) {
			serverLevel.setBlock(pos, state.setValue(Ic2TeleporterBlock.ACTIVE, linkedAndPowered), Block.UPDATE_ALL);
		}
		if (!linkedAndPowered || be.cooldown > 0) {
			return;
		}

		AABB pad = new AABB(pos.getX(), pos.getY() + 1.0, pos.getZ(), pos.getX() + 1.0, pos.getY() + 2.2, pos.getZ() + 1.0);
		List<LivingEntity> riders = serverLevel.getEntitiesOfClass(LivingEntity.class, pad, LivingEntity::isAlive);
		if (riders.isEmpty()) {
			return;
		}

		ResourceKey<Level> destKey = ResourceKey.create(Registries.DIMENSION, Identifier.parse(be.targetDim));
		ServerLevel destLevel = serverLevel.getServer().getLevel(destKey);
		if (destLevel == null) {
			return;
		}
		boolean crossDim = destLevel != serverLevel;
		double dist = crossDim ? 1000.0D : Math.sqrt(pos.distSqr(be.targetPos));
		int euCost = Math.min(250_000, Math.max(1000, (int) Math.round(dist * 10.0D)));
		if (be.storedEu < euCost) {
			return;
		}

		LivingEntity entity = riders.getFirst();
		be.storedEu -= euCost;
		be.cooldown = 30;
		be.setChanged();

		double tx = be.targetPos.getX() + 0.5D;
		double ty = be.targetPos.getY() + 1.05D;
		double tz = be.targetPos.getZ() + 0.5D;

		serverLevel.sendParticles(ParticleTypes.PORTAL, pos.getX() + 0.5, pos.getY() + 1.2, pos.getZ() + 0.5, 24, 0.4, 0.6, 0.4, 0.15);
		serverLevel.playSound(null, pos, Ic2Sounds.TELEPORT, SoundSource.BLOCKS, 1.0F, 1.0F);
		entity.teleportTo(destLevel, tx, ty, tz, Set.of(), entity.getYRot(), entity.getXRot(), false);
		destLevel.sendParticles(ParticleTypes.PORTAL, tx, ty + 0.5, tz, 24, 0.4, 0.6, 0.4, 0.15);
		destLevel.playSound(null, be.targetPos, Ic2Sounds.TELEPORT, SoundSource.BLOCKS, 1.0F, 1.05F);
	}

	@Override
	public boolean canConnectEu(final Direction side) {
		return true;
	}

	@Override
	public boolean acceptsEuFrom(final Direction side) {
		return true;
	}

	@Override
	public int getMaxInputPacket() {
		return EuTier.EV.maxPacket();
	}

	@Override
	public int getDemandedEu() {
		return Math.max(0, MAX_ENERGY - this.storedEu);
	}

	@Override
	public int injectEu(final Direction fromSide, final int amount, final int packetVoltage) {
		int accepted = Math.min(getDemandedEu(), amount);
		if (accepted > 0) {
			this.storedEu += accepted;
			this.setChanged();
		}
		return accepted;
	}

	@Override
	public Component getEuReaderReport() {
		String targetInfo = this.hasTarget
			? String.format(" -> (%d, %d, %d)", this.targetPos.getX(), this.targetPos.getY(), this.targetPos.getZ())
			: " (unlinked)";
		return Component.literal(String.format("Teleporter | %,d / %,d EU%s", this.storedEu, MAX_ENERGY, targetInfo))
			.withStyle(ChatFormatting.AQUA);
	}

	@Override
	protected void loadAdditional(final ValueInput input) {
		super.loadAdditional(input);
		this.storedEu = input.getIntOr("StoredEu", 0);
		this.hasTarget = input.getBooleanOr("HasTarget", false);
		this.targetPos = new BlockPos(
			input.getIntOr("TargetX", 0),
			input.getIntOr("TargetY", 0),
			input.getIntOr("TargetZ", 0)
		);
		this.targetDim = input.getStringOr("TargetDim", "minecraft:overworld");
	}

	@Override
	protected void saveAdditional(final ValueOutput output) {
		super.saveAdditional(output);
		output.putInt("StoredEu", this.storedEu);
		output.putBoolean("HasTarget", this.hasTarget);
		output.putInt("TargetX", this.targetPos.getX());
		output.putInt("TargetY", this.targetPos.getY());
		output.putInt("TargetZ", this.targetPos.getZ());
		output.putString("TargetDim", this.targetDim);
	}
}
