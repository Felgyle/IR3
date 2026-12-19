package com.okoro4ok.ir.world.level.block.entity;

import com.okoro4ok.ir.registry.ModBlockEntities;
import com.okoro4ok.ir.registry.ModSounds;
import com.okoro4ok.ir.world.inventory.SewingTableMenu;
import com.okoro4ok.ir.world.level.block.SewingTableBlock;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.Containers;
import net.minecraft.world.entity.ContainerUser;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.ContainerOpenersCounter;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * 10-slot inventory block entity (3x3 input grid + 1 output) for the Sewing Table.
 * Runs shaped tailoring recipes, tracks open GUI viewers, syncs working state for spool animation,
 * and coordinates cancellable client working sound + server stop-working sound.
 */
public class SewingTableBlockEntity extends RandomizableContainerBlockEntity {
	public static final int CONTAINER_SIZE = SewingTableMenu.CONTAINER_SLOT_COUNT;
	private static final Component DEFAULT_NAME = Component.translatable("container.ir.sewing_table");
	// Brief pause after stop_working.ogg so completion sound isn't masked immediately if player stays in GUI
	private static final int STOP_SOUND_COOLDOWN_TICKS = 30;
	private static final float SPOOL_SPIN_DEGREES_PER_TICK = 14.0F;

	private static Consumer<SewingTableBlockEntity> clientSoundHook = table -> {
	};

	private NonNullList<ItemStack> items = NonNullList.withSize(CONTAINER_SIZE, ItemStack.EMPTY);
	private int progress = 0;
	private int maxProgress = SewingTableRecipes.DEFAULT_SEW_TIME;
	private int stopSoundCooldown = 0;
	private boolean wasWorking = false;
	private boolean workingSoundActive = false;

	// Client-side smooth spool rotation state
	private float spinAngle = 0.0F;
	private float prevSpinAngle = 0.0F;

	private final ContainerOpenersCounter openersCounter = new ContainerOpenersCounter() {
		@Override
		protected void onOpen(final Level level, final BlockPos pos, final BlockState state) {
		}

		@Override
		protected void onClose(final Level level, final BlockPos pos, final BlockState state) {
		}

		@Override
		protected void openerCountChanged(
			final Level level,
			final BlockPos pos,
			final BlockState state,
			final int oldCount,
			final int newCount
		) {
		}

		@Override
		public boolean isOwnContainer(final Player player) {
			return player.containerMenu instanceof SewingTableMenu menu
				&& menu.isForContainer(SewingTableBlockEntity.this);
		}
	};

	private final ContainerData dataAccess = new ContainerData() {
		@Override
		public int get(final int index) {
			return switch (index) {
				case 0 -> SewingTableBlockEntity.this.progress;
				case 1 -> SewingTableBlockEntity.this.maxProgress;
				case 2 -> SewingTableBlockEntity.this.isCurrentlyWorking() ? 1 : 0;
				default -> 0;
			};
		}

		@Override
		public void set(final int index, final int value) {
			switch (index) {
				case 0 -> SewingTableBlockEntity.this.progress = value;
				case 1 -> SewingTableBlockEntity.this.maxProgress = Math.max(1, value);
				default -> {
				}
			}
		}

		@Override
		public int getCount() {
			return SewingTableMenu.DATA_COUNT;
		}
	};

	public SewingTableBlockEntity(final BlockPos worldPosition, final BlockState blockState) {
		super(ModBlockEntities.SEWING_TABLE, worldPosition, blockState);
	}

	public static void setClientSoundHook(final Consumer<SewingTableBlockEntity> hook) {
		clientSoundHook = hook;
	}

	private boolean isCurrentlyWorking() {
		BlockState state = this.getBlockState();
		return state.hasProperty(SewingTableBlock.WORKING) && state.getValue(SewingTableBlock.WORKING);
	}

	public boolean shouldPlayWorkingSound() {
		return this.workingSoundActive && this.isCurrentlyWorking();
	}

	public float getSpinAngle(final float partialTick) {
		return Mth.lerp(partialTick, this.prevSpinAngle, this.spinAngle);
	}

	public static void clientTick(
		final Level level,
		final BlockPos pos,
		final BlockState state,
		final SewingTableBlockEntity table
	) {
		table.prevSpinAngle = table.spinAngle;
		if (state.hasProperty(SewingTableBlock.WORKING) && state.getValue(SewingTableBlock.WORKING)) {
			table.spinAngle = (table.spinAngle + SPOOL_SPIN_DEGREES_PER_TICK) % 360.0F;
			if (table.spinAngle < table.prevSpinAngle) {
				table.prevSpinAngle -= 360.0F;
			}
		}
		clientSoundHook.accept(table);
	}

	public static void serverTick(
		final Level level,
		final BlockPos pos,
		final BlockState state,
		final SewingTableBlockEntity table
	) {
		if (table.stopSoundCooldown > 0) {
			table.stopSoundCooldown--;
		}
		if (table.openersCounter.getOpenerCount() > 0 && level.getGameTime() % 20L == 0L) {
			table.openersCounter.recheckOpeners(level, pos, state);
		}

		boolean craftedNow = false;
		SewingTableRecipes.Match match = SewingTableRecipes.findMatch(table);
		if (match != null) {
			table.maxProgress = match.recipe().sewTime();
			table.progress++;
			if (table.progress >= table.maxProgress) {
				table.completeRecipe(level, pos, match);
				craftedNow = true;
			} else {
				table.setChanged();
			}
		} else if (table.progress != 0) {
			table.progress = 0;
			table.setChanged();
		}

		boolean hasViewer = table.openersCounter.getOpenerCount() > 0;
		boolean workingNow = hasViewer || SewingTableRecipes.findMatch(table) != null;

		BlockState updatedState = state;
		if (state.hasProperty(SewingTableBlock.WORKING) && state.getValue(SewingTableBlock.WORKING) != workingNow) {
			updatedState = state.setValue(SewingTableBlock.WORKING, workingNow);
			level.setBlock(pos, updatedState, Block.UPDATE_ALL);
		}

		boolean nextSoundActive = workingNow && table.stopSoundCooldown <= 0;
		if (table.workingSoundActive != nextSoundActive) {
			table.workingSoundActive = nextSoundActive;
			table.setChanged();
			level.sendBlockUpdated(pos, updatedState, updatedState, Block.UPDATE_CLIENTS);
		}

		if (!workingNow && table.wasWorking && !craftedNow && table.stopSoundCooldown <= 0) {
			level.playSound(null, pos, ModSounds.SEWING_TABLE_STOP_WORKING, SoundSource.BLOCKS, 0.75F, 1.0F);
		}
		table.wasWorking = workingNow;
	}

	private void completeRecipe(
		final Level level,
		final BlockPos pos,
		final SewingTableRecipes.Match match
	) {
		for (int slot = 0; slot < SewingTableMenu.INPUT_SLOT_COUNT; slot++) {
			ItemStack stack = this.items.get(slot);
			if (stack.isEmpty()) {
				continue;
			}
			ItemStackTemplate remainder = stack.getItem().getCraftingRemainder();
			ItemStack remainderStack = remainder != null ? remainder.create() : ItemStack.EMPTY;
			stack.shrink(1);
			if (stack.isEmpty()) {
				this.items.set(slot, remainderStack);
			} else if (!remainderStack.isEmpty()) {
				Containers.dropItemStack(level, pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5, remainderStack);
			}
		}

		ItemStack output = this.items.get(SewingTableMenu.OUTPUT_SLOT);
		ItemStack produced = match.recipe().createResult();
		if (output.isEmpty()) {
			this.items.set(SewingTableMenu.OUTPUT_SLOT, produced);
		} else {
			output.grow(produced.getCount());
		}

		this.progress = 0;
		this.workingSoundActive = false;
		this.stopSoundCooldown = STOP_SOUND_COOLDOWN_TICKS;
		level.playSound(null, pos, ModSounds.SEWING_TABLE_STOP_WORKING, SoundSource.BLOCKS, 0.75F, 1.0F);
		this.setChanged();
	}

	@Override
	public Packet<ClientGamePacketListener> getUpdatePacket() {
		return ClientboundBlockEntityDataPacket.create(this);
	}

	@Override
	public CompoundTag getUpdateTag(final HolderLookup.Provider registries) {
		return this.saveCustomOnly(registries);
	}

	@Override
	public void startOpen(final ContainerUser user) {
		if (!this.remove && !user.getLivingEntity().isSpectator() && this.level != null) {
			this.openersCounter.incrementOpeners(
				user.getLivingEntity(),
				this.level,
				this.getBlockPos(),
				this.getBlockState(),
				user.getContainerInteractionRange()
			);
		}
	}

	@Override
	public void stopOpen(final ContainerUser user) {
		if (!this.remove && !user.getLivingEntity().isSpectator() && this.level != null) {
			this.openersCounter.decrementOpeners(
				user.getLivingEntity(),
				this.level,
				this.getBlockPos(),
				this.getBlockState()
			);
		}
	}

	@Override
	public int getContainerSize() {
		return CONTAINER_SIZE;
	}

	@Override
	protected Component getDefaultName() {
		return DEFAULT_NAME;
	}

	@Override
	protected void loadAdditional(final ValueInput input) {
		super.loadAdditional(input);
		this.items = NonNullList.withSize(this.getContainerSize(), ItemStack.EMPTY);
		if (!this.tryLoadLootTable(input)) {
			ContainerHelper.loadAllItems(input, this.items);
		}
		this.progress = input.getIntOr("Progress", 0);
		this.workingSoundActive = input.getBooleanOr("WorkingSound", false);
	}

	@Override
	protected void saveAdditional(final ValueOutput output) {
		super.saveAdditional(output);
		if (!this.trySaveLootTable(output)) {
			ContainerHelper.saveAllItems(output, this.items);
		}
		output.putInt("Progress", this.progress);
		output.putBoolean("WorkingSound", this.workingSoundActive);
	}

	@Override
	protected NonNullList<ItemStack> getItems() {
		return this.items;
	}

	@Override
	protected void setItems(final NonNullList<ItemStack> items) {
		this.items = items;
	}

	@Override
	protected AbstractContainerMenu createMenu(final int containerId, final Inventory inventory) {
		return new SewingTableMenu(containerId, inventory, this, this.dataAccess);
	}
}
