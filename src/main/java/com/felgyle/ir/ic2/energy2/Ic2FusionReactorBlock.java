package com.felgyle.ir.ic2.energy2;

import com.felgyle.ir.ic2.Ic2BlockEntities;
import com.felgyle.ir.ic2.Ic2Items;
import com.felgyle.ir.ic2.Ic2Menus;
import com.felgyle.ir.ic2.Ic2Sounds;
import com.felgyle.ir.ic2.energy.EuEnergyNet;
import com.felgyle.ir.ic2.energy.EuItemHelper;
import com.felgyle.ir.ic2.energy.EuTier;
import com.felgyle.ir.ic2.energy.IElectricItem;
import com.felgyle.ir.ic2.energy.IEuInspectable;
import com.felgyle.ir.ic2.energy.IEuSource;
import com.felgyle.ir.ic2.energy.IWrenchable;
import com.felgyle.ir.ic2.menu.Ic2GenericMachineMenu;
import com.felgyle.ir.ic2.menu.Ic2PanelLayout;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.BlockHitResult;
import org.jspecify.annotations.Nullable;

/**
 * LuV Fusion Reactor: fuses Plasma Cores / Plasma Cells + Electrolyzed Water Cells
 * to generate a colossal 16,384 EU/t (LuV tier!) into the EnergyNet.
 */
public class Ic2FusionReactorBlock extends Block implements EntityBlock, IWrenchable {
	public Ic2FusionReactorBlock(final BlockBehaviour.Properties properties) {
		super(properties);
	}

	@Override
	public BlockEntity newBlockEntity(final BlockPos pos, final BlockState state) {
		return new Be(pos, state);
	}

	@Override
	public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(final Level level, final BlockState state, final BlockEntityType<T> type) {
		return level.isClientSide() || type != Ic2BlockEntities.FUSION_REACTOR ? null : (lvl, p, st, be) -> Be.serverTick(lvl, p, st, (Be) be);
	}

	@Override
	protected @Nullable MenuProvider getMenuProvider(final BlockState state, final Level level, final BlockPos pos) {
		return level.getBlockEntity(pos) instanceof MenuProvider mp ? mp : null;
	}

	@Override
	protected InteractionResult useWithoutItem(final BlockState state, final Level level, final BlockPos pos, final Player player, final BlockHitResult hit) {
		if (!level.isClientSide() && level.getBlockEntity(pos) instanceof Be be) {
			player.openMenu(be);
		}
		return InteractionResult.SUCCESS;
	}

	@Override
	protected void affectNeighborsAfterRemoval(final BlockState state, final ServerLevel level, final BlockPos pos, final boolean movedByPiston) {
		Containers.updateNeighboursAfterDestroy(state, level, pos);
	}

	@Override
	public boolean wrenchDismantle(final Level level, final BlockPos pos, final BlockState state, final Player player) {
		if (level.getBlockEntity(pos) instanceof Be be) {
			Containers.dropContents(level, pos, be);
		}
		level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
		level.addFreshEntity(new ItemEntity(level, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, new ItemStack(this)));
		return true;
	}

	public static class Be extends BaseContainerBlockEntity implements IEuSource, IEuInspectable {
		public static final int SLOT_PLASMA = 0;
		public static final int SLOT_DEUTERIUM = 1;
		public static final int SLOT_EMPTY_OUT = 2;
		public static final int SLOT_CHARGE = 3;
		public static final int MAX_EU = 20_000_000;
		public static final int OUTPUT_RATE = 16_384;

		private NonNullList<ItemStack> items = NonNullList.withSize(4, ItemStack.EMPTY);
		private int storedEu = 0;
		private int burnTicks = 0;
		private int maxBurnTicks = 1;
		private int currentOut = 0;

		private final ContainerData data = new ContainerData() {
			@Override
			public int get(final int i) {
				return switch (i) {
					case 0 -> Be.this.storedEu & 0xFFFF;
					case 1 -> (Be.this.storedEu >>> 16) & 0xFFFF;
					case 2 -> MAX_EU & 0xFFFF;
					case 3 -> (MAX_EU >>> 16) & 0xFFFF;
					case 4 -> Be.this.burnTicks;
					case 5 -> Be.this.maxBurnTicks;
					case 7 -> Be.this.currentOut;
					default -> 0;
				};
			}

			@Override
			public void set(final int i, final int v) {
			}

			@Override
			public int getCount() {
				return Ic2GenericMachineMenu.DATA_COUNT;
			}
		};

		public Be(final BlockPos pos, final BlockState state) {
			super(Ic2BlockEntities.FUSION_REACTOR, pos, state);
		}

		public static void serverTick(final Level level, final BlockPos pos, final BlockState state, final Be be) {
			if (!(level instanceof ServerLevel serverLevel)) {
				return;
			}
			boolean dirty = false;
			if (be.burnTicks <= 0 && be.storedEu < MAX_EU) {
				ItemStack plasma = be.items.get(SLOT_PLASMA);
				ItemStack deut = be.items.get(SLOT_DEUTERIUM);
				int fuelTicks = 0;
				if (plasma.is(Ic2Items.PLASMA_CORE)) fuelTicks = 600;
				else if (plasma.is(Ic2Items.PLASMA_CELL)) fuelTicks = 250;
				if (fuelTicks > 0 && (deut.is(Ic2Items.ELECTROLYZED_WATER_CELL) || deut.is(Ic2Items.WATER_CELL))) {
					ItemStack out = be.items.get(SLOT_EMPTY_OUT);
					if (out.isEmpty() || (out.is(Ic2Items.EMPTY_CELL) && out.getCount() < out.getMaxStackSize())) {
						plasma.shrink(1);
						deut.shrink(1);
						if (out.isEmpty()) be.items.set(SLOT_EMPTY_OUT, new ItemStack(Ic2Items.EMPTY_CELL));
						else out.grow(1);
						be.burnTicks = fuelTicks;
						be.maxBurnTicks = fuelTicks;
						dirty = true;
					}
				}
			}

			int produced = 0;
			if (be.burnTicks > 0 && be.storedEu < MAX_EU) {
				be.burnTicks--;
				produced = Math.min(OUTPUT_RATE, MAX_EU - be.storedEu);
				be.storedEu += produced;
				if (serverLevel.getGameTime() % 10 == 0) {
					serverLevel.sendParticles(ParticleTypes.ELECTRIC_SPARK, pos.getX() + 0.5, pos.getY() + 1.15, pos.getZ() + 0.5, 6, 0.4, 0.2, 0.4, 0.05);
				}
				if (serverLevel.getGameTime() % 60 == 0) {
					serverLevel.playSound(null, pos, Ic2Sounds.REACTOR_OPERATING, SoundSource.BLOCKS, 0.45F, 1.4F);
				}
				dirty = true;
			}
			be.currentOut = produced;

			if (be.storedEu > 0) {
				ItemStack charge = be.items.get(SLOT_CHARGE);
				if (!charge.isEmpty() && charge.getItem() instanceof IElectricItem) {
					int sent = EuItemHelper.charge(charge, Math.min(be.storedEu, EuTier.LUV.maxPacket()), EuTier.LUV.level(), false);
					if (sent > 0) {
						be.storedEu -= sent;
						dirty = true;
					}
				}
				int emitted = EuEnergyNet.emitEu(serverLevel, pos, be, EuTier.LUV.maxPacket(), be.storedEu);
				if (emitted > 0) {
					be.storedEu -= emitted;
					dirty = true;
				}
			}
			if (dirty) {
				be.setChanged();
			}
		}

		@Override
		public boolean canConnectEu(final Direction side) {
			return true;
		}

		@Override
		public boolean emitsEuTo(final Direction side) {
			return true;
		}

		@Override
		public int getSourcePacketSize() {
			return EuTier.LUV.maxPacket();
		}

		@Override
		public int getAvailableEu() {
			return this.storedEu;
		}

		@Override
		public Component getEuReaderReport() {
			return Component.literal(String.format(
				"Fusion Reactor | +%,d EU/t | Buffer: %,d / %,d EU (LuV)",
				this.currentOut, this.storedEu, MAX_EU
			)).withStyle(EuTier.LUV.color());
		}

		@Override
		public int getContainerSize() {
			return 4;
		}

		@Override
		protected Component getDefaultName() {
			return Component.translatable("block.ir.fusion_reactor");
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
		protected AbstractContainerMenu createMenu(final int id, final Inventory inv) {
			return new Ic2GenericMachineMenu(Ic2Menus.FUSION_REACTOR, Ic2PanelLayout.FUSION_REACTOR, id, inv, this, this.data, null);
		}

		@Override
		protected void loadAdditional(final ValueInput input) {
			super.loadAdditional(input);
			this.items = NonNullList.withSize(4, ItemStack.EMPTY);
			ContainerHelper.loadAllItems(input, this.items);
			this.storedEu = input.getIntOr("StoredEu", 0);
			this.burnTicks = input.getIntOr("BurnTicks", 0);
			this.maxBurnTicks = Math.max(1, input.getIntOr("MaxBurnTicks", 1));
		}

		@Override
		protected void saveAdditional(final ValueOutput output) {
			super.saveAdditional(output);
			ContainerHelper.saveAllItems(output, this.items);
			output.putInt("StoredEu", this.storedEu);
			output.putInt("BurnTicks", this.burnTicks);
			output.putInt("MaxBurnTicks", this.maxBurnTicks);
		}
	}
}
