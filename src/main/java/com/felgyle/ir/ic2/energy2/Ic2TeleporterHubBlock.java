package com.felgyle.ir.ic2.energy2;

import com.felgyle.ir.ic2.Ic2BlockEntities;
import com.felgyle.ir.ic2.Ic2Menus;
import com.felgyle.ir.ic2.Ic2Sounds;
import com.felgyle.ir.ic2.energy.EuItemHelper;
import com.felgyle.ir.ic2.energy.EuTier;
import com.felgyle.ir.ic2.energy.IElectricItem;
import com.felgyle.ir.ic2.energy.IEuInspectable;
import com.felgyle.ir.ic2.energy.IEuSink;
import com.felgyle.ir.ic2.energy.IWrenchable;
import com.felgyle.ir.ic2.item.FrequencyTransmitterItem;
import com.felgyle.ir.ic2.menu.Ic2GenericMachineMenu;
import com.felgyle.ir.ic2.menu.Ic2PanelLayout;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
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
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.BlockHitResult;
import org.jspecify.annotations.Nullable;

/**
 * LuV Teleporter Hub: holds up to 9 linked Frequency Transmitters and teleports players directly
 * to any saved destination (even cross-dimension!) from its GUI!
 */
public class Ic2TeleporterHubBlock extends Block implements EntityBlock, IWrenchable {
	public static final BooleanProperty ACTIVE = BooleanProperty.create("active");

	public Ic2TeleporterHubBlock(final BlockBehaviour.Properties properties) {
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
		return level.isClientSide() || type != Ic2BlockEntities.TELEPORTER_HUB ? null : (lvl, p, st, be) -> Be.serverTick(lvl, p, st, (Be) be);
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
		public static final int SLOT_BAT = 9;
		public static final int MAX_EU = 5_000_000;
		private static final int WARP_COST = 25_000;

		private NonNullList<ItemStack> items = NonNullList.withSize(10, ItemStack.EMPTY);
		private int storedEu = 0;
		private int selectedSlot = 0;

		private final ContainerData data = new ContainerData() {
			@Override
			public int get(final int i) {
				return switch (i) {
					case 0 -> Be.this.storedEu & 0xFFFF;
					case 1 -> (Be.this.storedEu >>> 16) & 0xFFFF;
					case 2 -> MAX_EU & 0xFFFF;
					case 3 -> (MAX_EU >>> 16) & 0xFFFF;
					case 6 -> Be.this.selectedSlot;
					default -> 0;
				};
			}

			@Override
			public void set(final int i, final int v) {
				if (i == 6) Be.this.selectedSlot = Math.floorMod(v, 9);
			}

			@Override
			public int getCount() {
				return Ic2GenericMachineMenu.DATA_COUNT;
			}
		};

		public Be(final BlockPos pos, final BlockState state) {
			super(Ic2BlockEntities.TELEPORTER_HUB, pos, state);
		}

		public static void serverTick(final Level level, final BlockPos pos, final BlockState state, final Be be) {
			if (!(level instanceof ServerLevel serverLevel)) {
				return;
			}
			boolean dirty = false;
			if (be.storedEu < MAX_EU) {
				ItemStack bat = be.items.get(SLOT_BAT);
				if (!bat.isEmpty() && bat.getItem() instanceof IElectricItem) {
					int pulled = EuItemHelper.discharge(bat, Math.min(EuTier.LUV.maxPacket(), MAX_EU - be.storedEu), EuTier.LUV.level(), false);
					if (pulled > 0) {
						be.storedEu += pulled;
						dirty = true;
					}
				}
			}
			boolean active = be.storedEu >= WARP_COST;
			if (state.getValue(ACTIVE) != active) {
				serverLevel.setBlock(pos, state.setValue(ACTIVE, active), Block.UPDATE_ALL);
			}
			if (dirty) {
				be.setChanged();
			}
		}

		public void teleportPlayer(final ServerPlayer player) {
			if (!(this.level instanceof ServerLevel serverLevel)) {
				return;
			}
			ItemStack tx = this.items.get(Math.floorMod(this.selectedSlot, 9));
			if (!(tx.getItem() instanceof FrequencyTransmitterItem) || !FrequencyTransmitterItem.hasLink(tx)) {
				player.sendOverlayMessage(Component.literal("No linked Frequency Transmitter in slot #" + (this.selectedSlot + 1)));
				return;
			}
			if (this.storedEu < WARP_COST && !player.getAbilities().instabuild) {
				player.sendOverlayMessage(Component.literal("Need " + WARP_COST + " EU to teleport!"));
				return;
			}
			BlockPos dest = FrequencyTransmitterItem.getLinkedPos(tx);
			String dimStr = FrequencyTransmitterItem.getLinkedDim(tx);
			if (dest == null) return;
			ServerLevel targetLevel = serverLevel;
			if (dimStr != null && !dimStr.isEmpty()) {
				Identifier dimId = Identifier.tryParse(dimStr);
				if (dimId != null) {
					ServerLevel resolved = serverLevel.getServer().getLevel(ResourceKey.create(Registries.DIMENSION, dimId));
					if (resolved != null) targetLevel = resolved;
				}
			}
			if (!player.getAbilities().instabuild) {
				this.storedEu -= WARP_COST;
				this.setChanged();
			}
			serverLevel.playSound(null, this.worldPosition, Ic2Sounds.TELEPORT, SoundSource.BLOCKS, 1.0F, 1.0F);
			player.closeContainer();
			player.teleportTo(targetLevel, dest.getX() + 0.5, dest.getY() + 1.05, dest.getZ() + 0.5, Set.of(), player.getYRot(), player.getXRot(), false);
			targetLevel.playSound(null, dest, Ic2Sounds.TELEPORT, SoundSource.BLOCKS, 1.0F, 1.0F);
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
			return EuTier.LUV.maxPacket();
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
				"Teleporter Hub | Slot #%d | %,d / %,d EU (LuV)",
				this.selectedSlot + 1, this.storedEu, MAX_EU
			)).withStyle(EuTier.LUV.color());
		}

		@Override
		public int getContainerSize() {
			return 10;
		}

		@Override
		protected Component getDefaultName() {
			return Component.translatable("block.ir.teleporter_hub");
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
			return new Ic2GenericMachineMenu(Ic2Menus.TELEPORTER_HUB, Ic2PanelLayout.TELEPORTER_HUB, id, inv, this, this.data, (player, btn) -> {
				if (btn == 0) {
					this.selectedSlot = (this.selectedSlot + 1) % 9;
					this.setChanged();
				} else if (btn == 1 && player instanceof ServerPlayer sp) {
					this.teleportPlayer(sp);
				}
			});
		}

		@Override
		protected void loadAdditional(final ValueInput input) {
			super.loadAdditional(input);
			this.items = NonNullList.withSize(10, ItemStack.EMPTY);
			ContainerHelper.loadAllItems(input, this.items);
			this.storedEu = input.getIntOr("StoredEu", 0);
			this.selectedSlot = Math.floorMod(input.getIntOr("SelectedSlot", 0), 9);
		}

		@Override
		protected void saveAdditional(final ValueOutput output) {
			super.saveAdditional(output);
			ContainerHelper.saveAllItems(output, this.items);
			output.putInt("StoredEu", this.storedEu);
			output.putInt("SelectedSlot", this.selectedSlot);
		}
	}
}
