package com.felgyle.ir.mail.block;

import com.felgyle.ir.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * Preserves the full ItemStack (contents, address, wax seal) of a placed Package or Sealed Package block.
 */
public class PackageBlockEntity extends BlockEntity {
	private ItemStack storedPackage = ItemStack.EMPTY;

	public PackageBlockEntity(final BlockPos pos, final BlockState state) {
		super(ModBlockEntities.PACKAGE, pos, state);
	}

	public ItemStack getStoredPackage() {
		return this.storedPackage;
	}

	public void setStoredPackage(final ItemStack stack) {
		this.storedPackage = stack;
		this.setChanged();
	}

	@Override
	protected void saveAdditional(final ValueOutput output) {
		super.saveAdditional(output);
		if (!this.storedPackage.isEmpty()) {
			output.store("StoredPackage", ItemStack.CODEC, this.storedPackage);
		}
	}

	@Override
	protected void loadAdditional(final ValueInput input) {
		super.loadAdditional(input);
		this.storedPackage = input.read("StoredPackage", ItemStack.CODEC).orElse(ItemStack.EMPTY);
	}
}
