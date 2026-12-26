package com.felgyle.ir.ic2.entity;

import com.felgyle.ir.ic2.Ic2Blocks;
import com.felgyle.ir.ic2.Ic2Items;
import com.felgyle.ir.ic2.energy.EuItemHelper;
import com.felgyle.ir.ic2.energy.EuTier;
import java.util.function.Supplier;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.minecart.AbstractMinecart;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

/**
 * IC2 Classic Energy Storage Minecarts (BatBox, MFE, MFSU, PESU, ESU, ISU):
 * transport high-capacity EU along Minecraft rails and automatically charge/discharge
 * at EU Loaders & EU Unloaders while preserving stored EU when picked up!
 */
public class Ic2EnergyMinecartEntity extends AbstractMinecart {
	public enum CartTier {
		BATBOX("batbox_minecart", EuTier.LV, 40_000, 32, () -> Ic2Blocks.BATBOX, () -> Ic2Items.BATBOX_MINECART),
		MFE("mfe_minecart", EuTier.MV, 600_000, 128, () -> Ic2Blocks.MFE, () -> Ic2Items.MFE_MINECART),
		MFSU("mfsu_minecart", EuTier.HV, 10_000_000, 512, () -> Ic2Blocks.MFSU, () -> Ic2Items.MFSU_MINECART),
		PESU("pesu_minecart", EuTier.LV, 200_000, 64, () -> Ic2Blocks.PESU, () -> Ic2Items.PESU_MINECART),
		ESU("esu_minecart", EuTier.EV, 40_000_000, 2048, () -> Ic2Blocks.ESU, () -> Ic2Items.ESU_MINECART),
		ISU("isu_minecart", EuTier.IV, 200_000_000, 8192, () -> Ic2Blocks.ISU, () -> Ic2Items.ISU_MINECART);

		public final String id;
		public final EuTier tier;
		public final int capacity;
		public final int transfer;
		public final Supplier<Block> displayBlock;
		public final Supplier<Item> dropItem;

		CartTier(
			final String id,
			final EuTier tier,
			final int capacity,
			final int transfer,
			final Supplier<Block> displayBlock,
			final Supplier<Item> dropItem
		) {
			this.id = id;
			this.tier = tier;
			this.capacity = capacity;
			this.transfer = transfer;
			this.displayBlock = displayBlock;
			this.dropItem = dropItem;
		}
	}

	private final CartTier cartTier;
	private int storedEu = 0;

	public Ic2EnergyMinecartEntity(final EntityType<? extends Ic2EnergyMinecartEntity> type, final Level level, final CartTier cartTier) {
		super(type, level);
		this.cartTier = cartTier;
	}

	public CartTier getCartTier() {
		return this.cartTier;
	}

	public int getStoredEu() {
		return this.storedEu;
	}

	public void setStoredEu(final int eu) {
		this.storedEu = Math.max(0, Math.min(this.cartTier.capacity, eu));
	}

	public int addEu(final int amount) {
		int space = Math.max(0, this.cartTier.capacity - this.storedEu);
		int accepted = Math.min(space, Math.min(this.cartTier.transfer, Math.max(0, amount)));
		this.storedEu += accepted;
		return accepted;
	}

	public int extractEu(final int maxAmount) {
		int taken = Math.min(this.storedEu, Math.min(this.cartTier.transfer, Math.max(0, maxAmount)));
		this.storedEu -= taken;
		return taken;
	}

	@Override
	public InteractionResult interact(final Player player, final InteractionHand hand, final Vec3 location) {
		if (!this.level().isClientSide()) {
			player.sendOverlayMessage(Component.literal(String.format(
				"%s Cart (%s) | %,d / %,d EU",
				this.cartTier.name(), this.cartTier.tier.shortName(), this.storedEu, this.cartTier.capacity
			)).withStyle(this.cartTier.tier.color()));
		}
		return InteractionResult.SUCCESS;
	}

	@Override
	public BlockState getDefaultDisplayBlockState() {
		return this.cartTier.displayBlock.get().defaultBlockState();
	}

	@Override
	protected Item getDropItem() {
		return this.cartTier.dropItem.get();
	}

	@Override
	public ItemStack getPickResult() {
		ItemStack st = new ItemStack(this.getDropItem());
		if (this.storedEu > 0) {
			EuItemHelper.setEu(st, this.storedEu);
		}
		return st;
	}

	@Override
	public void destroy(final ServerLevel level, final DamageSource source) {
		this.discard();
		ItemStack drop = this.getPickResult();
		this.spawnAtLocation(level, drop);
	}

	@Override
	protected void readAdditionalSaveData(final ValueInput input) {
		super.readAdditionalSaveData(input);
		this.storedEu = Math.max(0, Math.min(this.cartTier.capacity, input.getIntOr("StoredEu", 0)));
	}

	@Override
	protected void addAdditionalSaveData(final ValueOutput output) {
		super.addAdditionalSaveData(output);
		output.putInt("StoredEu", this.storedEu);
	}
}
