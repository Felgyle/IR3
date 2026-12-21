package com.felgyle.ir.mail.block;

import com.felgyle.ir.registry.ModBlockEntities;
import com.felgyle.ir.registry.ModEntities;
import com.felgyle.ir.registry.ModSounds;
import com.felgyle.ir.world.entity.PigeonEntity;
import com.mojang.serialization.Codec;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;

/**
 * Stores up to 3 pigeons inside a Pigeonhole, releases them as mail couriers or daytime flyers,
 * and slowly builds up waste_level (scoopable with a shovel for bone meal).
 */
public class PigeonholeBlockEntity extends BlockEntity {
	public static final int MAX_PIGEONS = 3;

	private final List<Integer> storedVariants = new ArrayList<>();
	private int tickCounter = 0;

	public PigeonholeBlockEntity(final BlockPos pos, final BlockState state) {
		super(ModBlockEntities.PIGEONHOLE, pos, state);
	}

	public int getPigeonCount() {
		return this.storedVariants.size();
	}

	public boolean isFull() {
		return this.storedVariants.size() >= MAX_PIGEONS;
	}

	public boolean tryAcceptPigeon(final ServerLevel level, final PigeonEntity pigeon) {
		if (this.isFull()) {
			return false;
		}
		this.storedVariants.add(pigeon.getVariant());
		pigeon.discard();
		this.setChanged();
		BlockState state = this.getBlockState();
		if (state.hasProperty(PigeonholeBlock.WASTE_LEVEL)) {
			int waste = state.getValue(PigeonholeBlock.WASTE_LEVEL);
			if (waste < 5 && level.getRandom().nextFloat() < 0.50F) {
				level.setBlock(this.worldPosition, state.setValue(PigeonholeBlock.WASTE_LEVEL, waste + 1), 3);
			}
		}
		level.playSound(null, this.worldPosition, ModSounds.PIGEONHOLE_ENTER, SoundSource.BLOCKS, 0.8F, 1.0F);
		return true;
	}

	public int releaseCourier(final ServerLevel level, final BlockPos mailboxPos, final int cargoType, final boolean foodBoosted) {
		return this.releaseCourier(level, mailboxPos, cargoType, foodBoosted, null, ItemStack.EMPTY);
	}

	/**
	 * Releases one stored pigeon for a mail pickup mission (optionally flying a live obstacle-avoiding route
	 * directly to {@code directTargetMailbox} when both mailboxes are in the loaded simulation area!).
	 * @return the released pigeon's plumage variant (0..6), or -1 if the pigeonhole is empty.
	 */
	public int releaseCourier(
		final ServerLevel level,
		final BlockPos mailboxPos,
		final int cargoType,
		final boolean foodBoosted,
		final @Nullable BlockPos directTargetMailbox,
		final ItemStack directMailStack
	) {
		if (this.storedVariants.isEmpty()) {
			return -1;
		}
		int variant = this.storedVariants.remove(this.storedVariants.size() - 1);
		this.setChanged();
		Direction facing = this.getBlockState().hasProperty(PigeonholeBlock.FACING)
			? this.getBlockState().getValue(PigeonholeBlock.FACING)
			: Direction.NORTH;
		PigeonEntity pigeon = ModEntities.PIGEON.create(level, EntitySpawnReason.EVENT);
		if (pigeon != null) {
			pigeon.setVariant(variant);
			pigeon.setHomePigeonhole(this.worldPosition);
			pigeon.setPos(
				this.worldPosition.getX() + 0.5D + facing.getStepX() * 0.65D,
				this.worldPosition.getY() + 0.5D,
				this.worldPosition.getZ() + 0.5D + facing.getStepZ() * 0.65D
			);
			pigeon.startPickupMission(mailboxPos, cargoType, foodBoosted, false, directTargetMailbox, directMailStack);
			level.addFreshEntity(pigeon);
			BlockState state = this.getBlockState();
			if (state.hasProperty(PigeonholeBlock.WASTE_LEVEL)) {
				int waste = state.getValue(PigeonholeBlock.WASTE_LEVEL);
				if (waste < 5 && level.getRandom().nextFloat() < 0.45F) {
					level.setBlock(this.worldPosition, state.setValue(PigeonholeBlock.WASTE_LEVEL, waste + 1), 3);
				}
			}
			level.playSound(null, this.worldPosition, ModSounds.PIGEONHOLE_EXIT, SoundSource.BLOCKS, 0.85F, 1.0F);
			return variant;
		}
		return -1;
	}

	public boolean releaseOnePigeon(final ServerLevel level, final boolean asCourier) {
		if (this.storedVariants.isEmpty()) {
			return false;
		}
		int variant = this.storedVariants.remove(this.storedVariants.size() - 1);
		this.setChanged();
		Direction facing = this.getBlockState().hasProperty(PigeonholeBlock.FACING)
			? this.getBlockState().getValue(PigeonholeBlock.FACING)
			: Direction.NORTH;
		PigeonEntity pigeon = ModEntities.PIGEON.create(level, EntitySpawnReason.EVENT);
		if (pigeon != null) {
			pigeon.setVariant(variant);
			pigeon.setHomePigeonhole(this.worldPosition);
			pigeon.setPos(
				this.worldPosition.getX() + 0.5D + facing.getStepX() * 0.65D,
				this.worldPosition.getY() + 0.35D,
				this.worldPosition.getZ() + 0.5D + facing.getStepZ() * 0.65D
			);
			if (asCourier) {
				pigeon.startDirectCourierFlight(PigeonEntity.CARGO_PACKAGE);
			}
			level.addFreshEntity(pigeon);
			level.playSound(null, this.worldPosition, ModSounds.PIGEONHOLE_EXIT, SoundSource.BLOCKS, 0.85F, 1.0F);
			return true;
		}
		return false;
	}

	public void releaseAllPigeons(final ServerLevel level) {
		while (!this.storedVariants.isEmpty()) {
			this.releaseOnePigeon(level, false);
		}
	}

	public static void serverTick(final Level level, final BlockPos pos, final BlockState state, final PigeonholeBlockEntity hole) {
		if (!(level instanceof ServerLevel serverLevel) || hole.storedVariants.isEmpty()) {
			return;
		}
		hole.tickCounter++;
		// Every ~40 seconds with pigeons inside, chance to increase waste level up to 5
		if ((hole.tickCounter % 800) == 0 && state.hasProperty(PigeonholeBlock.WASTE_LEVEL)) {
			int waste = state.getValue(PigeonholeBlock.WASTE_LEVEL);
			if (waste < 5 && serverLevel.getRandom().nextFloat() < 0.35F) {
				serverLevel.setBlock(pos, state.setValue(PigeonholeBlock.WASTE_LEVEL, waste + 1), 3);
			}
		}
		// Release a pigeon during clear daytime every ~60 seconds so they fly around
		if ((hole.tickCounter % 1200) == 0 && !serverLevel.isRaining() && serverLevel.getRandom().nextFloat() < 0.4F) {
			hole.releaseOnePigeon(serverLevel, false);
		}
	}

	@Override
	protected void saveAdditional(final ValueOutput output) {
		super.saveAdditional(output);
		if (!this.storedVariants.isEmpty()) {
			output.store("StoredPigeons", Codec.INT.listOf(), this.storedVariants);
		}
	}

	@Override
	protected void loadAdditional(final ValueInput input) {
		super.loadAdditional(input);
		this.storedVariants.clear();
		input.read("StoredPigeons", Codec.INT.listOf()).ifPresent(this.storedVariants::addAll);
	}
}
