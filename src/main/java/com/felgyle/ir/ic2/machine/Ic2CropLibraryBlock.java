package com.felgyle.ir.ic2.machine;

import com.felgyle.ir.ic2.Ic2BlockEntities;
import com.felgyle.ir.ic2.Ic2Menus;
import com.felgyle.ir.ic2.crop.CropSeedBagItem;
import com.felgyle.ir.ic2.crop.Ic2CropSpecies;
import com.felgyle.ir.ic2.energy.EuItemHelper;
import com.felgyle.ir.ic2.energy.EuTier;
import com.felgyle.ir.ic2.energy.IElectricItem;
import com.felgyle.ir.ic2.energy.IEuInspectable;
import com.felgyle.ir.ic2.energy.IEuSink;
import com.felgyle.ir.ic2.energy.IWrenchable;
import com.felgyle.ir.ic2.menu.Ic2GenericMachineMenu;
import com.felgyle.ir.ic2.menu.Ic2PanelLayout;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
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
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.BlockHitResult;
import org.jspecify.annotations.Nullable;

/**
 * HV Crop Library: archives Seed Bags into a 15-slot genetic vault, tracks the best Growth/Gain/Resistance
 * genetics stored, and clones scanned top-stat Seed Bags using 10,000 EU!
 */
public class Ic2CropLibraryBlock extends HorizontalDirectionalBlock implements EntityBlock, IWrenchable {
	public static final BooleanProperty ACTIVE = BooleanProperty.create("active");

	public Ic2CropLibraryBlock(final BlockBehaviour.Properties properties) {
		super(properties);
		this.registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(ACTIVE, false));
	}

	@Override
	protected void createBlockStateDefinition(final StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(FACING, ACTIVE);
	}

	@Override
	public BlockState getStateForPlacement(final BlockPlaceContext context) {
		return this.defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
	}

	@Override
	public BlockEntity newBlockEntity(final BlockPos pos, final BlockState state) {
		return new Be(pos, state);
	}

	@Override
	public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(final Level level, final BlockState state, final BlockEntityType<T> type) {
		return level.isClientSide() || type != Ic2BlockEntities.CROP_LIBRARY ? null : (lvl, p, st, be) -> Be.serverTick(lvl, p, st, (Be) be);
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

	public static class Be extends BaseContainerBlockEntity implements IEuSink, IEuInspectable {
		public static final int SLOT_DEPOSIT = 0;
		public static final int SLOT_CLONE_OUT = 1;
		public static final int SLOT_VAULT_START = 2;
		public static final int SLOT_BAT = 17;
		public static final int MAX_EU = 100_000;
		private static final int CLONE_EU = 10_000;

		private NonNullList<ItemStack> items = NonNullList.withSize(18, ItemStack.EMPTY);
		private int storedEu = 0;
		private int bestGrowth = 1;
		private int bestGain = 1;

		private final ContainerData data = new ContainerData() {
			@Override
			public int get(final int i) {
				return switch (i) {
					case 0 -> Be.this.storedEu & 0xFFFF;
					case 1 -> (Be.this.storedEu >>> 16) & 0xFFFF;
					case 2 -> MAX_EU & 0xFFFF;
					case 3 -> (MAX_EU >>> 16) & 0xFFFF;
					case 6 -> Be.this.bestGrowth;
					case 7 -> Be.this.bestGain;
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
			super(Ic2BlockEntities.CROP_LIBRARY, pos, state);
		}

		public boolean cloneBestSeed() {
			if (this.storedEu < CLONE_EU || !this.items.get(SLOT_CLONE_OUT).isEmpty()) {
				return false;
			}
			ItemStack best = ItemStack.EMPTY;
			int bestScore = -1;
			for (int i = SLOT_VAULT_START; i < SLOT_BAT; i++) {
				ItemStack st = this.items.get(i);
				if (st.getItem() instanceof CropSeedBagItem) {
					int score = CropSeedBagItem.getGrowth(st) + CropSeedBagItem.getGain(st) + CropSeedBagItem.getResistance(st);
					if (score > bestScore) {
						bestScore = score;
						best = st;
					}
				}
			}
			if (best.isEmpty()) {
				return false;
			}
			Ic2CropSpecies sp = CropSeedBagItem.getSpecies(best);
			ItemStack cloned = CropSeedBagItem.create(
				sp,
				CropSeedBagItem.getGrowth(best),
				CropSeedBagItem.getGain(best),
				CropSeedBagItem.getResistance(best),
				true
			);
			this.storedEu -= CLONE_EU;
			this.items.set(SLOT_CLONE_OUT, cloned);
			this.setChanged();
			return true;
		}

		public static void serverTick(final Level level, final BlockPos pos, final BlockState state, final Be be) {
			if (!(level instanceof ServerLevel serverLevel)) {
				return;
			}
			boolean dirty = false;
			if (be.storedEu < MAX_EU) {
				ItemStack bat = be.items.get(SLOT_BAT);
				if (!bat.isEmpty() && bat.getItem() instanceof IElectricItem) {
					int pulled = EuItemHelper.discharge(bat, Math.min(512, MAX_EU - be.storedEu), EuTier.HV.level(), false);
					if (pulled > 0) {
						be.storedEu += pulled;
						dirty = true;
					}
				}
			}
			// Auto-file deposited seed bags into vault & auto-scan!
			ItemStack dep = be.items.get(SLOT_DEPOSIT);
			if (dep.getItem() instanceof CropSeedBagItem) {
				for (int i = SLOT_VAULT_START; i < SLOT_BAT; i++) {
					if (be.items.get(i).isEmpty()) {
						ItemStack scanned = CropSeedBagItem.create(
							CropSeedBagItem.getSpecies(dep),
							CropSeedBagItem.getGrowth(dep),
							CropSeedBagItem.getGain(dep),
							CropSeedBagItem.getResistance(dep),
							true
						);
						be.items.set(i, scanned);
						be.items.set(SLOT_DEPOSIT, ItemStack.EMPTY);
						dirty = true;
						break;
					}
				}
			}
			int bg = 1;
			int bga = 1;
			for (int i = SLOT_VAULT_START; i < SLOT_BAT; i++) {
				ItemStack st = be.items.get(i);
				if (st.getItem() instanceof CropSeedBagItem) {
					bg = Math.max(bg, CropSeedBagItem.getGrowth(st));
					bga = Math.max(bga, CropSeedBagItem.getGain(st));
				}
			}
			be.bestGrowth = bg;
			be.bestGain = bga;

			boolean active = be.storedEu >= CLONE_EU;
			if (state.getValue(ACTIVE) != active) {
				serverLevel.setBlock(pos, state.setValue(ACTIVE, active), Block.UPDATE_ALL);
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
		public boolean acceptsEuFrom(final Direction side) {
			return true;
		}

		@Override
		public int getMaxInputPacket() {
			return EuTier.HV.maxPacket();
		}

		@Override
		public int getDemandedEu() {
			return Math.max(0, MAX_EU - this.storedEu);
		}

		@Override
		public int injectEu(final Direction fromSide, final int amount, final int packetVoltage) {
			int acc = Math.min(this.getDemandedEu(), Math.max(0, amount));
			if (acc > 0) {
				this.storedEu += acc;
				this.setChanged();
			}
			return acc;
		}

		@Override
		public Component getEuReaderReport() {
			return Component.literal(String.format(
				"Crop Library | Best G=%d Ga=%d | %,d / %,d EU (HV)",
				this.bestGrowth, this.bestGain, this.storedEu, MAX_EU
			)).withStyle(EuTier.HV.color());
		}

		@Override
		public int getContainerSize() {
			return 18;
		}

		@Override
		protected Component getDefaultName() {
			return Component.translatable("block.ir.crop_library");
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
			return new Ic2GenericMachineMenu(Ic2Menus.CROP_LIBRARY, Ic2PanelLayout.CROP_LIBRARY, id, inv, this, this.data, (player, btn) -> {
				if (this.cloneBestSeed()) {
					player.sendOverlayMessage(Component.literal("Cloned top-stat Seed Bag (-10,000 EU)!"));
				}
			});
		}

		@Override
		protected void loadAdditional(final ValueInput input) {
			super.loadAdditional(input);
			this.items = NonNullList.withSize(18, ItemStack.EMPTY);
			ContainerHelper.loadAllItems(input, this.items);
			this.storedEu = input.getIntOr("StoredEu", 0);
		}

		@Override
		protected void saveAdditional(final ValueOutput output) {
			super.saveAdditional(output);
			ContainerHelper.saveAllItems(output, this.items);
			output.putInt("StoredEu", this.storedEu);
		}
	}
}
