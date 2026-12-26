package com.felgyle.ir.ic2.item;

import com.felgyle.ir.ic2.Ic2Sounds;
import com.felgyle.ir.ic2.energy.EuItemHelper;
import com.felgyle.ir.ic2.energy.EuTier;
import com.felgyle.ir.ic2.energy.IElectricItem;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Classic IC2 Electric Drills (Mining Drill, Diamond Drill, Iridium Drill):
 * - Mines both pickaxe AND shovel blocks using EU instead of durability.
 * - Right-click places a Torch from player inventory (authentic IC2 convenience!).
 * - Iridium Drill switches between Fortune III and Silk Touch with the IC2 Mode Switch key ({@code M}).
 */
public class MiningDrillItem extends Item implements IElectricItem, IModeSwitchable {
	public enum DrillTier {
		MINING(30_000, EuTier.LV, 100, 50, 8.0F, 2, false),
		DIAMOND(30_000, EuTier.LV, 100, 80, 16.0F, 3, false),
		IRIDIUM(300_000, EuTier.HV, 1000, 800, 24.0F, 4, true);

		final int maxEu;
		final EuTier tier;
		final int transfer;
		final int costPerBlock;
		final float speed;
		final int harvestLevel; // 2=Iron, 3=Diamond, 4=Netherite
		final boolean supportsEnchantMode;

		DrillTier(
			final int maxEu,
			final EuTier tier,
			final int transfer,
			final int costPerBlock,
			final float speed,
			final int harvestLevel,
			final boolean supportsEnchantMode
		) {
			this.maxEu = maxEu;
			this.tier = tier;
			this.transfer = transfer;
			this.costPerBlock = costPerBlock;
			this.speed = speed;
			this.harvestLevel = harvestLevel;
			this.supportsEnchantMode = supportsEnchantMode;
		}
	}

	private static final String TAG_SILK_MODE = "ic2_drill_silk";
	private final DrillTier drillTier;

	public MiningDrillItem(final Properties properties, final DrillTier drillTier) {
		super(properties);
		this.drillTier = drillTier;
	}

	public DrillTier getDrillTier() {
		return this.drillTier;
	}

	@Override
	public int getMaxEu(final ItemStack stack) {
		return this.drillTier.maxEu;
	}

	@Override
	public EuTier getTier(final ItemStack stack) {
		return this.drillTier.tier;
	}

	@Override
	public int getTransferLimit(final ItemStack stack) {
		return this.drillTier.transfer;
	}

	@Override
	public boolean canProvideEnergy(final ItemStack stack) {
		return false;
	}

	@Override
	public boolean isBarVisible(final ItemStack stack) {
		return true;
	}

	@Override
	public int getBarWidth(final ItemStack stack) {
		return EuItemHelper.getBarWidth(stack);
	}

	@Override
	public int getBarColor(final ItemStack stack) {
		return EuItemHelper.getBarColor(stack);
	}

	@Override
	public float getDestroySpeed(final ItemStack stack, final BlockState state) {
		if (EuItemHelper.getEu(stack) < this.drillTier.costPerBlock) {
			return 1.0F;
		}
		if (state.is(BlockTags.MINEABLE_WITH_PICKAXE) || state.is(BlockTags.MINEABLE_WITH_SHOVEL)) {
			return this.drillTier.speed;
		}
		return 1.0F;
	}

	@Override
	public boolean isCorrectToolForDrops(final ItemStack stack, final BlockState state) {
		if (EuItemHelper.getEu(stack) < this.drillTier.costPerBlock) {
			return false;
		}
		if (!state.is(BlockTags.MINEABLE_WITH_PICKAXE) && !state.is(BlockTags.MINEABLE_WITH_SHOVEL)) {
			return false;
		}
		if (this.drillTier.harvestLevel < 3 && state.is(BlockTags.NEEDS_DIAMOND_TOOL)) {
			return false;
		}
		return true;
	}

	@Override
	public boolean mineBlock(
		final ItemStack stack,
		final Level level,
		final BlockState state,
		final BlockPos pos,
		final LivingEntity miner
	) {
		if (!level.isClientSide() && state.getDestroySpeed(level, pos) != 0.0F) {
			boolean creative = miner instanceof Player p && p.getAbilities().instabuild;
			if (!creative) {
				EuItemHelper.useEu(stack, this.drillTier.costPerBlock);
			}
			boolean soft = state.is(BlockTags.MINEABLE_WITH_SHOVEL);
			level.playSound(
				null,
				pos,
				soft ? Ic2Sounds.DRILL_SOFT : Ic2Sounds.DRILL_HARD,
				SoundSource.PLAYERS,
				0.55F,
				0.95F + level.getRandom().nextFloat() * 0.1F
			);
		}
		return true;
	}

	@Override
	public void switchMode(final ServerPlayer player, final ItemStack stack) {
		if (!this.drillTier.supportsEnchantMode) {
			return;
		}
		boolean silk = !EuItemHelper.getCustomBool(stack, TAG_SILK_MODE);
		EuItemHelper.setCustomBool(stack, TAG_SILK_MODE, silk);
		applyIridiumModeEnchantment((ServerLevel) player.level(), stack, silk);
		player.sendOverlayMessage(Component.translatable(
			silk ? "message.ir.ic2.drill_mode_silk" : "message.ir.ic2.drill_mode_fortune"
		).withStyle(silk ? ChatFormatting.LIGHT_PURPLE : ChatFormatting.AQUA));
	}

	public static void applyIridiumModeEnchantment(final ServerLevel level, final ItemStack stack, final boolean silk) {
		var lookup = level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT);
		Holder<Enchantment> fortune = lookup.getOrThrow(Enchantments.FORTUNE);
		Holder<Enchantment> silkTouch = lookup.getOrThrow(Enchantments.SILK_TOUCH);
		ItemEnchantments existing = stack.getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY);
		ItemEnchantments.Mutable mutable = new ItemEnchantments.Mutable(existing);
		if (silk) {
			mutable.set(fortune, 0);
			mutable.set(silkTouch, 1);
		} else {
			mutable.set(silkTouch, 0);
			mutable.set(fortune, 3);
		}
		stack.set(DataComponents.ENCHANTMENTS, mutable.toImmutable());
	}

	@Override
	public void inventoryTick(
		final ItemStack stack,
		final ServerLevel level,
		final net.minecraft.world.entity.Entity entity,
		final net.minecraft.world.entity.EquipmentSlot slot
	) {
		if (this.drillTier.supportsEnchantMode) {
			ItemEnchantments ench = stack.getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY);
			if (ench.isEmpty()) {
				applyIridiumModeEnchantment(level, stack, EuItemHelper.getCustomBool(stack, TAG_SILK_MODE));
			}
		}
	}

	@Override
	public InteractionResult useOn(final UseOnContext context) {
		Player player = context.getPlayer();
		if (player == null) {
			return InteractionResult.PASS;
		}
		// Classic IC2 Drill convenience: right-click places a Torch from player's inventory!
		int torchSlot = -1;
		for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
			ItemStack candidate = player.getInventory().getItem(i);
			if (candidate.is(Items.TORCH)) {
				torchSlot = i;
				break;
			}
		}
		if (torchSlot < 0) {
			return InteractionResult.PASS;
		}
		ItemStack torchStack = player.getInventory().getItem(torchSlot);
		if (!(torchStack.getItem() instanceof BlockItem torchBlockItem)) {
			return InteractionResult.PASS;
		}
		BlockPlaceContext placeContext = new BlockPlaceContext(
			context.getLevel(),
			player,
			InteractionHand.OFF_HAND,
			torchStack,
			new net.minecraft.world.phys.BlockHitResult(
				context.getClickLocation(),
				context.getClickedFace(),
				context.getClickedPos(),
				context.isInside()
			)
		);
		InteractionResult placed = torchBlockItem.place(placeContext);
		if (placed.consumesAction()) {
			return placed;
		}
		return InteractionResult.PASS;
	}

	@Override
	public void appendHoverText(
		final ItemStack stack,
		final TooltipContext context,
		final TooltipDisplay tooltipDisplay,
		final Consumer<Component> tooltipAdder,
		final TooltipFlag flag
	) {
		tooltipAdder.accept(EuItemHelper.formatEuTooltip(stack));
		if (this.drillTier.supportsEnchantMode) {
			boolean silk = EuItemHelper.getCustomBool(stack, TAG_SILK_MODE);
			tooltipAdder.accept(Component.translatable(
				silk ? "message.ir.ic2.drill_mode_silk" : "message.ir.ic2.drill_mode_fortune"
			).withStyle(ChatFormatting.GRAY));
		}
	}
}
