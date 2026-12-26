package com.felgyle.ir.ic2.energy2;

import com.felgyle.ir.ic2.Ic2BlockEntities;
import com.felgyle.ir.ic2.Ic2Blocks;
import com.felgyle.ir.ic2.Ic2Items;
import com.felgyle.ir.ic2.energy.IWrenchable;
import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Prediction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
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
 * IC2 Classic Multiblock Industrial Tank & Valves:
 * - {@code tank_wall}: structural glass/steel wall that increases adjacent Tank Valve capacity by +16,000 mB per block!
 * - {@code tank_valve}: stores Water / Lava / Steam / BioFuel / Wood Gas / Alcohol / Whisky / Blazing Lava!
 * - {@code tank_valve_pushing}: automatically pushes stored fluid into adjacent fluid-accepting machines & valves!
 * - {@code tank_valve_teleporting}: wirelessly shares fluid across all Teleporting Valves on the same channel (0..15)!
 */
public class Ic2MultiblockTankBlock extends Block implements EntityBlock, IWrenchable {
	public enum ValveKind {
		NORMAL, PUSHING, TELEPORTING
	}

	private final ValveKind kind;

	public Ic2MultiblockTankBlock(final ValveKind kind, final BlockBehaviour.Properties properties) {
		super(properties);
		this.kind = kind;
	}

	public ValveKind getKind() {
		return this.kind;
	}

	@Override
	public BlockEntity newBlockEntity(final BlockPos pos, final BlockState state) {
		return new Be(pos, state);
	}

	@Override
	public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(final Level level, final BlockState state, final BlockEntityType<T> type) {
		return level.isClientSide() || type != Ic2BlockEntities.MULTIBLOCK_TANK ? null : (lvl, p, st, be) -> Be.serverTick(lvl, p, st, (Be) be);
	}

	@Override
	protected InteractionResult useItemOn(
		final ItemStack stack,
		final BlockState state,
		final Level level,
		final BlockPos pos,
		final Player player,
		final InteractionHand hand,
		final BlockHitResult hit
	) {
		if (!(level.getBlockEntity(pos) instanceof Be be)) return InteractionResult.PASS;
		if (level.isClientSide()) return InteractionResult.SUCCESS;

		String incomingFluid = null;
		ItemStack emptyReturn = ItemStack.EMPTY;
		if (stack.is(Items.WATER_BUCKET)) { incomingFluid = "Water"; emptyReturn = new ItemStack(Items.BUCKET); }
		else if (stack.is(Items.LAVA_BUCKET)) { incomingFluid = "Lava"; emptyReturn = new ItemStack(Items.BUCKET); }
		else if (stack.is(Ic2Items.WATER_CELL)) { incomingFluid = "Water"; emptyReturn = new ItemStack(Ic2Items.EMPTY_CELL); }
		else if (stack.is(Ic2Items.LAVA_CELL)) { incomingFluid = "Lava"; emptyReturn = new ItemStack(Ic2Items.EMPTY_CELL); }
		else if (stack.is(Ic2Items.STEAM_CELL)) { incomingFluid = "Steam"; emptyReturn = new ItemStack(Ic2Items.EMPTY_CELL); }
		else if (stack.is(Ic2Items.BIO_FUEL_CELL)) { incomingFluid = "Bio Fuel"; emptyReturn = new ItemStack(Ic2Items.EMPTY_CELL); }
		else if (stack.is(Ic2Items.WOODGAS_CELL)) { incomingFluid = "Wood Gas"; emptyReturn = new ItemStack(Ic2Items.EMPTY_CELL); }
		else if (stack.is(Ic2Items.ALCOHOL_CELL)) { incomingFluid = "Alcohol"; emptyReturn = new ItemStack(Ic2Items.EMPTY_CELL); }
		else if (stack.is(Ic2Items.WHISKY_CELL)) { incomingFluid = "Whisky"; emptyReturn = new ItemStack(Ic2Items.EMPTY_CELL); }
		else if (stack.is(Ic2Items.BLAZING_LAVA_CELL)) { incomingFluid = "Blazing Lava"; emptyReturn = new ItemStack(Ic2Items.EMPTY_CELL); }

		if (incomingFluid != null) {
			if (be.insertFluid((ServerLevel) level, incomingFluid, 1000) == 1000) {
				if (!player.isCreative()) {
					stack.shrink(1);
					player.getInventory().placeItemBackInInventory(emptyReturn, Prediction.SERVER_ONLY);
				}
				level.playSound(null, pos, SoundEvents.BUCKET_EMPTY, SoundSource.BLOCKS, 0.8F, 1.0F);
				player.sendOverlayMessage(be.getStatus((ServerLevel) level));
				return InteractionResult.SUCCESS;
			}
		} else if (stack.is(Items.BUCKET) || stack.is(Ic2Items.EMPTY_CELL)) {
			boolean cell = stack.is(Ic2Items.EMPTY_CELL);
			String f = be.fluidName;
			ItemStack filled = cell ? filledCellFor(f) : filledBucketFor(f);
			if (!filled.isEmpty() && be.amountMb >= 1000) {
				be.amountMb -= 1000;
				if (be.amountMb == 0) be.fluidName = "";
				be.setChanged();
				if (!player.isCreative()) {
					stack.shrink(1);
					player.getInventory().placeItemBackInInventory(filled, Prediction.SERVER_ONLY);
				}
				level.playSound(null, pos, SoundEvents.BUCKET_FILL, SoundSource.BLOCKS, 0.8F, 1.0F);
				player.sendOverlayMessage(be.getStatus((ServerLevel) level));
				return InteractionResult.SUCCESS;
			}
		}
		return super.useItemOn(stack, state, level, pos, player, hand, hit);
	}

	private static ItemStack filledBucketFor(final String fluid) {
		return switch (fluid) {
			case "Water" -> new ItemStack(Items.WATER_BUCKET);
			case "Lava" -> new ItemStack(Items.LAVA_BUCKET);
			default -> ItemStack.EMPTY;
		};
	}

	private static ItemStack filledCellFor(final String fluid) {
		return switch (fluid) {
			case "Water" -> new ItemStack(Ic2Items.WATER_CELL);
			case "Lava" -> new ItemStack(Ic2Items.LAVA_CELL);
			case "Steam" -> new ItemStack(Ic2Items.STEAM_CELL);
			case "Bio Fuel" -> new ItemStack(Ic2Items.BIO_FUEL_CELL);
			case "Wood Gas" -> new ItemStack(Ic2Items.WOODGAS_CELL);
			case "Alcohol" -> new ItemStack(Ic2Items.ALCOHOL_CELL);
			case "Whisky" -> new ItemStack(Ic2Items.WHISKY_CELL);
			case "Blazing Lava" -> new ItemStack(Ic2Items.BLAZING_LAVA_CELL);
			default -> ItemStack.EMPTY;
		};
	}

	@Override
	protected InteractionResult useWithoutItem(final BlockState state, final Level level, final BlockPos pos, final Player player, final BlockHitResult hit) {
		if (!level.isClientSide() && level instanceof ServerLevel sl && level.getBlockEntity(pos) instanceof Be be) {
			if (player.isShiftKeyDown() && this.kind == ValveKind.TELEPORTING) {
				be.channel = (be.channel + 1) % 16;
				be.setChanged();
			}
			player.sendOverlayMessage(be.getStatus(sl));
		}
		return InteractionResult.SUCCESS;
	}

	@Override
	public boolean wrenchDismantle(final Level level, final BlockPos pos, final BlockState state, final Player player) {
		level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
		level.addFreshEntity(new ItemEntity(level, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, new ItemStack(this)));
		return true;
	}

	public static class Be extends BlockEntity {
		private static final Map<Integer, Set<BlockPos>> FLUID_TELEPORT = new ConcurrentHashMap<>();
		private String fluidName = "";
		private int amountMb = 0;
		private int channel = 0;

		public Be(final BlockPos pos, final BlockState state) {
			super(Ic2BlockEntities.MULTIBLOCK_TANK, pos, state);
		}

		public static void clearChannels() {
			FLUID_TELEPORT.clear();
		}

		public int computeCapacity(final ServerLevel level) {
			// BFS up to 64 connected tank_wall blocks (+16,000 mB each!)
			Set<BlockPos> seen = new HashSet<>();
			ArrayDeque<BlockPos> q = new ArrayDeque<>();
			seen.add(this.worldPosition);
			q.add(this.worldPosition);
			int walls = 0;
			while (!q.isEmpty() && seen.size() < 64) {
				BlockPos cur = q.poll();
				for (Direction d : Direction.values()) {
					BlockPos np = cur.relative(d);
					if (seen.add(np) && level.getBlockState(np).is(Ic2Blocks.TANK_WALL)) {
						walls++;
						q.add(np);
					}
				}
			}
			return 16_000 + walls * 16_000;
		}

		public int insertFluid(final ServerLevel level, final String fluid, final int amount) {
			if (!this.fluidName.isEmpty() && !this.fluidName.equals(fluid)) return 0;
			int cap = this.computeCapacity(level);
			int acc = Math.min(cap - this.amountMb, Math.max(0, amount));
			if (acc > 0) {
				this.fluidName = fluid;
				this.amountMb += acc;
				this.setChanged();
			}
			return acc;
		}

		public Component getStatus(final ServerLevel level) {
			String name = this.fluidName.isEmpty() ? "Empty" : this.fluidName;
			String extra = (this.getBlockState().getBlock() instanceof Ic2MultiblockTankBlock b && b.getKind() == ValveKind.TELEPORTING)
				? " | Ch #" + this.channel : "";
			return Component.literal(String.format(
				"Tank Valve | %s: %,d / %,d mB%s",
				name, this.amountMb, this.computeCapacity(level), extra
			)).withStyle(ChatFormatting.AQUA);
		}

		public static void serverTick(final Level level, final BlockPos pos, final BlockState state, final Be be) {
			if (!(level instanceof ServerLevel sl) || sl.getGameTime() % 10 != 0) return;
			if (!(state.getBlock() instanceof Ic2MultiblockTankBlock b)) return;
			if (b.getKind() == ValveKind.TELEPORTING) {
				FLUID_TELEPORT.computeIfAbsent(be.channel, k -> ConcurrentHashMap.newKeySet()).add(pos.immutable());
				if (be.amountMb >= 500 && !be.fluidName.isEmpty()) {
					for (BlockPos peerPos : FLUID_TELEPORT.getOrDefault(be.channel, Set.of())) {
						if (peerPos.equals(pos) || !sl.isLoaded(peerPos)) continue;
						if (sl.getBlockEntity(peerPos) instanceof Be peer && peer.amountMb + 500 < be.amountMb) {
							int moved = peer.insertFluid(sl, be.fluidName, 500);
							if (moved > 0) {
								be.amountMb -= moved;
								if (be.amountMb == 0) be.fluidName = "";
								be.setChanged();
								break;
							}
						}
					}
				}
			} else if (b.getKind() == ValveKind.PUSHING && be.amountMb > 0 && !be.fluidName.isEmpty()) {
				for (Direction d : Direction.values()) {
					if (sl.getBlockEntity(pos.relative(d)) instanceof Be neighbor) {
						int moved = neighbor.insertFluid(sl, be.fluidName, Math.min(1000, be.amountMb));
						if (moved > 0) {
							be.amountMb -= moved;
							if (be.amountMb == 0) be.fluidName = "";
							be.setChanged();
							break;
						}
					}
				}
			}
		}

		@Override
		public void setRemoved() {
			var set = FLUID_TELEPORT.get(this.channel);
			if (set != null) set.remove(this.worldPosition);
			super.setRemoved();
		}

		@Override
		protected void loadAdditional(final ValueInput input) {
			super.loadAdditional(input);
			this.fluidName = input.getStringOr("Fluid", "");
			this.amountMb = input.getIntOr("Amount", 0);
			this.channel = Math.floorMod(input.getIntOr("Channel", 0), 16);
		}

		@Override
		protected void saveAdditional(final ValueOutput output) {
			super.saveAdditional(output);
			output.putString("Fluid", this.fluidName);
			output.putInt("Amount", this.amountMb);
			output.putInt("Channel", this.channel);
		}
	}
}
