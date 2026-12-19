package com.okoro4ok.ir.world.level.block.entity;

import com.okoro4ok.ir.registry.ModBlockEntities;
import com.okoro4ok.ir.registry.ModSounds;
import com.okoro4ok.ir.world.inventory.CrucibleMenu;
import com.okoro4ok.ir.world.level.block.CrucibleBlock;
import com.okoro4ok.ir.world.level.block.CrucibleContent;
import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * 5-slot inventory block entity (4 inputs + 1 output) for the Crucible.
 * Tracks smelting progress, active input droplet mask, and cumulative smelted ingot count for slag darkening.
 */
public class CrucibleBlockEntity extends RandomizableContainerBlockEntity {
	public static final int CONTAINER_SIZE = CrucibleMenu.CONTAINER_SLOT_COUNT;
	private static final Component DEFAULT_NAME = Component.translatable("container.ir.crucible");

	// melting_pot_heating_up_metals_to_boiling_point.ogg is ~8.36s (~167 ticks); replay cleanly every 160 ticks while smelting
	private static final int BOILING_SOUND_INTERVAL_TICKS = 160;

	private NonNullList<ItemStack> items = NonNullList.withSize(CONTAINER_SIZE, ItemStack.EMPTY);
	private int progress = 0;
	private int maxProgress = 80;
	private int activeInputMask = 0;
	private int smeltedCount = 0;
	private int boilingSoundCooldown = 0;

	private final ContainerData dataAccess = new ContainerData() {
		@Override
		public int get(final int index) {
			return switch (index) {
				case 0 -> CrucibleBlockEntity.this.progress;
				case 1 -> CrucibleBlockEntity.this.maxProgress;
				case 2 -> CrucibleBlockEntity.this.activeInputMask;
				default -> 0;
			};
		}

		@Override
		public void set(final int index, final int value) {
			switch (index) {
				case 0 -> CrucibleBlockEntity.this.progress = value;
				case 1 -> CrucibleBlockEntity.this.maxProgress = Math.max(1, value);
				case 2 -> CrucibleBlockEntity.this.activeInputMask = value;
				default -> {
				}
			}
		}

		@Override
		public int getCount() {
			return CrucibleMenu.DATA_COUNT;
		}
	};

	public CrucibleBlockEntity(final BlockPos worldPosition, final BlockState blockState) {
		super(ModBlockEntities.CRUCIBLE, worldPosition, blockState);
	}

	public int getSmeltedCount() {
		return this.smeltedCount;
	}

	public void resetMeltState() {
		this.progress = 0;
		this.activeInputMask = 0;
		this.smeltedCount = 0;
		this.boilingSoundCooldown = 0;
		this.setChanged();
	}

	public static void serverTick(
		final Level level,
		final BlockPos pos,
		final BlockState state,
		final CrucibleBlockEntity crucible
	) {
		if (crucible.boilingSoundCooldown > 0) {
			crucible.boilingSoundCooldown--;
		}

		CrucibleContent content = state.getValue(CrucibleBlock.CONTENT);
		if (!content.canSmelt()) {
			if (crucible.progress != 0 || crucible.activeInputMask != 0) {
				crucible.progress = 0;
				crucible.activeInputMask = 0;
				crucible.setChanged();
			}
			return;
		}

		CrucibleRecipes.Match match = CrucibleRecipes.findMatch(crucible);
		if (match == null) {
			if (crucible.progress != 0 || crucible.activeInputMask != 0) {
				crucible.progress = 0;
				crucible.activeInputMask = 0;
				crucible.setChanged();
			}
			return;
		}

		if (crucible.boilingSoundCooldown <= 0) {
			level.playSound(null, pos, ModSounds.CRUCIBLE_BOILING, SoundSource.BLOCKS, 0.7F, 1.0F);
			crucible.boilingSoundCooldown = BOILING_SOUND_INTERVAL_TICKS;
		}

		crucible.maxProgress = match.recipe().smeltTime();
		crucible.activeInputMask = match.activeInputMask();
		crucible.progress++;
		if (crucible.progress >= crucible.maxProgress) {
			crucible.completeRecipe(level, pos, state, match);
		} else {
			crucible.setChanged();
		}
	}

	private void completeRecipe(
		final Level level,
		final BlockPos pos,
		final BlockState state,
		final CrucibleRecipes.Match match
	) {
		for (int slot = 0; slot < CrucibleMenu.INPUT_SLOT_COUNT; slot++) {
			int consume = match.consumeCounts()[slot];
			if (consume > 0) {
				this.items.get(slot).shrink(consume);
				if (this.items.get(slot).isEmpty()) {
					this.items.set(slot, ItemStack.EMPTY);
				}
			}
		}

		ItemStack output = this.items.get(CrucibleMenu.OUTPUT_SLOT);
		ItemStack produced = match.recipe().createResult();
		if (output.isEmpty()) {
			this.items.set(CrucibleMenu.OUTPUT_SLOT, produced);
		} else {
			output.grow(produced.getCount());
		}

		this.progress = 0;
		this.activeInputMask = 0;
		this.smeltedCount += produced.getCount();

		CrucibleContent nextContent = CrucibleContent.forSmeltedCount(this.smeltedCount);
		if (state.getValue(CrucibleBlock.CONTENT) != nextContent) {
			level.setBlock(pos, state.setValue(CrucibleBlock.CONTENT, nextContent), Block.UPDATE_ALL);
		}
		level.playSound(null, pos, ModSounds.CRUCIBLE_INGOT_CASTING, SoundSource.BLOCKS, 0.85F, 0.95F + level.getRandom().nextFloat() * 0.1F);
		this.setChanged();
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
		this.smeltedCount = input.getIntOr("SmeltedCount", 0);
	}

	@Override
	protected void saveAdditional(final ValueOutput output) {
		super.saveAdditional(output);
		if (!this.trySaveLootTable(output)) {
			ContainerHelper.saveAllItems(output, this.items);
		}
		output.putInt("Progress", this.progress);
		output.putInt("SmeltedCount", this.smeltedCount);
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
		return new CrucibleMenu(containerId, inventory, this, this.dataAccess);
	}
}
