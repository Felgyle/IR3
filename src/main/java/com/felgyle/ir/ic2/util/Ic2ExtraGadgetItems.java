package com.felgyle.ir.ic2.util;

import com.felgyle.ir.ic2.Ic2Blocks;
import com.felgyle.ir.ic2.Ic2Sounds;
import com.felgyle.ir.ic2.energy.EuItemHelper;
import com.felgyle.ir.ic2.energy.EuTier;
import com.felgyle.ir.ic2.energy.IElectricItem;
import com.felgyle.ir.ic2.entity.Ic2BoatEntity;
import com.felgyle.ir.ic2.entity.Ic2Entities;
import com.felgyle.ir.ic2.reactor.Ic2ReactorBlockEntity;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

/**
 * All remaining IC2 Classic tools, gadgets, scanners, boats, and wind rotors:
 * Inflatable Rubber & Lava-Proof Carbon Boats, Dynamite Remote, Reactor Thermometer,
 * Electric Rock Cutter, Mowing Tool, Obscurator, Portable Teleporter, Electric CF Sprayer,
 * Ranged/Quarry/Fluid Scanners, Memory Stick / Copy Tool / Miner Remote / Tube Lense, and 6 Wind Rotors!
 */
public final class Ic2ExtraGadgetItems {
	private Ic2ExtraGadgetItems() {
	}

	/** Places IC2 Inflatable Rubber Boat or Fireproof Carbon Boat on water/lava! */
	public static final class Ic2BoatItem extends Item {
		private final boolean carbon;

		public Ic2BoatItem(final Properties props, final boolean carbon) {
			super(props);
			this.carbon = carbon;
		}

		@Override
		public InteractionResult use(final Level level, final Player player, final InteractionHand hand) {
			ItemStack stack = player.getItemInHand(hand);
			BlockHitResult hit = getPlayerPOVHitResult(level, player, ClipContext.Fluid.ANY);
			if (hit.getType() != HitResult.Type.BLOCK) return InteractionResult.PASS;
			if (level instanceof ServerLevel sl) {
				var type = this.carbon ? Ic2Entities.CARBON_BOAT : Ic2Entities.IC2_RUBBER_BOAT;
				Ic2BoatEntity boat = type.create(sl, EntitySpawnReason.SPAWN_ITEM_USE);
				if (boat != null) {
					boat.setInitialPos(hit.getLocation().x, hit.getLocation().y, hit.getLocation().z);
					boat.setYRot(player.getYRot());
					sl.addFreshEntity(boat);
					if (!player.isCreative()) stack.shrink(1);
					sl.playSound(null, boat.blockPosition(), SoundEvents.BOAT_PADDLE_WATER, SoundSource.NEUTRAL, 0.8F, 1.0F);
				}
			}
			return InteractionResult.SUCCESS;
		}
	}

	/** Dynamite Remote: triggers placed Industrial TNT / Nuke / TNT blocks within 24 blocks! */
	public static final class DynamiteRemoteItem extends Item {
		public DynamiteRemoteItem(final Properties props) {
			super(props);
		}

		@Override
		public InteractionResult use(final Level level, final Player player, final InteractionHand hand) {
			if (level instanceof ServerLevel sl) {
				BlockPos origin = player.blockPosition();
				int triggered = 0;
				for (BlockPos p : BlockPos.betweenClosed(origin.offset(-16, -8, -16), origin.offset(16, 8, 16))) {
					BlockState st = sl.getBlockState(p);
					if (st.is(Ic2Blocks.INDUSTRIAL_TNT) || st.is(Ic2Blocks.NUKE) || st.is(Blocks.TNT)) {
						boolean isNuke = st.is(Ic2Blocks.NUKE);
						sl.removeBlock(p, false);
						sl.explode(player, p.getX() + 0.5, p.getY() + 0.5, p.getZ() + 0.5, isNuke ? 12.0F : 4.5F, Level.ExplosionInteraction.TNT);
						triggered++;
						if (triggered >= 4) break;
					}
				}
				player.sendOverlayMessage(Component.literal(
					triggered > 0 ? ("Remote detonated " + triggered + " explosive(s)!") : "No explosives in 16-block range"
				).withStyle(triggered > 0 ? ChatFormatting.RED : ChatFormatting.GRAY));
				player.getCooldowns().addCooldown(player.getItemInHand(hand), 20);
			}
			return InteractionResult.SUCCESS;
		}
	}

	/** Thermometer: inspects Nuclear Reactor hull heat & output EU/t. */
	public static final class ThermometerItem extends Item {
		public ThermometerItem(final Properties props) {
			super(props);
		}

		@Override
		public InteractionResult useOn(final UseOnContext context) {
			if (context.getLevel() instanceof ServerLevel sl && context.getPlayer() != null) {
				BlockPos pos = context.getClickedPos();
				if (sl.getBlockEntity(pos) instanceof Ic2ReactorBlockEntity r) {
					context.getPlayer().sendOverlayMessage(Component.literal(String.format(
						"Thermometer | Core Heat: %,d / %,d | Output: %d EU/t",
						r.getHullHeat(), r.getMaxHeat(), r.getOutputEuPerTick()
					)).withStyle(r.getHullHeat() > r.getMaxHeat() / 2 ? ChatFormatting.RED : ChatFormatting.GREEN));
					return InteractionResult.SUCCESS;
				}
				float temp = sl.getBiome(pos).value().getBaseTemperature();
				context.getPlayer().sendOverlayMessage(Component.literal(
					String.format("Ambient Temperature: %.1f °C", temp * 25.0F)
				).withStyle(ChatFormatting.YELLOW));
				return InteractionResult.SUCCESS;
			}
			return InteractionResult.SUCCESS;
		}
	}

	/** Electric Rock Cutter: mines stone & ores cleanly with built-in Silk-Touch effect (10,000 EU, LV). */
	public static final class RockCutterItem extends Item implements IElectricItem {
		public RockCutterItem(final Properties props) {
			super(props);
		}

		@Override public int getMaxEu(final ItemStack s) { return 10_000; }
		@Override public EuTier getTier(final ItemStack s) { return EuTier.LV; }
		@Override public int getTransferLimit(final ItemStack s) { return 100; }
		@Override public boolean canProvideEnergy(final ItemStack s) { return false; }
		@Override public boolean isBarVisible(final ItemStack s) { return true; }
		@Override public int getBarWidth(final ItemStack s) { return EuItemHelper.getBarWidth(s); }
		@Override public int getBarColor(final ItemStack s) { return EuItemHelper.getBarColor(s); }

		@Override
		public float getDestroySpeed(final ItemStack stack, final BlockState state) {
			return EuItemHelper.getEu(stack) >= 500 && state.is(BlockTags.MINEABLE_WITH_PICKAXE) ? 10.0F : 1.0F;
		}

		@Override
		public boolean isCorrectToolForDrops(final ItemStack stack, final BlockState state) {
			return EuItemHelper.getEu(stack) >= 500 && state.is(BlockTags.MINEABLE_WITH_PICKAXE);
		}

		@Override
		public boolean mineBlock(final ItemStack stack, final Level level, final BlockState state, final BlockPos pos, final LivingEntity miner) {
			if (level instanceof ServerLevel sl && state.getDestroySpeed(level, pos) > 0 && EuItemHelper.useEu(stack, 500)) {
				// Silk-touch style drop of exact block item!
				ItemStack drop = new ItemStack(state.getBlock().asItem());
				if (!drop.isEmpty()) {
					sl.addFreshEntity(new ItemEntity(sl, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, drop));
				}
			}
			return true;
		}

		@Override
		public void appendHoverText(final ItemStack s, final TooltipContext c, final TooltipDisplay d, final Consumer<Component> out, final TooltipFlag f) {
			out.accept(EuItemHelper.formatEuTooltip(s));
			out.accept(Component.literal("Built-in Silk Touch | 500 EU/block").withStyle(ChatFormatting.AQUA));
		}
	}

	/** Electric Mowing Tool: clears tall grass, ferns, flowers & IC2 weeds in a 5x5 radius! */
	public static final class MowingToolItem extends Item implements IElectricItem {
		public MowingToolItem(final Properties props) {
			super(props);
		}

		@Override public int getMaxEu(final ItemStack s) { return 30_000; }
		@Override public EuTier getTier(final ItemStack s) { return EuTier.LV; }
		@Override public int getTransferLimit(final ItemStack s) { return 128; }
		@Override public boolean canProvideEnergy(final ItemStack s) { return false; }
		@Override public boolean isBarVisible(final ItemStack s) { return true; }
		@Override public int getBarWidth(final ItemStack s) { return EuItemHelper.getBarWidth(s); }
		@Override public int getBarColor(final ItemStack s) { return EuItemHelper.getBarColor(s); }

		@Override
		public InteractionResult useOn(final UseOnContext context) {
			Level level = context.getLevel();
			ItemStack stack = context.getItemInHand();
			Player player = context.getPlayer();
			if (level instanceof ServerLevel sl && player != null) {
				BlockPos c = context.getClickedPos();
				int cleared = 0;
				for (BlockPos p : BlockPos.betweenClosed(c.offset(-2, -1, -2), c.offset(2, 1, 2))) {
					BlockState st = sl.getBlockState(p);
					if ((st.is(BlockTags.REPLACEABLE_BY_TREES) || st.is(BlockTags.FLOWERS)) && !st.isAir()
						&& (player.isCreative() || EuItemHelper.useEu(stack, 50))) {
						sl.destroyBlock(p, true, player);
						cleared++;
					}
				}
				if (cleared > 0) {
					sl.playSound(null, c, Ic2Sounds.CHAINSAW_USE_1, SoundSource.PLAYERS, 0.7F, 1.3F);
					return InteractionResult.SUCCESS;
				}
			}
			return InteractionResult.PASS;
		}

		@Override
		public void appendHoverText(final ItemStack s, final TooltipContext c, final TooltipDisplay d, final Consumer<Component> out, final TooltipFlag f) {
			out.accept(EuItemHelper.formatEuTooltip(s));
			out.accept(Component.literal("Right-click to mow 5x5 foliage").withStyle(ChatFormatting.GRAY));
		}
	}

	/** Obscurator: Shift+RC copies color from any wool/concrete/CF Wall, RC applies it to CF Walls! */
	public static final class ObscuratorItem extends Item implements IElectricItem {
		public ObscuratorItem(final Properties props) {
			super(props);
		}

		@Override public int getMaxEu(final ItemStack s) { return 100_000; }
		@Override public EuTier getTier(final ItemStack s) { return EuTier.MV; }
		@Override public int getTransferLimit(final ItemStack s) { return 250; }
		@Override public boolean canProvideEnergy(final ItemStack s) { return false; }
		@Override public boolean isBarVisible(final ItemStack s) { return true; }
		@Override public int getBarWidth(final ItemStack s) { return EuItemHelper.getBarWidth(s); }
		@Override public int getBarColor(final ItemStack s) { return EuItemHelper.getBarColor(s); }

		@Override
		public InteractionResult useOn(final UseOnContext context) {
			Level level = context.getLevel();
			Player player = context.getPlayer();
			ItemStack stack = context.getItemInHand();
			if (level instanceof ServerLevel sl && player != null) {
				BlockPos pos = context.getClickedPos();
				BlockState st = sl.getBlockState(pos);
				if (player.isShiftKeyDown()) {
					int colIdx = Math.floorMod(st.getMapColor(sl, pos).id, DyeColor.values().length);
					EuItemHelper.setCustomInt(stack, "ic2_obs_col", colIdx);
					player.sendOverlayMessage(Component.literal("Obscurator sampled: " + DyeColor.byId(colIdx).getName()).withStyle(ChatFormatting.AQUA));
					return InteractionResult.SUCCESS;
				}
				if (Ic2Blocks.isCfWallBlock(st.getBlock()) && (player.isCreative() || EuItemHelper.useEu(stack, 200))) {
					DyeColor col = DyeColor.byId(EuItemHelper.getCustomInt(stack, "ic2_obs_col", 0));
					sl.setBlock(pos, Ic2Blocks.coloredCfWall(col).defaultBlockState(), Block.UPDATE_ALL);
					sl.playSound(null, pos, Ic2Sounds.PAINTER, SoundSource.BLOCKS, 0.8F, 1.1F);
					return InteractionResult.SUCCESS;
				}
			}
			return InteractionResult.PASS;
		}

		@Override
		public void appendHoverText(final ItemStack s, final TooltipContext c, final TooltipDisplay d, final Consumer<Component> out, final TooltipFlag f) {
			out.accept(EuItemHelper.formatEuTooltip(s));
			out.accept(Component.literal("Shift+RC sample block | RC camouflage CF Wall").withStyle(ChatFormatting.GRAY));
		}
	}

	/** Portable Teleporter: Shift+RC a Teleporter or Teleporter Hub to link, then Right-Click anywhere to warp! */
	public static final class PortableTeleporterItem extends Item implements IElectricItem {
		public PortableTeleporterItem(final Properties props) {
			super(props);
		}

		@Override public int getMaxEu(final ItemStack s) { return 1_000_000; }
		@Override public EuTier getTier(final ItemStack s) { return EuTier.HV; }
		@Override public int getTransferLimit(final ItemStack s) { return 1000; }
		@Override public boolean canProvideEnergy(final ItemStack s) { return false; }
		@Override public boolean isBarVisible(final ItemStack s) { return true; }
		@Override public int getBarWidth(final ItemStack s) { return EuItemHelper.getBarWidth(s); }
		@Override public int getBarColor(final ItemStack s) { return EuItemHelper.getBarColor(s); }

		@Override
		public InteractionResult useOn(final UseOnContext context) {
			Player p = context.getPlayer();
			if (p != null && p.isShiftKeyDown()) {
				BlockPos pos = context.getClickedPos();
				BlockState st = context.getLevel().getBlockState(pos);
				if (st.is(Ic2Blocks.TELEPORTER) || st.is(Ic2Blocks.TELEPORTER_HUB)) {
					if (!context.getLevel().isClientSide()) {
						CustomData.update(DataComponents.CUSTOM_DATA, context.getItemInHand(), tag -> {
							tag.putInt("Linked", 1);
							tag.putInt("TX", pos.getX());
							tag.putInt("TY", pos.getY() + 1);
							tag.putInt("TZ", pos.getZ());
						});
						p.sendOverlayMessage(Component.literal("Portable Teleporter linked to " + pos.toShortString()).withStyle(ChatFormatting.AQUA));
					}
					return InteractionResult.SUCCESS;
				}
			}
			return super.useOn(context);
		}

		@Override
		public InteractionResult use(final Level level, final Player player, final InteractionHand hand) {
			ItemStack stack = player.getItemInHand(hand);
			if (level instanceof ServerLevel sl) {
				CustomData cd = stack.get(DataComponents.CUSTOM_DATA);
				CompoundTag tag = cd != null ? cd.copyTag() : new CompoundTag();
				if (tag.getIntOr("Linked", 0) == 0) {
					player.sendOverlayMessage(Component.literal("Shift+Right-Click a Teleporter first!").withStyle(ChatFormatting.RED));
					return InteractionResult.FAIL;
				}
				if (player.isCreative() || EuItemHelper.useEu(stack, 5_000)) {
					double tx = tag.getIntOr("TX", 0) + 0.5;
					double ty = tag.getIntOr("TY", 64);
					double tz = tag.getIntOr("TZ", 0) + 0.5;
					player.teleportTo(tx, ty, tz);
					sl.playSound(null, player.blockPosition(), Ic2Sounds.TELEPORT, SoundSource.PLAYERS, 1.0F, 1.0F);
					player.getCooldowns().addCooldown(stack, 40);
					return InteractionResult.SUCCESS;
				}
				player.sendOverlayMessage(Component.literal("Needs 5,000 EU!").withStyle(ChatFormatting.RED));
			}
			return InteractionResult.SUCCESS;
		}

		@Override
		public void appendHoverText(final ItemStack s, final TooltipContext c, final TooltipDisplay d, final Consumer<Component> out, final TooltipFlag f) {
			out.accept(EuItemHelper.formatEuTooltip(s));
			out.accept(Component.literal("5,000 EU/warp | Shift+RC Teleporter to bind").withStyle(ChatFormatting.GRAY));
		}
	}

	/** Electric CF Sprayer: sprays a 3x3 cross of Construction Foam powered by EU! */
	public static final class ElectricCfSprayerItem extends Item implements IElectricItem {
		public ElectricCfSprayerItem(final Properties props) {
			super(props);
		}

		@Override public int getMaxEu(final ItemStack s) { return 60_000; }
		@Override public EuTier getTier(final ItemStack s) { return EuTier.MV; }
		@Override public int getTransferLimit(final ItemStack s) { return 256; }
		@Override public boolean canProvideEnergy(final ItemStack s) { return false; }
		@Override public boolean isBarVisible(final ItemStack s) { return true; }
		@Override public int getBarWidth(final ItemStack s) { return EuItemHelper.getBarWidth(s); }
		@Override public int getBarColor(final ItemStack s) { return EuItemHelper.getBarColor(s); }

		@Override
		public InteractionResult useOn(final UseOnContext context) {
			Level level = context.getLevel();
			Player player = context.getPlayer();
			ItemStack stack = context.getItemInHand();
			if (level instanceof ServerLevel sl && player != null) {
				BlockPos center = context.getClickedPos().relative(context.getClickedFace());
				int placed = 0;
				for (BlockPos p : List.of(center, center.north(), center.south(), center.east(), center.west())) {
					if (sl.getBlockState(p).canBeReplaced() && (player.isCreative() || EuItemHelper.useEu(stack, 150))) {
						sl.setBlock(p, Ic2Blocks.CONSTRUCTION_FOAM.defaultBlockState(), Block.UPDATE_ALL);
						placed++;
					}
				}
				if (placed > 0) {
					sl.playSound(null, center, SoundEvents.SLIME_BLOCK_PLACE, SoundSource.BLOCKS, 0.8F, 1.1F);
					return InteractionResult.SUCCESS;
				}
			}
			return InteractionResult.PASS;
		}

		@Override
		public void appendHoverText(final ItemStack s, final TooltipContext c, final TooltipDisplay d, final Consumer<Component> out, final TooltipFlag f) {
			out.accept(EuItemHelper.formatEuTooltip(s));
			out.accept(Component.literal("Sprays 5-block Construction Foam patches").withStyle(ChatFormatting.GRAY));
		}
	}

	/** Advanced Scanners (OD/OV Ranged, Quarry, Filtered, Fluid): scans underground ores or fluid pockets! */
	public static final class AdvancedScannerItem extends Item implements IElectricItem {
		private final int radius;
		private final int maxEu;
		private final EuTier tier;
		private final boolean fluidMode;

		public AdvancedScannerItem(final Properties props, final int radius, final int maxEu, final EuTier tier, final boolean fluidMode) {
			super(props);
			this.radius = radius;
			this.maxEu = maxEu;
			this.tier = tier;
			this.fluidMode = fluidMode;
		}

		@Override public int getMaxEu(final ItemStack s) { return this.maxEu; }
		@Override public EuTier getTier(final ItemStack s) { return this.tier; }
		@Override public int getTransferLimit(final ItemStack s) { return this.tier.maxPacket(); }
		@Override public boolean canProvideEnergy(final ItemStack s) { return false; }
		@Override public boolean isBarVisible(final ItemStack s) { return true; }
		@Override public int getBarWidth(final ItemStack s) { return EuItemHelper.getBarWidth(s); }
		@Override public int getBarColor(final ItemStack s) { return EuItemHelper.getBarColor(s); }

		@Override
		public InteractionResult use(final Level level, final Player player, final InteractionHand hand) {
			ItemStack stack = player.getItemInHand(hand);
			if (level instanceof ServerLevel sl) {
				int cost = 100 * this.radius;
				if (!player.isCreative() && !EuItemHelper.useEu(stack, cost)) {
					player.sendOverlayMessage(Component.literal("Scanner needs " + cost + " EU!").withStyle(ChatFormatting.RED));
					return InteractionResult.FAIL;
				}
				BlockPos origin = player.blockPosition();
				int hits = 0;
				int minY = Math.max(sl.getMinY(), origin.getY() - 64);
				for (int dx = -this.radius; dx <= this.radius; dx++) {
					for (int dz = -this.radius; dz <= this.radius; dz++) {
						for (int y = origin.getY(); y >= minY; y--) {
							BlockState st = sl.getBlockState(new BlockPos(origin.getX() + dx, y, origin.getZ() + dz));
							if (this.fluidMode) {
								if (!st.getFluidState().isEmpty()) hits++;
							} else {
								String id = st.getBlock().getDescriptionId();
								if (id.contains("ore")) hits++;
							}
						}
					}
				}
				sl.playSound(null, origin, Ic2Sounds.SCANNER, SoundSource.PLAYERS, 0.9F, 1.0F);
				player.sendOverlayMessage(Component.literal(String.format(
					"%s Scan (r=%d): Found %,d %s blocks below",
					this.fluidMode ? "Fluid" : "Ore", this.radius, hits, this.fluidMode ? "fluid" : "ore"
				)).withStyle(ChatFormatting.AQUA));
				player.getCooldowns().addCooldown(stack, 25);
			}
			return InteractionResult.SUCCESS;
		}

		@Override
		public void appendHoverText(final ItemStack s, final TooltipContext c, final TooltipDisplay d, final Consumer<Component> out, final TooltipFlag f) {
			out.accept(EuItemHelper.formatEuTooltip(s));
			out.accept(Component.literal("Radius: " + this.radius + " | " + (this.fluidMode ? "Fluid Scanner" : "Ore Scanner")).withStyle(ChatFormatting.GRAY));
		}
	}

	/** Wind Turbine Rotors (Wooden, Wool, Iron, Carbon, Mixed Alloy, Iridium) with tooltip power multiplier. */
	public static final class WindRotorItem extends Item {
		private final float efficiency;

		public WindRotorItem(final Properties props, final float efficiency) {
			super(props);
			this.efficiency = efficiency;
		}

		public float getEfficiency() {
			return this.efficiency;
		}

		@Override
		public void appendHoverText(final ItemStack s, final TooltipContext c, final TooltipDisplay d, final Consumer<Component> out, final TooltipFlag f) {
			out.accept(Component.literal(String.format("Wind Efficiency: %.0f%%", this.efficiency * 100.0F)).withStyle(ChatFormatting.AQUA));
		}
	}
}
