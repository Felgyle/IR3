package com.felgyle.ir.ic2.energy2;

import com.felgyle.ir.ic2.Ic2BlockEntities;
import com.felgyle.ir.ic2.energy.IEuInspectable;
import com.felgyle.ir.ic2.energy.IWrenchable;
import com.felgyle.ir.ic2.menu.Ic2ReactorMenu;
import com.felgyle.ir.ic2.reactor.Ic2ReactorBlockEntity;
import com.felgyle.ir.ic2.reactor.ReactorComponentItem;
import net.minecraft.ChatFormatting;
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
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.BlockHitResult;
import org.jspecify.annotations.Nullable;

/**
 * MV Reactor Planner: safe offline 9x6 Nuclear Reactor layout simulator!
 * Computes exact EU/t output, gross heat/s, cooling capacity, and stability WITHOUT consuming rods or melting down!
 */
public class Ic2ReactorPlannerBlock extends HorizontalDirectionalBlock implements EntityBlock, IWrenchable {
	public Ic2ReactorPlannerBlock(final BlockBehaviour.Properties properties) {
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
	public BlockEntity newBlockEntity(final BlockPos pos, final BlockState state) {
		return new Be(pos, state);
	}

	@Override
	protected @Nullable MenuProvider getMenuProvider(final BlockState state, final Level level, final BlockPos pos) {
		return level.getBlockEntity(pos) instanceof MenuProvider mp ? mp : null;
	}

	@Override
	protected InteractionResult useWithoutItem(final BlockState state, final Level level, final BlockPos pos, final Player player, final BlockHitResult hit) {
		if (!level.isClientSide() && level.getBlockEntity(pos) instanceof Be be) {
			if (player.isShiftKeyDown()) {
				player.sendOverlayMessage(be.getEuReaderReport());
			} else {
				player.openMenu(be);
			}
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
		private static final int[][] ORTHO = {{0, -1}, {0, 1}, {-1, 0}, {1, 0}};
		private NonNullList<ItemStack> items = NonNullList.withSize(Ic2ReactorBlockEntity.CONTAINER_SIZE, ItemStack.EMPTY);

		private final ContainerData data = new ContainerData() {
			@Override
			public int get(final int i) {
				SimResult sim = Be.this.simulate();
				return switch (i) {
					case 0 -> Math.max(0, sim.netHeatPerSec());
					case 1 -> sim.maxHeat();
					case 2 -> sim.euPerTick();
					case 3 -> 9;
					case 4 -> sim.euPerTick() > 0 ? 1 : 0;
					default -> 0;
				};
			}

			@Override
			public void set(final int i, final int v) {
			}

			@Override
			public int getCount() {
				return 5;
			}
		};

		public record SimResult(int euPerTick, int heatGenPerSec, int coolingPerSec, int netHeatPerSec, int maxHeat) {
		}

		public Be(final BlockPos pos, final BlockState state) {
			super(Ic2BlockEntities.REACTOR_PLANNER, pos, state);
		}

		public SimResult simulate() {
			int eu = 0;
			int heatGen = 0;
			int cooling = 0;
			int maxHeat = Ic2ReactorBlockEntity.BASE_MAX_HEAT;
			for (int r = 0; r < Ic2ReactorBlockEntity.ROWS; r++) {
				for (int c = 0; c < Ic2ReactorBlockEntity.MAX_COLS; c++) {
					ItemStack st = this.items.get(r * 9 + c);
					if (!(st.getItem() instanceof ReactorComponentItem rc)) continue;
					var t = rc.getComponentType();
					if (t.category == ReactorComponentItem.ComponentType.Category.PLATING) {
						maxHeat += t.maxHeatBonus;
					} else if (t.category == ReactorComponentItem.ComponentType.Category.VENT) {
						cooling += t.selfCool;
					} else if (t.category == ReactorComponentItem.ComponentType.Category.COMPONENT_VENT) {
						cooling += t.sideTransfer * 4;
					} else if (t.category == ReactorComponentItem.ComponentType.Category.FUEL) {
						int rods = t.rodCount;
						int pulses = (rods == 1 ? 1 : (rods == 2 ? 2 : 3));
						for (int[] d : ORTHO) {
							int nr = r + d[0];
							int nc = c + d[1];
							if (nr < 0 || nr >= 6 || nc < 0 || nc >= 9) continue;
							ItemStack nb = this.items.get(nr * 9 + nc);
							if (nb.getItem() instanceof ReactorComponentItem nrc) {
								if (nrc.getComponentType().category == ReactorComponentItem.ComponentType.Category.FUEL) pulses++;
								else if (nrc.getComponentType().category == ReactorComponentItem.ComponentType.Category.REFLECTOR) pulses += nrc.getComponentType().reflectPulses;
							}
						}
						eu += 5 * rods * pulses;
						heatGen += 2 * rods * pulses * (pulses + 1);
					}
				}
			}
			return new SimResult(eu, heatGen, cooling, heatGen - cooling, maxHeat);
		}

		@Override
		public Component getEuReaderReport() {
			SimResult s = this.simulate();
			boolean safe = s.netHeatPerSec() <= 0;
			return Component.literal(String.format(
				"Reactor Planner | +%d EU/t | Heat: +%d / Cool: -%d (%s)",
				s.euPerTick(), s.heatGenPerSec(), s.coolingPerSec(), safe ? "SAFE" : ("+" + s.netHeatPerSec() + " H/s")
			)).withStyle(safe ? ChatFormatting.GREEN : ChatFormatting.RED);
		}

		@Override
		public int getContainerSize() {
			return Ic2ReactorBlockEntity.CONTAINER_SIZE;
		}

		@Override
		protected Component getDefaultName() {
			return Component.translatable("block.ir.reactor_planner");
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
			return new Ic2ReactorMenu(id, inv, this, this.data);
		}

		@Override
		protected void loadAdditional(final ValueInput input) {
			super.loadAdditional(input);
			this.items = NonNullList.withSize(Ic2ReactorBlockEntity.CONTAINER_SIZE, ItemStack.EMPTY);
			ContainerHelper.loadAllItems(input, this.items);
		}

		@Override
		protected void saveAdditional(final ValueOutput output) {
			super.saveAdditional(output);
			ContainerHelper.saveAllItems(output, this.items);
		}
	}
}
