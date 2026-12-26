package com.felgyle.ir.ic2.crop;

import com.felgyle.ir.ic2.Ic2Items;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Classic IC2 Crop Sticks block placed on Farmland:
 * - Right-click with Crop Sticks -> Crossed Crop Sticks (breeds hybrid offspring from adjacent crops!)
 * - Right-click with Seeds / Seed Bag -> plants crop
 * - Right-click with Fertilizer / Hydration Cell / Weed-EX -> boosts soil
 * - Right-click mature crop (stage 3) -> renewable harvest!
 */
public class Ic2CropBlock extends Block implements EntityBlock {
	public static final BooleanProperty CROSSED = BooleanProperty.create("crossed");
	public static final IntegerProperty STAGE = IntegerProperty.create("stage", 0, 3); // 0=empty, 1=sprout, 2=growing, 3=mature
	private static final VoxelShape SHAPE = Block.box(2.0, 0.0, 2.0, 14.0, 14.0, 14.0);

	public Ic2CropBlock(final BlockBehaviour.Properties properties) {
		super(properties);
		this.registerDefaultState(this.stateDefinition.any().setValue(CROSSED, false).setValue(STAGE, 0));
	}

	@Override
	protected void createBlockStateDefinition(final StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(CROSSED, STAGE);
	}

	@Override
	protected boolean canSurvive(final BlockState state, final LevelReader level, final BlockPos pos) {
		return level.getBlockState(pos.below()).is(Blocks.FARMLAND);
	}

	@Override
	protected VoxelShape getShape(final BlockState state, final BlockGetter level, final BlockPos pos, final CollisionContext context) {
		return SHAPE;
	}

	@Override
	protected void randomTick(final BlockState state, final ServerLevel level, final BlockPos pos, final RandomSource random) {
		if (level.getBlockEntity(pos) instanceof Ic2CropBlockEntity be) {
			be.tickCrop(level, pos, state, random);
		}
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
		if (!(level.getBlockEntity(pos) instanceof Ic2CropBlockEntity be)) {
			return InteractionResult.PASS;
		}
		if (stack.is(Ic2Items.CROP_STICKS) && be.getSpecies() == null && !state.getValue(CROSSED)) {
			if (!level.isClientSide()) {
				level.setBlock(pos, state.setValue(CROSSED, true), Block.UPDATE_ALL);
				if (!player.getAbilities().instabuild) {
					stack.shrink(1);
				}
				level.playSound(null, pos, SoundEvents.WOOD_PLACE, SoundSource.BLOCKS, 0.8F, 1.1F);
			}
			return InteractionResult.SUCCESS;
		}
		if (stack.is(Ic2Items.FERTILIZER)) {
			if (!level.isClientSide() && be.applyFertilizer()) {
				if (!player.getAbilities().instabuild) {
					stack.shrink(1);
				}
				((ServerLevel) level).sendParticles(ParticleTypes.HAPPY_VILLAGER, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 6, 0.25, 0.25, 0.25, 0.02);
			}
			return InteractionResult.SUCCESS;
		}
		if (stack.is(Ic2Items.HYDRATION_CELL)) {
			if (!level.isClientSide() && be.applyHydration()) {
				if (!player.getAbilities().instabuild) {
					stack.shrink(1);
				}
				((ServerLevel) level).sendParticles(ParticleTypes.SPLASH, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 6, 0.25, 0.25, 0.25, 0.02);
			}
			return InteractionResult.SUCCESS;
		}
		if (stack.is(Ic2Items.WEED_EX)) {
			if (!level.isClientSide() && be.applyWeedEx()) {
				if (!player.getAbilities().instabuild) {
					stack.shrink(1);
				}
				((ServerLevel) level).sendParticles(ParticleTypes.COMPOSTER, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 6, 0.25, 0.25, 0.25, 0.02);
			}
			return InteractionResult.SUCCESS;
		}
		if (stack.is(Ic2Items.OVERGROWTH_FERTILIZER) && be.getSpecies() != null && state.getValue(STAGE) < 3) {
			if (!level.isClientSide()) {
				level.setBlock(pos, state.setValue(STAGE, 3), Block.UPDATE_ALL);
				if (!player.getAbilities().instabuild) stack.shrink(1);
				((ServerLevel) level).sendParticles(ParticleTypes.HAPPY_VILLAGER, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 10, 0.3, 0.3, 0.3, 0.04);
			}
			return InteractionResult.SUCCESS;
		}
		if (stack.is(Ic2Items.RESTORING_FERTILIZER)) {
			if (!level.isClientSide()) {
				be.applyFertilizer();
				be.applyHydration();
				be.applyWeedEx();
				if (!player.getAbilities().instabuild) stack.shrink(1);
				((ServerLevel) level).sendParticles(ParticleTypes.HAPPY_VILLAGER, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 8, 0.3, 0.3, 0.3, 0.03);
			}
			return InteractionResult.SUCCESS;
		}
		if (be.getSpecies() == null && !state.getValue(CROSSED)) {
			if (stack.getItem() instanceof CropSeedBagItem) {
				if (!level.isClientSide()) {
					be.plant(
						CropSeedBagItem.getSpecies(stack),
						CropSeedBagItem.getGrowth(stack),
						CropSeedBagItem.getGain(stack),
						CropSeedBagItem.getResistance(stack)
					);
					if (!player.getAbilities().instabuild) {
						stack.shrink(1);
					}
					level.playSound(null, pos, SoundEvents.CROP_PLANTED, SoundSource.BLOCKS, 0.85F, 1.0F);
				}
				return InteractionResult.SUCCESS;
			}
			Ic2CropSpecies direct = Ic2CropSpecies.fromPlantingItem(stack.getItem());
			if (direct != null) {
				if (!level.isClientSide()) {
					be.plant(direct, 1, 1, 1);
					if (!player.getAbilities().instabuild) {
						stack.shrink(1);
					}
					level.playSound(null, pos, SoundEvents.CROP_PLANTED, SoundSource.BLOCKS, 0.85F, 1.0F);
				}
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
		if (!level.isClientSide() && state.getValue(STAGE) == 3 && level.getBlockEntity(pos) instanceof Ic2CropBlockEntity be && be.getSpecies() != null) {
			ItemStack drop = be.harvestDrop(level.getRandom());
			if (!drop.isEmpty()) {
				Block.popResource(level, pos, drop);
			}
			// 35% chance to also drop a Seed Bag with inherited G/G/R genetics!
			if (level.getRandom().nextInt(100) < 35) {
				ItemStack bag = be.createSeedBag();
				if (!bag.isEmpty()) {
					Block.popResource(level, pos, bag);
				}
			}
			level.setBlock(pos, state.setValue(STAGE, 1), Block.UPDATE_ALL);
			level.playSound(null, pos, SoundEvents.CROP_BREAK, SoundSource.BLOCKS, 0.85F, 1.1F);
			return InteractionResult.SUCCESS;
		}
		return InteractionResult.PASS;
	}

	@Override
	public BlockState playerWillDestroy(final Level level, final BlockPos pos, final BlockState state, final Player player) {
		if (!level.isClientSide() && !player.getAbilities().instabuild && level.getBlockEntity(pos) instanceof Ic2CropBlockEntity be) {
			if (be.getSpecies() != null && state.getValue(STAGE) >= 2) {
				ItemStack bag = be.createSeedBag();
				if (!bag.isEmpty()) {
					Block.popResource(level, pos, bag);
				}
			}
		}
		return super.playerWillDestroy(level, pos, state, player);
	}

	@Override
	public BlockEntity newBlockEntity(final BlockPos pos, final BlockState state) {
		return new Ic2CropBlockEntity(pos, state);
	}
}
