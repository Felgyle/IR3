package com.felgyle.ir.ic2.armor;

import com.felgyle.ir.ic2.Ic2BlockEntities;
import com.felgyle.ir.ic2.Ic2Items;
import com.felgyle.ir.ic2.Ic2Menus;
import com.felgyle.ir.ic2.energy.IWrenchable;
import com.felgyle.ir.ic2.menu.Ic2GenericMachineMenu;
import com.felgyle.ir.ic2.menu.Ic2PanelLayout;
import java.util.ArrayList;
import java.util.List;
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
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.item.Item;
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
 * Armor Configurator: insert any IC2 Electric Armor / Jetpack / Pack in Slot 0 and freely install or
 * remove up to 6 Armor Modules in Slots 1..6 with automatic real-time synchronization!
 */
public class Ic2ArmorConfiguratorBlock extends HorizontalDirectionalBlock implements EntityBlock, IWrenchable {
	public Ic2ArmorConfiguratorBlock(final BlockBehaviour.Properties properties) {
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
			be.clearModuleSlotsOnly();
			Containers.dropContents(level, pos, be);
		}
		level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
		level.addFreshEntity(new ItemEntity(level, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, new ItemStack(this)));
		return true;
	}

	public static class Be extends BaseContainerBlockEntity {
		private NonNullList<ItemStack> items = NonNullList.withSize(7, ItemStack.EMPTY);
		private boolean syncing = false;

		public Be(final BlockPos pos, final BlockState state) {
			super(Ic2BlockEntities.ARMOR_CONFIGURATOR, pos, state);
		}

		private void clearModuleSlotsOnly() {
			this.syncing = true;
			for (int i = 1; i <= 6; i++) {
				this.items.set(i, ItemStack.EMPTY);
			}
			this.syncing = false;
		}

		private void loadModulesFromArmor() {
			this.syncing = true;
			for (int i = 1; i <= 6; i++) {
				this.items.set(i, ItemStack.EMPTY);
			}
			ItemStack armor = this.items.get(0);
			if (!armor.isEmpty() && armor.getItem() instanceof Ic2ElectricArmorItem) {
				List<Ic2ArmorModuleItem.ModuleType> mods = Ic2ArmorModuleItem.getInstalledModules(armor);
				for (int i = 0; i < Math.min(6, mods.size()); i++) {
					Item modItem = Ic2Items.armorModuleItem(mods.get(i));
					if (modItem != null) {
						this.items.set(1 + i, new ItemStack(modItem));
					}
				}
			}
			this.syncing = false;
		}

		private void saveModulesToArmor() {
			ItemStack armor = this.items.get(0);
			if (armor.isEmpty() || !(armor.getItem() instanceof Ic2ElectricArmorItem)) {
				return;
			}
			List<Ic2ArmorModuleItem.ModuleType> mods = new ArrayList<>();
			for (int i = 1; i <= 6; i++) {
				ItemStack st = this.items.get(i);
				if (st.getItem() instanceof Ic2ArmorModuleItem mi && mi.getModuleType() != Ic2ArmorModuleItem.ModuleType.BASE) {
					mods.add(mi.getModuleType());
				}
			}
			Ic2ArmorModuleItem.setInstalledModules(armor, mods);
		}

		@Override
		public boolean canPlaceItem(final int slot, final ItemStack stack) {
			if (slot == 0) {
				return stack.getItem() instanceof Ic2ElectricArmorItem;
			}
			return !this.items.get(0).isEmpty()
				&& stack.getItem() instanceof Ic2ArmorModuleItem mi
				&& mi.getModuleType() != Ic2ArmorModuleItem.ModuleType.BASE;
		}

		@Override
		public void setItem(final int slot, final ItemStack stack) {
			super.setItem(slot, stack);
			if (this.syncing) return;
			if (slot == 0) {
				this.loadModulesFromArmor();
			} else {
				this.saveModulesToArmor();
			}
			this.setChanged();
		}

		@Override
		public ItemStack removeItem(final int slot, final int amount) {
			ItemStack removed = super.removeItem(slot, amount);
			if (!this.syncing && !removed.isEmpty()) {
				if (slot == 0) {
					this.clearModuleSlotsOnly();
				} else {
					this.saveModulesToArmor();
				}
				this.setChanged();
			}
			return removed;
		}

		@Override
		public int getContainerSize() {
			return 7;
		}

		@Override
		protected Component getDefaultName() {
			return Component.translatable("block.ir.armor_configurator");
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
			return new Ic2GenericMachineMenu(
				Ic2Menus.ARMOR_CONFIGURATOR,
				Ic2PanelLayout.ARMOR_CONFIGURATOR,
				id,
				inv,
				this,
				new SimpleContainerData(Ic2GenericMachineMenu.DATA_COUNT),
				null
			);
		}

		@Override
		protected void loadAdditional(final ValueInput input) {
			super.loadAdditional(input);
			this.items = NonNullList.withSize(7, ItemStack.EMPTY);
			ContainerHelper.loadAllItems(input, this.items);
			this.loadModulesFromArmor();
		}

		@Override
		protected void saveAdditional(final ValueOutput output) {
			super.saveAdditional(output);
			this.saveModulesToArmor();
			ContainerHelper.saveAllItems(output, this.items);
		}
	}
}
