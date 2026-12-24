package com.felgyle.ir.world.level.block.entity;

import com.felgyle.ir.registry.ModBlockEntities;
import com.felgyle.ir.registry.ModItems;
import com.felgyle.ir.world.item.PlushieItem;
import com.felgyle.ir.world.level.block.PlushieBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ResolvableProfile;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;

/**
 * Stores the owning player's ResolvableProfile for a placed Plushie block and drives the client-side
 * squash-and-stretch tap animation via block events.
 */
public class PlushieBlockEntity extends BlockEntity {
	public static final int EVENT_TAP = 1;

	private @Nullable ResolvableProfile ownerProfile;
	private long lastTapClientMs = 0L;

	public PlushieBlockEntity(final BlockPos pos, final BlockState state) {
		super(ModBlockEntities.PLUSHIE, pos, state);
	}

	public @Nullable ResolvableProfile getOwnerProfile() {
		return this.ownerProfile;
	}

	public void setOwnerProfile(final @Nullable ResolvableProfile profile) {
		this.ownerProfile = profile;
		this.setChanged();
		if (this.level != null && !this.level.isClientSide()) {
			BlockState st = this.getBlockState();
			this.level.sendBlockUpdated(this.worldPosition, st, st, Block.UPDATE_ALL);
		}
	}

	public long getLastTapClientMs() {
		return this.lastTapClientMs;
	}

	public ItemStack createItemStack() {
		ItemStack stack = new ItemStack(ModItems.PLUSHIE);
		if (this.ownerProfile != null) {
			stack.set(DataComponents.PROFILE, this.ownerProfile);
		}
		boolean showCape = !this.getBlockState().hasProperty(PlushieBlock.SHOW_CAPE)
			|| this.getBlockState().getValue(PlushieBlock.SHOW_CAPE);
		PlushieItem.setCapeEnabled(stack, showCape);
		return stack;
	}

	@Override
	public boolean triggerEvent(final int id, final int data) {
		if (id == EVENT_TAP) {
			this.lastTapClientMs = System.currentTimeMillis();
			return true;
		}
		return super.triggerEvent(id, data);
	}

	@Override
	protected void saveAdditional(final ValueOutput output) {
		super.saveAdditional(output);
		if (this.ownerProfile != null) {
			output.store("OwnerProfile", ResolvableProfile.CODEC, this.ownerProfile);
		}
	}

	@Override
	protected void loadAdditional(final ValueInput input) {
		super.loadAdditional(input);
		this.ownerProfile = input.read("OwnerProfile", ResolvableProfile.CODEC).orElse(null);
	}

	@Override
	public CompoundTag getUpdateTag(final HolderLookup.Provider registries) {
		return this.saveWithoutMetadata(registries);
	}

	@Override
	public @Nullable Packet<ClientGamePacketListener> getUpdatePacket() {
		return ClientboundBlockEntityDataPacket.create(this);
	}
}
