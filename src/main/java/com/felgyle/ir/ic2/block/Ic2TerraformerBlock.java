package com.felgyle.ir.ic2.block;

import com.felgyle.ir.ic2.Ic2BlockEntities;
import com.felgyle.ir.ic2.Ic2Items;
import com.felgyle.ir.ic2.Ic2Sounds;
import com.felgyle.ir.ic2.crop.Ic2CropBlockEntity;
import com.felgyle.ir.ic2.energy.EuTier;
import com.felgyle.ir.ic2.energy.IEuInspectable;
import com.felgyle.ir.ic2.energy.IEuSink;
import com.felgyle.ir.ic2.energy.IWrenchable;
import com.felgyle.ir.ic2.item.TfbpItem;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.BlockHitResult;
import org.jspecify.annotations.Nullable;

/**
 * Classic IC2 HV Terraformer:
 * - Right-click with any TFBP Blueprint to load it (Shift+Right-Click with empty hand to eject it!).
 * - Consumes HV EU to actively reshape a 16-block radius according to the installed TFBP!
 */
public class Ic2TerraformerBlock extends Block implements EntityBlock, IWrenchable {
	public static final BooleanProperty ACTIVE = BooleanProperty.create("active");

	public Ic2TerraformerBlock(final BlockBehaviour.Properties properties) {
		super(properties);
		this.registerDefaultState(this.stateDefinition.any().setValue(ACTIVE, false));
	}

	@Override
	protected void createBlockStateDefinition(final StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(ACTIVE);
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
		if (stack.getItem() instanceof TfbpItem tfbp && tfbp.getMode() != TfbpItem.Mode.BLANK
			&& level.getBlockEntity(pos) instanceof Ic2TerraformerBlockEntity be) {
			if (!level.isClientSide()) {
				ItemStack old = be.swapBlueprint(tfbp.getMode());
				if (!player.getAbilities().instabuild) {
					stack.shrink(1);
				}
				if (!old.isEmpty()) {
					Block.popResource(level, pos.above(), old);
				}
				level.playSound(null, pos, SoundEvents.UI_BUTTON_CLICK.value(), SoundSource.BLOCKS, 0.8F, 1.2F);
				player.sendOverlayMessage(Component.translatable("message.ir.ic2.tfbp_loaded", stack.getHoverName()).withStyle(ChatFormatting.GREEN));
			}
			return InteractionResult.SUCCESS;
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
		if (!level.isClientSide() && level.getBlockEntity(pos) instanceof Ic2TerraformerBlockEntity be) {
			if (player.isShiftKeyDown()) {
				ItemStack ejected = be.swapBlueprint(TfbpItem.Mode.BLANK);
				if (!ejected.isEmpty()) {
					Block.popResource(level, pos.above(), ejected);
					level.playSound(null, pos, SoundEvents.ITEM_PICKUP, SoundSource.BLOCKS, 0.8F, 1.0F);
				}
			} else {
				player.sendOverlayMessage(be.getEuReaderReport());
			}
		}
		return InteractionResult.SUCCESS;
	}

	@Override
	public boolean wrenchDismantle(final Level level, final BlockPos pos, final BlockState state, final Player player) {
		if (level.getBlockEntity(pos) instanceof Ic2TerraformerBlockEntity be) {
			ItemStack bp = be.swapBlueprint(TfbpItem.Mode.BLANK);
			if (!bp.isEmpty()) {
				Block.popResource(level, pos, bp);
			}
		}
		level.removeBlock(pos, false);
		Block.popResource(level, pos, new ItemStack(this.asItem()));
		return true;
	}

	@Override
	public BlockEntity newBlockEntity(final BlockPos pos, final BlockState state) {
		return new Ic2TerraformerBlockEntity(pos, state);
	}

	@Override
	public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(
		final Level level,
		final BlockState state,
		final BlockEntityType<T> type
	) {
		if (level.isClientSide() || type != Ic2BlockEntities.TERRAFORMER) {
			return null;
		}
		return (lvl, p, st, be) -> Ic2TerraformerBlockEntity.serverTick(lvl, p, st, (Ic2TerraformerBlockEntity) be);
	}

	public static class Ic2TerraformerBlockEntity extends BlockEntity implements IEuSink, IEuInspectable {
		public static final int MAX_ENERGY = 100_000;
		private int storedEu = 0;
		private TfbpItem.Mode mode = TfbpItem.Mode.BLANK;
		private int cooldown = 0;
		private int soundTimer = 0;

		public Ic2TerraformerBlockEntity(final BlockPos pos, final BlockState state) {
			super(Ic2BlockEntities.TERRAFORMER, pos, state);
		}

		public ItemStack swapBlueprint(final TfbpItem.Mode nextMode) {
			ItemStack old = itemForMode(this.mode);
			this.mode = nextMode;
			this.setChanged();
			return old;
		}

		private static ItemStack itemForMode(final TfbpItem.Mode mode) {
			Item item = switch (mode) {
				case CULTIVATION -> Ic2Items.TFBP_CULTIVATION;
				case IRRIGATION -> Ic2Items.TFBP_IRRIGATION;
				case CHILLING -> Ic2Items.TFBP_CHILLING;
				case DESERTIFICATION -> Ic2Items.TFBP_DESERTIFICATION;
				case FLATIFICATION -> Ic2Items.TFBP_FLATIFICATION;
				case MUSHROOM -> Ic2Items.TFBP_MUSHROOM;
				default -> null;
			};
			return item != null ? new ItemStack(item) : ItemStack.EMPTY;
		}

		public static void serverTick(final Level level, final BlockPos pos, final BlockState state, final Ic2TerraformerBlockEntity be) {
			if (!(level instanceof ServerLevel serverLevel)) {
				return;
			}
			boolean hasWork = be.mode != TfbpItem.Mode.BLANK && be.storedEu >= be.mode.euPerAction && !serverLevel.hasNeighborSignal(pos);
			if (state.getValue(ACTIVE) != hasWork) {
				serverLevel.setBlock(pos, state.setValue(ACTIVE, hasWork), Block.UPDATE_ALL);
			}
			if (!hasWork) {
				be.soundTimer = 0;
				return;
			}
			if (be.soundTimer <= 0) {
				serverLevel.playSound(null, pos, Ic2Sounds.TERRAFORMER, SoundSource.BLOCKS, 0.45F, 1.0F);
				be.soundTimer = 60;
			} else {
				be.soundTimer--;
			}
			if (be.cooldown > 0) {
				be.cooldown--;
				return;
			}
			be.cooldown = 10;
			if (be.runTerraformStep(serverLevel, pos)) {
				be.storedEu -= be.mode.euPerAction;
				be.setChanged();
			}
		}

		private boolean runTerraformStep(final ServerLevel level, final BlockPos origin) {
			RandomSource rng = level.getRandom();
			for (int attempt = 0; attempt < 8; attempt++) {
				int dx = rng.nextInt(33) - 16;
				int dz = rng.nextInt(33) - 16;
				if (dx == 0 && dz == 0) {
					continue;
				}
				int tx = origin.getX() + dx;
				int tz = origin.getZ() + dz;
				int topY = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, tx, tz) - 1;
				BlockPos ground = new BlockPos(tx, topY, tz);
				BlockState st = level.getBlockState(ground);

				switch (this.mode) {
					case CULTIVATION -> {
						if (st.is(Blocks.DIRT) || st.is(Blocks.SAND) || st.is(Blocks.COARSE_DIRT) || st.is(Blocks.GRAVEL)) {
							level.setBlock(ground, Blocks.GRASS_BLOCK.defaultBlockState(), Block.UPDATE_ALL);
							if (rng.nextInt(4) == 0 && level.getBlockState(ground.above()).isAir()) {
								level.setBlock(ground.above(), (rng.nextBoolean() ? Blocks.DANDELION : Blocks.POPPY).defaultBlockState(), Block.UPDATE_ALL);
							}
							level.sendParticles(ParticleTypes.HAPPY_VILLAGER, tx + 0.5, topY + 1.2, tz + 0.5, 4, 0.3, 0.2, 0.3, 0.02);
							return true;
						}
					}
					case IRRIGATION -> {
						if (level.getBlockEntity(ground.above()) instanceof Ic2CropBlockEntity crop) {
							crop.applyHydration();
							crop.tickCrop(level, ground.above(), level.getBlockState(ground.above()), rng);
							return true;
						}
						if (st.is(Blocks.SAND)) {
							level.setBlock(ground, Blocks.DIRT.defaultBlockState(), Block.UPDATE_ALL);
							return true;
						}
					}
					case CHILLING -> {
						if (st.is(Blocks.WATER)) {
							level.setBlock(ground, Blocks.ICE.defaultBlockState(), Block.UPDATE_ALL);
							return true;
						}
						if (st.isSolidRender() && level.getBlockState(ground.above()).isAir()) {
							level.setBlock(ground.above(), Blocks.SNOW.defaultBlockState(), Block.UPDATE_ALL);
							return true;
						}
					}
					case DESERTIFICATION -> {
						if (st.is(Blocks.GRASS_BLOCK) || st.is(Blocks.DIRT) || st.is(Blocks.PODZOL)) {
							level.setBlock(ground, Blocks.SAND.defaultBlockState(), Block.UPDATE_ALL);
							return true;
						}
						if (st.is(Blocks.WATER)) {
							level.setBlock(ground, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
							return true;
						}
					}
					case FLATIFICATION -> {
						int targetY = origin.getY() - 1;
						if (topY > targetY && st.getDestroySpeed(level, ground) >= 0.0F && st.getDestroySpeed(level, ground) < 20.0F) {
							level.setBlock(ground, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
							return true;
						}
						if (topY < targetY) {
							level.setBlock(new BlockPos(tx, topY + 1, tz), Blocks.DIRT.defaultBlockState(), Block.UPDATE_ALL);
							return true;
						}
					}
					case MUSHROOM -> {
						if (st.is(Blocks.GRASS_BLOCK) || st.is(Blocks.DIRT) || st.is(Blocks.SAND)) {
							level.setBlock(ground, Blocks.MYCELIUM.defaultBlockState(), Block.UPDATE_ALL);
							if (rng.nextInt(5) == 0 && level.getBlockState(ground.above()).isAir()) {
								level.setBlock(ground.above(), (rng.nextBoolean() ? Blocks.RED_MUSHROOM : Blocks.BROWN_MUSHROOM).defaultBlockState(), Block.UPDATE_ALL);
							}
							return true;
						}
					}
					default -> {
						return false;
					}
				}
			}
			return false;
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
			return Math.max(0, MAX_ENERGY - this.storedEu);
		}

		@Override
		public int injectEu(final Direction fromSide, final int amount, final int packetVoltage) {
			int accepted = Math.min(getDemandedEu(), amount);
			if (accepted > 0) {
				this.storedEu += accepted;
				this.setChanged();
			}
			return accepted;
		}

		@Override
		public Component getEuReaderReport() {
			return Component.literal(String.format(
				"Terraformer [%s] | %,d / %,d EU (HV)",
				this.mode.id,
				this.storedEu,
				MAX_ENERGY
			)).withStyle(EuTier.HV.color());
		}

		@Override
		protected void loadAdditional(final ValueInput input) {
			super.loadAdditional(input);
			this.storedEu = input.getIntOr("StoredEu", 0);
			this.mode = TfbpItem.Mode.byId(input.getStringOr("Mode", "blank"));
		}

		@Override
		protected void saveAdditional(final ValueOutput output) {
			super.saveAdditional(output);
			output.putInt("StoredEu", this.storedEu);
			output.putString("Mode", this.mode.id);
		}
	}
}
