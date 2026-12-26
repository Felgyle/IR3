package com.felgyle.ir.ic2.crop;

import com.felgyle.ir.ic2.Ic2BlockEntities;
import com.felgyle.ir.ic2.Ic2Items;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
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
 * Classic IC2 Booze Barrel for fermenting Beer, Whisky, and Rum:
 * - Add Water Cell/Bucket + Wheat + Hops -> ferments Beer (ages further into Whisky!)
 * - Add Sugar Cane -> ferments Rum!
 * - Right-click with Empty Stone Mug ({@code ir:mug}) to draw the brewed drink!
 */
public class Ic2BarrelBlock extends Block implements EntityBlock {
	public Ic2BarrelBlock(final BlockBehaviour.Properties properties) {
		super(properties);
	}

	@Override
	protected InteractionResult useItemOn(
		final ItemStack stack,
		final BlockState state,
		final Level level,
		final BlockPos pos,
		final Player player,
		final InteractionHand hand,
		final BlockHitResult hitResult
	) {
		if (!(level.getBlockEntity(pos) instanceof Ic2BarrelBlockEntity be)) {
			return InteractionResult.PASS;
		}
		if (!level.isClientSide()) {
			boolean creative = player.getAbilities().instabuild;
			if (stack.is(Ic2Items.MUG)) {
				Item drink = be.drawDrink();
				if (drink != null) {
					if (!creative) {
						stack.shrink(1);
					}
					ItemStack poured = new ItemStack(drink);
					if (!player.getInventory().add(poured)) {
						level.addFreshEntity(new ItemEntity(level, player.getX(), player.getY() + 0.5, player.getZ(), poured));
					}
					level.playSound(null, pos, SoundEvents.BOTTLE_FILL, SoundSource.BLOCKS, 0.9F, 1.0F);
					return InteractionResult.SUCCESS;
				}
				player.sendOverlayMessage(Component.translatable("message.ir.ic2.barrel_not_ready").withStyle(ChatFormatting.YELLOW));
				return InteractionResult.SUCCESS;
			}
			if (be.tryAddIngredient(stack, creative)) {
				level.playSound(null, pos, SoundEvents.BREWING_STAND_BREW, SoundSource.BLOCKS, 0.7F, 1.15F);
				player.sendOverlayMessage(be.getStatusMessage());
				return InteractionResult.SUCCESS;
			}
		}
		return super.useItemOn(stack, state, level, pos, player, hand, hitResult);
	}

	@Override
	protected InteractionResult useWithoutItem(
		final BlockState state,
		final Level level,
		final BlockPos pos,
		final Player player,
		final BlockHitResult hitResult
	) {
		if (!level.isClientSide() && level.getBlockEntity(pos) instanceof Ic2BarrelBlockEntity be) {
			player.sendOverlayMessage(be.getStatusMessage());
		}
		return InteractionResult.SUCCESS;
	}

	@Override
	public BlockEntity newBlockEntity(final BlockPos pos, final BlockState state) {
		return new Ic2BarrelBlockEntity(pos, state);
	}

	@Override
	public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(
		final Level level,
		final BlockState state,
		final BlockEntityType<T> type
	) {
		if (level.isClientSide() || type != Ic2BlockEntities.BARREL) {
			return null;
		}
		return (lvl, p, st, be) -> Ic2BarrelBlockEntity.serverTick(lvl, p, st, (Ic2BarrelBlockEntity) be);
	}

	public static class Ic2BarrelBlockEntity extends BlockEntity {
		private int mode = 0; // 0=empty, 1=beer/whisky, 2=rum
		private int water = 0;
		private int wheat = 0;
		private int hops = 0;
		private int cane = 0;
		private int ageTicks = 0;
		private int servings = 0;

		public Ic2BarrelBlockEntity(final BlockPos pos, final BlockState state) {
			super(Ic2BlockEntities.BARREL, pos, state);
		}

		public static void serverTick(final Level level, final BlockPos pos, final BlockState state, final Ic2BarrelBlockEntity be) {
			if (be.servings > 0 && be.ageTicks < 24_000) {
				be.ageTicks++;
				if (be.ageTicks % 100 == 0) {
					be.setChanged();
				}
			}
		}

		public boolean tryAddIngredient(final ItemStack stack, final boolean creative) {
			if (stack.is(Ic2Items.WATER_CELL) || stack.is(Items.WATER_BUCKET)) {
				if (this.mode == 2 || this.water >= 16) {
					return false;
				}
				this.mode = 1;
				this.water += 4;
				if (!creative) {
					stack.shrink(1);
				}
				updateServings();
				return true;
			}
			if (stack.is(Items.WHEAT)) {
				if (this.mode == 2 || this.wheat >= 16) {
					return false;
				}
				this.mode = 1;
				this.wheat++;
				if (!creative) {
					stack.shrink(1);
				}
				updateServings();
				return true;
			}
			if (stack.is(Ic2Items.HOPS)) {
				if (this.mode == 2 || this.hops >= 16) {
					return false;
				}
				this.mode = 1;
				this.hops++;
				if (!creative) {
					stack.shrink(1);
				}
				updateServings();
				return true;
			}
			if (stack.is(Items.SUGAR_CANE)) {
				if (this.mode == 1 || this.cane >= 32) {
					return false;
				}
				this.mode = 2;
				this.cane++;
				if (!creative) {
					stack.shrink(1);
				}
				updateServings();
				return true;
			}
			return false;
		}

		private void updateServings() {
			if (this.mode == 1 && this.water > 0 && this.wheat > 0 && this.hops > 0) {
				this.servings = Math.min(16, this.water + this.wheat);
			} else if (this.mode == 2 && this.cane >= 4) {
				this.servings = Math.min(16, this.cane / 2);
			}
			this.setChanged();
		}

		public @Nullable Item drawDrink() {
			if (this.servings <= 0 || this.ageTicks < 200) {
				return null;
			}
			this.servings--;
			Item out = this.mode == 2
				? Ic2Items.RUM_MUG
				: (this.ageTicks >= 2400 ? Ic2Items.WHISKY_MUG : Ic2Items.BEER_MUG);
			if (this.servings == 0) {
				this.mode = 0;
				this.water = 0;
				this.wheat = 0;
				this.hops = 0;
				this.cane = 0;
				this.ageTicks = 0;
			}
			this.setChanged();
			return out;
		}

		public Component getStatusMessage() {
			if (this.mode == 0) {
				return Component.translatable("message.ir.ic2.barrel_empty").withStyle(ChatFormatting.GRAY);
			}
			if (this.mode == 2) {
				return Component.literal(String.format("Rum Barrel | Cane: %d | Servings: %d | Age: %ds", this.cane, this.servings, this.ageTicks / 20))
					.withStyle(ChatFormatting.GOLD);
			}
			return Component.literal(String.format(
				"Beer Barrel | Water: %d | Wheat: %d | Hops: %d | Servings: %d | Age: %ds",
				this.water, this.wheat, this.hops, this.servings, this.ageTicks / 20
			)).withStyle(ChatFormatting.YELLOW);
		}

		@Override
		protected void loadAdditional(final ValueInput input) {
			super.loadAdditional(input);
			this.mode = input.getIntOr("Mode", 0);
			this.water = input.getIntOr("Water", 0);
			this.wheat = input.getIntOr("Wheat", 0);
			this.hops = input.getIntOr("Hops", 0);
			this.cane = input.getIntOr("Cane", 0);
			this.ageTicks = input.getIntOr("AgeTicks", 0);
			this.servings = input.getIntOr("Servings", 0);
		}

		@Override
		protected void saveAdditional(final ValueOutput output) {
			super.saveAdditional(output);
			output.putInt("Mode", this.mode);
			output.putInt("Water", this.water);
			output.putInt("Wheat", this.wheat);
			output.putInt("Hops", this.hops);
			output.putInt("Cane", this.cane);
			output.putInt("AgeTicks", this.ageTicks);
			output.putInt("Servings", this.servings);
		}
	}
}
