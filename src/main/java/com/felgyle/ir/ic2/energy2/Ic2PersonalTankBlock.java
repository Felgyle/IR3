package com.felgyle.ir.ic2.energy2;

import com.felgyle.ir.ic2.Ic2BlockEntities;
import com.felgyle.ir.ic2.Ic2Items;
import com.felgyle.ir.ic2.Ic2Menus;
import com.felgyle.ir.ic2.energy.IWrenchable;
import com.felgyle.ir.ic2.menu.Ic2GenericMachineMenu;
import com.felgyle.ir.ic2.menu.Ic2PanelLayout;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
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
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.BlockHitResult;
import org.jspecify.annotations.Nullable;

/**
 * Personal Tank: UUID-locked 64,000 mB private fluid tank supporting Water, Lava, Fuel, Biofuel, Wood Gas, and Plasma!
 * Integrates seamlessly with IC2 Fluid Pipes as well as Buckets and Fluid Cells.
 */
public class Ic2PersonalTankBlock extends HorizontalDirectionalBlock implements EntityBlock, IWrenchable {
	public Ic2PersonalTankBlock(final BlockBehaviour.Properties properties) {
		super(properties);
		this.registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.NORTH));
	}

	@Override
	protected void createBlockStateDefinition(final StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(FACING);
	}

	@Override
	public BlockState getStateForPlacement(final BlockPlaceContext context) {
		return this.defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
	}

	@Override
	public void setPlacedBy(final Level level, final BlockPos pos, final BlockState state, final @Nullable LivingEntity placer, final ItemStack stack) {
		if (!level.isClientSide() && placer instanceof Player p && level.getBlockEntity(pos) instanceof Be be) {
			be.setOwner(p.getUUID(), p.getScoreboardName());
		}
	}

	@Override
	public BlockEntity newBlockEntity(final BlockPos pos, final BlockState state) {
		return new Be(pos, state);
	}

	@Override
	public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(final Level level, final BlockState state, final BlockEntityType<T> type) {
		return level.isClientSide() || type != Ic2BlockEntities.PERSONAL_TANK ? null : (lvl, p, st, be) -> Be.serverTick(lvl, p, st, (Be) be);
	}

	@Override
	protected @Nullable MenuProvider getMenuProvider(final BlockState state, final Level level, final BlockPos pos) {
		return level.getBlockEntity(pos) instanceof MenuProvider mp ? mp : null;
	}

	@Override
	protected InteractionResult useWithoutItem(final BlockState state, final Level level, final BlockPos pos, final Player player, final BlockHitResult hit) {
		if (!level.isClientSide() && level.getBlockEntity(pos) instanceof Be be) {
			if (!be.canAccess(player)) {
				player.sendOverlayMessage(Component.translatable("message.ir.ic2.personal_locked", be.getOwnerName()));
				return InteractionResult.CONSUME;
			}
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
			if (!be.canAccess(player)) return false;
			Containers.dropContents(level, pos, be);
		}
		level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
		level.addFreshEntity(new ItemEntity(level, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, new ItemStack(this)));
		return true;
	}

	public static class Be extends BaseContainerBlockEntity {
		public static final int SLOT_IN = 0;
		public static final int SLOT_EMPTY_OUT = 1;
		public static final int SLOT_FILL_CELL = 2;
		public static final int CAPACITY = 64_000;

		private NonNullList<ItemStack> items = NonNullList.withSize(3, ItemStack.EMPTY);
		private String fluidId = "";
		private int amountMb = 0;
		private @Nullable UUID ownerUuid = null;
		private String ownerName = "";

		private final ContainerData data = new ContainerData() {
			@Override
			public int get(final int i) {
				return switch (i) {
					case 4 -> Be.this.amountMb;
					case 5 -> CAPACITY;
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
			super(Ic2BlockEntities.PERSONAL_TANK, pos, state);
		}

		public void setOwner(final UUID uuid, final String name) {
			this.ownerUuid = uuid;
			this.ownerName = name;
			this.setChanged();
		}

		public String getOwnerName() {
			return this.ownerName.isEmpty() ? "Owner" : this.ownerName;
		}

		public boolean canAccess(final Player player) {
			return this.ownerUuid == null || player.getAbilities().instabuild || this.ownerUuid.equals(player.getUUID());
		}

		public String getFluidId() {
			return this.fluidId;
		}

		public int getAmountMb() {
			return this.amountMb;
		}

		public int insertFluid(final String id, final int mb) {
			if (mb <= 0 || id.isEmpty()) return 0;
			if (!this.fluidId.isEmpty() && !this.fluidId.equals(id)) return 0;
			int add = Math.min(CAPACITY - this.amountMb, mb);
			if (add > 0) {
				this.fluidId = id;
				this.amountMb += add;
				this.setChanged();
			}
			return add;
		}

		public int extractFluid(final int maxMb) {
			int take = Math.min(this.amountMb, Math.max(0, maxMb));
			if (take > 0) {
				this.amountMb -= take;
				if (this.amountMb <= 0) {
					this.amountMb = 0;
					this.fluidId = "";
				}
				this.setChanged();
			}
			return take;
		}

		private static @Nullable String fluidForItem(final ItemStack stack) {
			if (stack.is(Items.WATER_BUCKET) || stack.is(Ic2Items.WATER_CELL)) return "water";
			if (stack.is(Items.LAVA_BUCKET) || stack.is(Ic2Items.LAVA_CELL)) return "lava";
			if (stack.is(Ic2Items.FUEL_CELL)) return "fuel";
			if (stack.is(Ic2Items.BIO_FUEL_CELL)) return "biofuel";
			if (stack.is(Ic2Items.WOODGAS_CELL)) return "woodgas";
			if (stack.is(Ic2Items.PLASMA_CELL)) return "plasma";
			return null;
		}

		private static @Nullable Item cellForFluid(final String id) {
			return switch (id) {
				case "water" -> Ic2Items.WATER_CELL;
				case "lava" -> Ic2Items.LAVA_CELL;
				case "fuel" -> Ic2Items.FUEL_CELL;
				case "biofuel" -> Ic2Items.BIO_FUEL_CELL;
				case "woodgas" -> Ic2Items.WOODGAS_CELL;
				case "plasma" -> Ic2Items.PLASMA_CELL;
				default -> null;
			};
		}

		public static void serverTick(final Level level, final BlockPos pos, final BlockState state, final Be be) {
			if (!(level instanceof ServerLevel)) {
				return;
			}
			// Drain input container into tank
			ItemStack in = be.items.get(SLOT_IN);
			String fid = fluidForItem(in);
			if (fid != null && be.amountMb + 1000 <= CAPACITY && (be.fluidId.isEmpty() || be.fluidId.equals(fid))) {
				Item emptyRet = (in.is(Items.WATER_BUCKET) || in.is(Items.LAVA_BUCKET)) ? Items.BUCKET : Ic2Items.EMPTY_CELL;
				ItemStack out = be.items.get(SLOT_EMPTY_OUT);
				if (out.isEmpty() || (out.is(emptyRet) && out.getCount() < out.getMaxStackSize())) {
					in.shrink(1);
					if (out.isEmpty()) be.items.set(SLOT_EMPTY_OUT, new ItemStack(emptyRet));
					else out.grow(1);
					be.insertFluid(fid, 1000);
				}
			}
			// Fill empty cell placed in SLOT_FILL_CELL
			ItemStack fillIn = be.items.get(SLOT_FILL_CELL);
			if (fillIn.is(Ic2Items.EMPTY_CELL) && be.amountMb >= 1000) {
				Item filled = cellForFluid(be.fluidId);
				if (filled != null && fillIn.getCount() == 1) {
					be.extractFluid(1000);
					be.items.set(SLOT_FILL_CELL, new ItemStack(filled));
				}
			}
		}

		@Override
		public int getContainerSize() {
			return 3;
		}

		@Override
		protected Component getDefaultName() {
			return Component.translatable("block.ir.personal_tank");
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
			return new Ic2GenericMachineMenu(Ic2Menus.PERSONAL_TANK, Ic2PanelLayout.PERSONAL_TANK, id, inv, this, this.data, null);
		}

		@Override
		protected void loadAdditional(final ValueInput input) {
			super.loadAdditional(input);
			this.items = NonNullList.withSize(3, ItemStack.EMPTY);
			ContainerHelper.loadAllItems(input, this.items);
			this.fluidId = input.getStringOr("FluidId", "");
			this.amountMb = input.getIntOr("AmountMb", 0);
			String raw = input.getStringOr("OwnerUuid", "");
			this.ownerUuid = raw.isEmpty() ? null : UUID.fromString(raw);
			this.ownerName = input.getStringOr("OwnerName", "");
		}

		@Override
		protected void saveAdditional(final ValueOutput output) {
			super.saveAdditional(output);
			ContainerHelper.saveAllItems(output, this.items);
			output.putString("FluidId", this.fluidId);
			output.putInt("AmountMb", this.amountMb);
			if (this.ownerUuid != null) {
				output.putString("OwnerUuid", this.ownerUuid.toString());
				output.putString("OwnerName", this.ownerName);
			}
		}
	}
}
