package com.felgyle.ir.ic2.crop;

import com.felgyle.ir.ic2.Ic2BlockEntities;
import com.felgyle.ir.ic2.Ic2Items;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;

/**
 * Block entity holding IC2 Classic crop genetics (Species, Growth/Gain/Resistance 1..31),
 * soil nutrients, hydration, and Weed-EX protection.
 */
public class Ic2CropBlockEntity extends BlockEntity {
	private @Nullable Ic2CropSpecies species = null;
	private int growth = 1;
	private int gain = 1;
	private int resistance = 1;
	private int nutrients = 0;
	private int hydration = 0;
	private int weedEx = 0;
	private int growthPoints = 0;

	public Ic2CropBlockEntity(final BlockPos pos, final BlockState state) {
		super(Ic2BlockEntities.CROP, pos, state);
	}

	public @Nullable Ic2CropSpecies getSpecies() {
		return this.species;
	}

	public int getGrowth() {
		return this.growth;
	}

	public int getGain() {
		return this.gain;
	}

	public int getResistance() {
		return this.resistance;
	}

	public int getNutrients() {
		return this.nutrients;
	}

	public int getHydration() {
		return this.hydration;
	}

	public int getWeedEx() {
		return this.weedEx;
	}

	public void plant(final Ic2CropSpecies sp, final int growth, final int gain, final int resistance) {
		this.species = sp;
		this.growth = Mth.clamp(growth, 1, 31);
		this.gain = Mth.clamp(gain, 1, 31);
		this.resistance = Mth.clamp(resistance, 1, 31);
		this.growthPoints = 0;
		this.setChanged();
		syncBlockVisual(1);
	}

	public void clearCrop() {
		this.species = null;
		this.growthPoints = 0;
		this.setChanged();
		syncBlockVisual(0);
	}

	public boolean applyFertilizer() {
		if (this.nutrients >= 100) {
			return false;
		}
		this.nutrients = Math.min(100, this.nutrients + 50);
		this.setChanged();
		return true;
	}

	public boolean applyHydration() {
		if (this.hydration >= 200) {
			return false;
		}
		this.hydration = Math.min(200, this.hydration + 100);
		this.setChanged();
		return true;
	}

	public boolean applyWeedEx() {
		boolean acted = false;
		if (this.species == Ic2CropSpecies.WEED) {
			clearCrop();
			acted = true;
		}
		if (this.weedEx < 100) {
			this.weedEx = Math.min(100, this.weedEx + 50);
			acted = true;
		}
		if (acted) {
			this.setChanged();
		}
		return acted;
	}

	public void tickCrop(final Level level, final BlockPos pos, final BlockState state, final RandomSource random) {
		// Natural soil hydration from wet farmland beneath
		if (this.hydration > 0 && random.nextInt(3) == 0) {
			this.hydration--;
		}
		if (this.nutrients > 0 && random.nextInt(4) == 0) {
			this.nutrients--;
		}

		// Case 1: Crossed crop sticks with no plant -> attempt cross-breeding from orthogonal mature neighbors!
		if (this.species == null) {
			if (state.getValue(Ic2CropBlock.CROSSED)) {
				List<Ic2CropBlockEntity> matureParents = new ArrayList<>(4);
				List<Ic2CropSpecies> parentSpecies = new ArrayList<>(4);
				for (Direction dir : Direction.Plane.HORIZONTAL) {
					BlockPos nbPos = pos.relative(dir);
					BlockState nbState = level.getBlockState(nbPos);
					if (nbState.getBlock() instanceof Ic2CropBlock
						&& nbState.getValue(Ic2CropBlock.STAGE) >= 2
						&& level.getBlockEntity(nbPos) instanceof Ic2CropBlockEntity nbBe
						&& nbBe.species != null
						&& nbBe.species != Ic2CropSpecies.WEED) {
						matureParents.add(nbBe);
						parentSpecies.add(nbBe.species);
					}
				}
				if (matureParents.size() >= 2 && random.nextInt(3) == 0) {
					Ic2CropSpecies child = Ic2CropSpecies.pickCrossbreedResult(parentSpecies, random);
					int avgG = (int) Math.round(matureParents.stream().mapToInt(Ic2CropBlockEntity::getGrowth).average().orElse(1));
					int avgGa = (int) Math.round(matureParents.stream().mapToInt(Ic2CropBlockEntity::getGain).average().orElse(1));
					int avgR = (int) Math.round(matureParents.stream().mapToInt(Ic2CropBlockEntity::getResistance).average().orElse(1));
					int newG = Mth.clamp(avgG + random.nextInt(5) - 1, 1, 31);
					int newGa = Mth.clamp(avgGa + random.nextInt(5) - 1, 1, 31);
					int newR = Mth.clamp(avgR + random.nextInt(5) - 1, 1, 31);
					level.setBlock(pos, state.setValue(Ic2CropBlock.CROSSED, false).setValue(Ic2CropBlock.STAGE, 1), Block.UPDATE_ALL);
					plant(child, newG, newGa, newR);
					return;
				}
				// Small chance of Weed if not protected by Weed-EX
				if (this.weedEx <= 0 && random.nextInt(25) == 0) {
					level.setBlock(pos, state.setValue(Ic2CropBlock.CROSSED, false).setValue(Ic2CropBlock.STAGE, 1), Block.UPDATE_ALL);
					plant(Ic2CropSpecies.WEED, 1, 1, 1);
				} else if (this.weedEx > 0) {
					this.weedEx--;
					this.setChanged();
				}
			}
			return;
		}

		// Case 2: Planted crop -> advance growth!
		int stage = state.getValue(Ic2CropBlock.STAGE);
		if (stage < 3) {
			int boost = 3 + (this.growth / 2) + (this.nutrients > 0 ? 4 : 0) + (this.hydration > 0 ? 3 : 0);
			this.growthPoints += boost;
			int threshold = 10 + this.species.tier() * 4;
			if (this.growthPoints >= threshold) {
				this.growthPoints = 0;
				syncBlockVisual(Math.min(3, stage + 1));
			}
			this.setChanged();
		}
	}

	public ItemStack harvestDrop(final RandomSource random) {
		if (this.species == null) {
			return ItemStack.EMPTY;
		}
		int bonus = (this.gain / 8) + (random.nextInt(31) < this.gain ? 1 : 0);
		return new ItemStack(this.species.dropItem(), Math.max(1, this.species.baseDropCount() + bonus));
	}

	public ItemStack createSeedBag() {
		if (this.species == null || this.species == Ic2CropSpecies.WEED) {
			return ItemStack.EMPTY;
		}
		return CropSeedBagItem.createBag(this.species, this.growth, this.gain, this.resistance, 0);
	}

	private void syncBlockVisual(final int stage) {
		if (this.level != null && !this.level.isClientSide()) {
			BlockState st = this.getBlockState();
			if (st.getBlock() instanceof Ic2CropBlock) {
				this.level.setBlock(this.worldPosition, st.setValue(Ic2CropBlock.STAGE, Mth.clamp(stage, 0, 3)), Block.UPDATE_ALL);
			}
		}
	}

	@Override
	protected void loadAdditional(final ValueInput input) {
		super.loadAdditional(input);
		String spId = input.getStringOr("Species", "");
		this.species = spId.isEmpty() ? null : Ic2CropSpecies.byId(spId);
		this.growth = input.getIntOr("Growth", 1);
		this.gain = input.getIntOr("Gain", 1);
		this.resistance = input.getIntOr("Resistance", 1);
		this.nutrients = input.getIntOr("Nutrients", 0);
		this.hydration = input.getIntOr("Hydration", 0);
		this.weedEx = input.getIntOr("WeedEx", 0);
		this.growthPoints = input.getIntOr("GrowthPoints", 0);
	}

	@Override
	protected void saveAdditional(final ValueOutput output) {
		super.saveAdditional(output);
		output.putString("Species", this.species != null ? this.species.id() : "");
		output.putInt("Growth", this.growth);
		output.putInt("Gain", this.gain);
		output.putInt("Resistance", this.resistance);
		output.putInt("Nutrients", this.nutrients);
		output.putInt("Hydration", this.hydration);
		output.putInt("WeedEx", this.weedEx);
		output.putInt("GrowthPoints", this.growthPoints);
	}
}
