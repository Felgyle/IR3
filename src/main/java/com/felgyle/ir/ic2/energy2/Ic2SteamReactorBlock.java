package com.felgyle.ir.ic2.energy2;

import com.felgyle.ir.ic2.Ic2BlockEntities;
import com.felgyle.ir.ic2.Ic2Items;
import com.felgyle.ir.ic2.Ic2Menus;
import com.felgyle.ir.ic2.Ic2Sounds;
import com.felgyle.ir.ic2.energy.EuTier;
import com.felgyle.ir.ic2.energy.IEuInspectable;
import com.felgyle.ir.ic2.energy.IWrenchable;
import com.felgyle.ir.ic2.menu.Ic2GenericMachineMenu;
import com.felgyle.ir.ic2.menu.Ic2PanelLayout;
import com.felgyle.ir.ic2.reactor.ReactorComponentItem;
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
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.BlockHitResult;
import org.jspecify.annotations.Nullable;

/**
 * Steam Reactor: boils water using Nuclear Fuel Rods into pressurized Steam (mB) and pipes it into adjacent Steam Turbines!
 */
public class Ic2SteamReactorBlock extends Block implements EntityBlock, IWrenchable {
	public static final BooleanProperty ACTIVE = BooleanProperty.create("active");

	public Ic2SteamReactorBlock(final BlockBehaviour.Properties properties) {
		super(properties);
		this.registerDefaultState(this.stateDefinition.any().setValue(ACTIVE, false));
	}

	@Override
	protected void createBlockStateDefinition(final StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(ACTIVE);
	}

	@Override
	public BlockEntity newBlockEntity(final BlockPos pos, final BlockState state) {
		return new Be(pos, state);
	}

	@Override
	public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(final Level level, final BlockState state, final BlockEntityType<T> type) {
		return level.isClientSide() || type != Ic2BlockEntities.STEAM_REACTOR ? null : (lvl, p, st, be) -> Be.serverTick(lvl, p, st, (Be) be);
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

	public static class Be extends BaseContainerBlockEntity implements IEuInspectable {
		public static final int SLOT_FUEL = 0;
		public static final int SLOT_WATER = 1;
		public static final int SLOT_EMPTY_OUT = 2;
		public static final int MAX_STEAM = 32_000;

		private NonNullList<ItemStack> items = NonNullList.withSize(4, ItemStack.EMPTY);
		private int steamMb = 0;
		private int waterMb = 0;
		private int cycleTimer = 0;

		private final ContainerData data = new ContainerData() {
			@Override
			public int get(final int i) {
				return switch (i) {
					case 0 -> Be.this.steamMb & 0xFFFF;
					case 1 -> (Be.this.steamMb >>> 16) & 0xFFFF;
					case 2 -> MAX_STEAM & 0xFFFF;
					case 3 -> (MAX_STEAM >>> 16) & 0xFFFF;
					case 4 -> Be.this.waterMb;
					case 5 -> 16_000;
					case 7 -> Be.this.steamMb;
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
			super(Ic2BlockEntities.STEAM_REACTOR, pos, state);
		}

		public int getSteamMb() {
			return this.steamMb;
		}

		public int extractSteam(final int max) {
			int pulled = Math.min(this.steamMb, Math.max(0, max));
			if (pulled > 0) {
				this.steamMb -= pulled;
				this.setChanged();
			}
			return pulled;
		}

		public static void serverTick(final Level level, final BlockPos pos, final BlockState state, final Be be) {
			if (!(level instanceof ServerLevel serverLevel)) {
				return;
			}
			boolean dirty = false;
			// Refill water from Water Cell or adjacent Water source
			ItemStack waterSlot = be.items.get(SLOT_WATER);
			if (waterSlot.is(Ic2Items.WATER_CELL) && be.waterMb + 1000 <= 16_000) {
				ItemStack out = be.items.get(SLOT_EMPTY_OUT);
				if (out.isEmpty() || (out.is(Ic2Items.EMPTY_CELL) && out.getCount() < out.getMaxStackSize())) {
					waterSlot.shrink(1);
					if (out.isEmpty()) be.items.set(SLOT_EMPTY_OUT, new ItemStack(Ic2Items.EMPTY_CELL));
					else out.grow(1);
					be.waterMb += 1000;
					dirty = true;
				}
			}
			if (be.waterMb < 16_000) {
				for (Direction d : Direction.values()) {
					if (serverLevel.getFluidState(pos.relative(d)).is(Fluids.WATER)) {
						be.waterMb = Math.min(16_000, be.waterMb + 50);
						dirty = true;
						break;
					}
				}
			}

			ItemStack fuel = be.items.get(SLOT_FUEL);
			boolean hasFuel = fuel.getItem() instanceof ReactorComponentItem rc
				&& rc.getComponentType().category == ReactorComponentItem.ComponentType.Category.FUEL;
			boolean boiling = hasFuel && be.waterMb >= 20 && be.steamMb < MAX_STEAM;
			if (boiling) {
				int rods = ((ReactorComponentItem) fuel.getItem()).getComponentType().rodCount;
				int steamProd = Math.min(MAX_STEAM - be.steamMb, 160 * rods);
				be.steamMb += steamProd;
				be.waterMb -= 10;
				be.cycleTimer++;
				if (be.cycleTimer >= 20) {
					be.cycleTimer = 0;
					if (ReactorComponentItem.consumeCycle(fuel, 1)) {
						be.items.set(SLOT_FUEL, ItemStack.EMPTY);
					}
					serverLevel.sendParticles(ParticleTypes.CLOUD, pos.getX() + 0.5, pos.getY() + 1.05, pos.getZ() + 0.5, 2, 0.2, 0.1, 0.2, 0.02);
					serverLevel.playSound(null, pos, Ic2Sounds.REACTOR_OPERATING, SoundSource.BLOCKS, 0.25F, 1.2F);
				}
				dirty = true;
			}

			// Push steam into adjacent Steam Turbines!
			if (be.steamMb > 0) {
				for (Direction d : Direction.values()) {
					if (serverLevel.getBlockEntity(pos.relative(d)) instanceof Ic2SteamTurbineBlock.Be turbine) {
						int pushed = turbine.injectSteam(Math.min(be.steamMb, 1024));
						if (pushed > 0) {
							be.steamMb -= pushed;
							dirty = true;
						}
					}
				}
			}

			if (state.getValue(ACTIVE) != boiling) {
				serverLevel.setBlock(pos, state.setValue(ACTIVE, boiling), Block.UPDATE_ALL);
			}
			if (dirty) {
				be.setChanged();
			}
		}

		@Override
		public Component getEuReaderReport() {
			return Component.literal(String.format(
				"Steam Reactor | Steam: %,d / %,d mB | Water: %,d mB",
				this.steamMb, MAX_STEAM, this.waterMb
			)).withStyle(EuTier.HV.color());
		}

		@Override
		public int getContainerSize() {
			return 4;
		}

		@Override
		protected Component getDefaultName() {
			return Component.translatable("block.ir.steam_reactor");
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
			return new Ic2GenericMachineMenu(Ic2Menus.STEAM_REACTOR, Ic2PanelLayout.STEAM_REACTOR, id, inv, this, this.data, null);
		}

		@Override
		protected void loadAdditional(final ValueInput input) {
			super.loadAdditional(input);
			this.items = NonNullList.withSize(4, ItemStack.EMPTY);
			ContainerHelper.loadAllItems(input, this.items);
			this.steamMb = input.getIntOr("SteamMb", 0);
			this.waterMb = input.getIntOr("WaterMb", 0);
		}

		@Override
		protected void saveAdditional(final ValueOutput output) {
			super.saveAdditional(output);
			ContainerHelper.saveAllItems(output, this.items);
			output.putInt("SteamMb", this.steamMb);
			output.putInt("WaterMb", this.waterMb);
		}
	}
}
