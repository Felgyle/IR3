package com.felgyle.ir.mail.block;

import com.felgyle.ir.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * Preserves the written text, author, and address of a placed Letter block.
 */
public class LetterBlockEntity extends BlockEntity {
	private ItemStack storedLetter = ItemStack.EMPTY;

	public LetterBlockEntity(final BlockPos pos, final BlockState state) {
		super(ModBlockEntities.LETTER, pos, state);
	}

	public ItemStack getStoredLetter() {
		return this.storedLetter;
	}

	public void setStoredLetter(final ItemStack stack) {
		this.storedLetter = stack;
		this.setChanged();
	}

	@Override
	protected void saveAdditional(final ValueOutput output) {
		super.saveAdditional(output);
		if (!this.storedLetter.isEmpty()) {
			output.store("StoredLetter", ItemStack.CODEC, this.storedLetter);
		}
	}

	@Override
	protected void loadAdditional(final ValueInput input) {
		super.loadAdditional(input);
		this.storedLetter = input.read("StoredLetter", ItemStack.CODEC).orElse(ItemStack.EMPTY);
	}
}
