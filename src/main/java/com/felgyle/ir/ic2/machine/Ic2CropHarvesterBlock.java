package com.felgyle.ir.ic2.machine;

import com.felgyle.ir.ic2.Ic2BlockEntities;
import com.felgyle.ir.ic2.Ic2Menus;
import com.felgyle.ir.ic2.block.Ic2MachineBlockEntity;
import com.felgyle.ir.ic2.crop.Ic2CropBlock;
import com.felgyle.ir.ic2.crop.Ic2CropBlockEntity;
import com.felgyle.ir.ic2.energy.EuItemHelper;
import com.felgyle.ir.ic2.energy.EuTier;
import com.felgyle.ir.ic2.energy.IElectricItem;
import com.felgyle.ir.ic2.energy.IEuInspectable;
import com.felgyle.ir.ic2.energy.IEuSink;
import com.felgyle.ir.ic2.energy.IWrenchable;
import com.felgyle.ir.ic2.menu.Ic2GenericMachineMenu;
import com.felgyle.ir.ic2.menu.Ic2PanelLayout;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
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
import net.minecraft.world.level.block.CropBlock;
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
 * MV Crop Harvester: automatically scans a 9x9x3 farm around itself and harvests mature IC2 Crops
 * (leaving Crop Sticks intact!) AND mature vanilla crops into its 15-slot buffer / adjacent chests.
 */
public class Ic2CropHarvesterBlock extends HorizontalDirectionalBlock implements EntityBlock, IWrenchable {
	public static final BooleanProperty ACTIVE = BooleanProperty.create("active");

	public Ic2CropHarvesterBlock(final BlockBehaviour.Properties properties) {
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
		return level.isClientSide() || type != Ic2BlockEntities.CROP_HARVESTER ? null : (lvl, p, st, be) -> Be.serverTick(lvl, p, st, (Be) be);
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
		public static final int SLOT_BAT = 15;
		public static final int MAX_EU = 32_000;
		private static final int EU_PER_HARVEST = 200;

		private NonNullList<ItemStack> items = NonNullList.withSize(16, ItemStack.EMPTY);
		private int storedEu = 0;
		private int harvestedTotal = 0;
		private int timer = 0;

		private final ContainerData data = new ContainerData() {
			@Override
			public int get(final int i) {
				return switch (i) {
					case 0 -> Be.this.storedEu & 0xFFFF;
					case 1 -> (Be.this.storedEu >>> 16) & 0xFFFF;
					case 2 -> MAX_EU & 0xFFFF;
					case 3 -> (MAX_EU >>> 16) & 0xFFFF;
					case 7 -> Be.this.harvestedTotal;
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
			super(Ic2BlockEntities.CROP_HARVESTER, pos, state);
		}

		public static void serverTick(final Level level, final BlockPos pos, final BlockState state, final Be be) {
			if (!(level instanceof ServerLevel serverLevel)) {
				return;
			}
			boolean dirty = false;
			if (be.storedEu < MAX_EU) {
				ItemStack bat = be.items.get(SLOT_BAT);
				if (!bat.isEmpty() && bat.getItem() instanceof IElectricItem) {
					int pulled = EuItemHelper.discharge(bat, Math.min(128, MAX_EU - be.storedEu), EuTier.MV.level(), false);
					if (pulled > 0) {
						be.storedEu += pulled;
						dirty = true;
					}
				}
			}
			boolean active = be.storedEu >= EU_PER_HARVEST;
			if (active) {
				be.timer++;
				if (be.timer >= 15) {
					be.timer = 0;
					if (be.scanAndHarvest(serverLevel, pos)) {
						dirty = true;
					}
				}
			}
			if (state.getValue(ACTIVE) != active) {
				serverLevel.setBlock(pos, state.setValue(ACTIVE, active), Block.UPDATE_ALL);
			}
			if (dirty) {
				be.setChanged();
			}
		}

		private boolean scanAndHarvest(final ServerLevel level, final BlockPos origin) {
			for (int dy = -1; dy <= 1; dy++) {
				for (int dx = -4; dx <= 4; dx++) {
					for (int dz = -4; dz <= 4; dz++) {
						BlockPos p = origin.offset(dx, dy, dz);
						BlockState st = level.getBlockState(p);
						if (st.getBlock() instanceof Ic2CropBlock && st.getValue(Ic2CropBlock.STAGE) == 3
							&& level.getBlockEntity(p) instanceof Ic2CropBlockEntity crop && crop.getSpecies() != null) {
							ItemStack drop = crop.harvestDrop(level.getRandom());
							if (!drop.isEmpty()) {
								this.store(level, origin, drop);
							}
							if (level.getRandom().nextInt(100) < 35) {
								ItemStack bag = crop.createSeedBag();
								if (!bag.isEmpty()) {
									this.store(level, origin, bag);
								}
							}
							level.setBlock(p, st.setValue(Ic2CropBlock.STAGE, 1), Block.UPDATE_ALL);
							this.storedEu -= EU_PER_HARVEST;
							this.harvestedTotal++;
							return true;
						} else if (st.getBlock() instanceof CropBlock vanillaCrop && vanillaCrop.isMaxAge(st)) {
							List<ItemStack> drops = Block.getDrops(st, level, p, null);
							level.setBlock(p, vanillaCrop.getStateForAge(0), Block.UPDATE_ALL);
							for (ItemStack d : drops) {
								this.store(level, origin, d);
							}
							this.storedEu -= EU_PER_HARVEST;
							this.harvestedTotal++;
							return true;
						}
					}
				}
			}
			return false;
		}

		private void store(final ServerLevel level, final BlockPos origin, final ItemStack stack) {
			for (int i = 0; i < 15 && !stack.isEmpty(); i++) {
				ItemStack ex = this.items.get(i);
				if (ex.isEmpty()) {
					this.items.set(i, stack.copy());
					stack.setCount(0);
					return;
				}
				if (ItemStack.isSameItemSameComponents(ex, stack) && ex.getCount() < ex.getMaxStackSize()) {
					int add = Math.min(stack.getCount(), ex.getMaxStackSize() - ex.getCount());
					ex.grow(add);
					stack.shrink(add);
				}
			}
			if (!stack.isEmpty()) {
				for (Direction d : Direction.values()) {
					if (level.getBlockEntity(origin.relative(d)) instanceof Container c && c != this) {
						if (Ic2MachineBlockEntity.insertIntoContainer(c, stack) && stack.isEmpty()) {
							return;
						}
					}
				}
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
			return EuTier.MV.maxPacket();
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
				"Crop Harvester | Harvested: %d | %,d / %,d EU (MV)",
				this.harvestedTotal, this.storedEu, MAX_EU
			)).withStyle(EuTier.MV.color());
		}

		@Override
		public int getContainerSize() {
			return 16;
		}

		@Override
		protected Component getDefaultName() {
			return Component.translatable("block.ir.crop_harvester");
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
			return new Ic2GenericMachineMenu(Ic2Menus.CROP_HARVESTER, Ic2PanelLayout.CROP_HARVESTER, id, inv, this, this.data, null);
		}

		@Override
		protected void loadAdditional(final ValueInput input) {
			super.loadAdditional(input);
			this.items = NonNullList.withSize(16, ItemStack.EMPTY);
			ContainerHelper.loadAllItems(input, this.items);
			this.storedEu = input.getIntOr("StoredEu", 0);
			this.harvestedTotal = input.getIntOr("Harvested", 0);
		}

		@Override
		protected void saveAdditional(final ValueOutput output) {
			super.saveAdditional(output);
			ContainerHelper.saveAllItems(output, this.items);
			output.putInt("StoredEu", this.storedEu);
			output.putInt("Harvested", this.harvestedTotal);
		}
	}
}
