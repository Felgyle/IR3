package com.felgyle.ir.ic2.machine;

import com.felgyle.ir.ic2.Ic2BlockEntities;
import com.felgyle.ir.ic2.Ic2Items;
import com.felgyle.ir.ic2.Ic2Menus;
import com.felgyle.ir.ic2.Ic2Sounds;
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
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.BlockHitResult;
import org.jspecify.annotations.Nullable;

/**
 * HV Villager-O-Mat: automated EU-powered villager trade terminal offering 12 classic emerald/credit trades!
 */
public class Ic2VillagerOMatBlock extends HorizontalDirectionalBlock implements EntityBlock, IWrenchable {
	public static final BooleanProperty ACTIVE = BooleanProperty.create("active");

	public Ic2VillagerOMatBlock(final BlockBehaviour.Properties properties) {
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
		return level.isClientSide() || type != Ic2BlockEntities.VILLAGER_O_MAT ? null : (lvl, p, st, be) -> Be.serverTick(lvl, p, st, (Be) be);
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

	public record TradeOffer(int emeraldCost, java.util.function.Supplier<Item> outputSupplier, int outCount) {
		public Item output() {
			return this.outputSupplier.get();
		}
	}

	public static final TradeOffer[] OFFERS = {
		new TradeOffer(1, () -> Items.GLOWSTONE, 4),
		new TradeOffer(1, () -> Items.REDSTONE, 8),
		new TradeOffer(1, () -> Items.LAPIS_LAZULI, 6),
		new TradeOffer(2, () -> Items.ENDER_PEARL, 2),
		new TradeOffer(2, () -> Items.BLAZE_ROD, 2),
		new TradeOffer(1, () -> Items.QUARTZ, 8),
		new TradeOffer(2, () -> Items.SLIME_BALL, 4),
		new TradeOffer(2, () -> Items.EXPERIENCE_BOTTLE, 4),
		new TradeOffer(3, () -> Items.NAME_TAG, 1),
		new TradeOffer(4, () -> Items.DIAMOND, 1),
		new TradeOffer(2, () -> Ic2Items.RUBBER, 8),
		new TradeOffer(3, () -> Ic2Items.SCRAP_BOX, 2)
	};

	public static class Be extends BaseContainerBlockEntity implements IEuSink, IEuInspectable {
		public static final int SLOT_PAY = 0;
		public static final int SLOT_OUT = 1;
		public static final int SLOT_BAT = 2;
		public static final int MAX_EU = 80_000;
		private static final int TRADE_TICKS = 40;
		private static final int EU_PER_TRADE = 1000;

		private NonNullList<ItemStack> items = NonNullList.withSize(3, ItemStack.EMPTY);
		private int storedEu = 0;
		private int progress = 0;
		private int tradeIndex = 0;

		private final ContainerData data = new ContainerData() {
			@Override
			public int get(final int i) {
				return switch (i) {
					case 0 -> Be.this.storedEu & 0xFFFF;
					case 1 -> (Be.this.storedEu >>> 16) & 0xFFFF;
					case 2 -> MAX_EU & 0xFFFF;
					case 3 -> (MAX_EU >>> 16) & 0xFFFF;
					case 4 -> Be.this.progress;
					case 5 -> TRADE_TICKS;
					case 6 -> Be.this.tradeIndex;
					default -> 0;
				};
			}

			@Override
			public void set(final int i, final int v) {
				if (i == 6) {
					Be.this.tradeIndex = Math.floorMod(v, OFFERS.length);
				}
			}

			@Override
			public int getCount() {
				return Ic2GenericMachineMenu.DATA_COUNT;
			}
		};

		public Be(final BlockPos pos, final BlockState state) {
			super(Ic2BlockEntities.VILLAGER_O_MAT, pos, state);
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
			TradeOffer offer = OFFERS[Math.floorMod(be.tradeIndex, OFFERS.length)];
			ItemStack pay = be.items.get(SLOT_PAY);
			ItemStack out = be.items.get(SLOT_OUT);
			ItemStack res = new ItemStack(offer.output(), offer.outCount());
			boolean payOk = (pay.is(Items.EMERALD) || pay.is(Ic2Items.INDUSTRIAL_COIN)) && pay.getCount() >= offer.emeraldCost();
			boolean spaceOk = out.isEmpty() || (ItemStack.isSameItemSameComponents(out, res) && out.getCount() + res.getCount() <= out.getMaxStackSize());
			boolean working = payOk && spaceOk && be.storedEu >= EU_PER_TRADE;
			if (working) {
				be.progress++;
				if (be.progress >= TRADE_TICKS) {
					be.progress = 0;
					be.storedEu -= EU_PER_TRADE;
					pay.shrink(offer.emeraldCost());
					if (out.isEmpty()) {
						be.items.set(SLOT_OUT, res);
					} else {
						out.grow(res.getCount());
					}
					serverLevel.playSound(null, pos, Ic2Sounds.TRADED, SoundSource.BLOCKS, 0.7F, 1.0F);
				}
				dirty = true;
			} else if (be.progress > 0) {
				be.progress = 0;
				dirty = true;
			}
			if (state.getValue(ACTIVE) != working) {
				serverLevel.setBlock(pos, state.setValue(ACTIVE, working), Block.UPDATE_ALL);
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
			TradeOffer o = OFFERS[Math.floorMod(this.tradeIndex, OFFERS.length)];
			return Component.literal(String.format(
				"Villager-O-Mat | %,d / %,d EU | Trade: %d Em -> %dx %s",
				this.storedEu, MAX_EU, o.emeraldCost(), o.outCount(), o.output().getName(new ItemStack(o.output())).getString()
			)).withStyle(EuTier.HV.color());
		}

		@Override
		public int getContainerSize() {
			return 3;
		}

		@Override
		protected Component getDefaultName() {
			return Component.translatable("block.ir.villager_o_mat");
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
			return new Ic2GenericMachineMenu(Ic2Menus.VILLAGER_O_MAT, Ic2PanelLayout.VILLAGER_O_MAT, id, inv, this, this.data, (player, btn) -> {
				this.tradeIndex = (this.tradeIndex + 1) % OFFERS.length;
				TradeOffer o = OFFERS[this.tradeIndex];
				player.sendOverlayMessage(Component.literal(
					"Villager-O-Mat #" + (this.tradeIndex + 1) + ": " + o.emeraldCost() + " Emerald/Credit -> "
						+ o.outCount() + "x " + o.output().getName(new ItemStack(o.output())).getString()
				));
				this.setChanged();
			});
		}

		@Override
		protected void loadAdditional(final ValueInput input) {
			super.loadAdditional(input);
			this.items = NonNullList.withSize(3, ItemStack.EMPTY);
			ContainerHelper.loadAllItems(input, this.items);
			this.storedEu = input.getIntOr("StoredEu", 0);
			this.tradeIndex = Math.floorMod(input.getIntOr("TradeIndex", 0), OFFERS.length);
		}

		@Override
		protected void saveAdditional(final ValueOutput output) {
			super.saveAdditional(output);
			ContainerHelper.saveAllItems(output, this.items);
			output.putInt("StoredEu", this.storedEu);
			output.putInt("TradeIndex", this.tradeIndex);
		}
	}
}
