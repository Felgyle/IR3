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
 * HV Steam Turbine: converts pressurized Steam from adjacent Steam Reactors into up to 512–1,024 EU/t!
 * Inserting a Turbine Rotor multiplies EU conversion efficiency by 2x!
 */
public class Ic2SteamTurbineBlock extends HorizontalDirectionalBlock implements EntityBlock, IWrenchable {
	public static final BooleanProperty ACTIVE = BooleanProperty.create("active");

	public Ic2SteamTurbineBlock(final BlockBehaviour.Properties properties) {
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
		return level.isClientSide() || type != Ic2BlockEntities.STEAM_TURBINE ? null : (lvl, p, st, be) -> Be.serverTick(lvl, p, st, (Be) be);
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
		public static final int SLOT_ROTOR = 0;
		public static final int SLOT_CHARGE = 1;
		public static final int MAX_EU = 200_000;
		public static final int MAX_STEAM = 16_000;

		private NonNullList<ItemStack> items = NonNullList.withSize(2, ItemStack.EMPTY);
		private int storedEu = 0;
		private int steamMb = 0;
		private int lastOutput = 0;
		private int soundTimer = 0;

		private final ContainerData data = new ContainerData() {
			@Override
			public int get(final int i) {
				return switch (i) {
					case 0 -> Be.this.storedEu & 0xFFFF;
					case 1 -> (Be.this.storedEu >>> 16) & 0xFFFF;
					case 2 -> MAX_EU & 0xFFFF;
					case 3 -> (MAX_EU >>> 16) & 0xFFFF;
					case 4 -> Be.this.steamMb;
					case 5 -> MAX_STEAM;
					case 7 -> Be.this.lastOutput;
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
			super(Ic2BlockEntities.STEAM_TURBINE, pos, state);
		}

		public int injectSteam(final int amount) {
			int acc = Math.min(MAX_STEAM - this.steamMb, Math.max(0, amount));
			if (acc > 0) {
				this.steamMb += acc;
				this.setChanged();
			}
			return acc;
		}

		public static void serverTick(final Level level, final BlockPos pos, final BlockState state, final Be be) {
			if (!(level instanceof ServerLevel serverLevel)) {
				return;
			}
			boolean dirty = false;
			int produced = 0;
			if (be.steamMb > 0 && be.storedEu < MAX_EU) {
				int mult = be.items.get(SLOT_ROTOR).is(Ic2Items.TURBINE_BLADE) ? 2 : 1;
				int burnSteam = Math.min(be.steamMb, 512);
				be.steamMb -= burnSteam;
				produced = Math.min(MAX_EU - be.storedEu, burnSteam * mult);
				be.storedEu += produced;
				dirty = true;
			}
			be.lastOutput = produced;

			if (be.storedEu > 0) {
				ItemStack charge = be.items.get(SLOT_CHARGE);
				if (!charge.isEmpty() && charge.getItem() instanceof IElectricItem) {
					int sent = EuItemHelper.charge(charge, Math.min(be.storedEu, EuTier.HV.maxPacket()), EuTier.HV.level(), false);
					if (sent > 0) {
						be.storedEu -= sent;
						dirty = true;
					}
				}
				int emitted = EuEnergyNet.emitEu(serverLevel, pos, be, EuTier.HV.maxPacket(), be.storedEu);
				if (emitted > 0) {
					be.storedEu -= emitted;
					dirty = true;
				}
			}

			boolean active = produced > 0;
			if (state.getValue(ACTIVE) != active) {
				serverLevel.setBlock(pos, state.setValue(ACTIVE, active), Block.UPDATE_ALL);
			}
			if (active) {
				if (be.soundTimer <= 0) {
					serverLevel.playSound(null, pos, Ic2Sounds.WINDMILL, SoundSource.BLOCKS, 0.3F, 1.3F);
					be.soundTimer = 40;
				} else {
					be.soundTimer--;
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
			return EuTier.HV.maxPacket();
		}

		@Override
		public int getAvailableEu() {
			return this.storedEu;
		}

		@Override
		public Component getEuReaderReport() {
			return Component.literal(String.format(
				"Steam Turbine | +%d EU/t | Steam: %,d mB | Buffer: %,d EU (HV)",
				this.lastOutput, this.steamMb, this.storedEu
			)).withStyle(EuTier.HV.color());
		}

		@Override
		public int getContainerSize() {
			return 2;
		}

		@Override
		protected Component getDefaultName() {
			return Component.translatable("block.ir.steam_turbine");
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
			return new Ic2GenericMachineMenu(Ic2Menus.STEAM_TURBINE, Ic2PanelLayout.STEAM_TURBINE, id, inv, this, this.data, null);
		}

		@Override
		protected void loadAdditional(final ValueInput input) {
			super.loadAdditional(input);
			this.items = NonNullList.withSize(2, ItemStack.EMPTY);
			ContainerHelper.loadAllItems(input, this.items);
			this.storedEu = input.getIntOr("StoredEu", 0);
			this.steamMb = input.getIntOr("SteamMb", 0);
		}

		@Override
		protected void saveAdditional(final ValueOutput output) {
			super.saveAdditional(output);
			ContainerHelper.saveAllItems(output, this.items);
			output.putInt("StoredEu", this.storedEu);
			output.putInt("SteamMb", this.steamMb);
		}
	}
}
