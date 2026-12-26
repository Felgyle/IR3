package com.felgyle.ir.ic2.armor;

import com.felgyle.ir.ic2.Ic2Items;
import com.felgyle.ir.ic2.Ic2Sounds;
import com.felgyle.ir.ic2.effect.Ic2MobEffects;
import com.felgyle.ir.ic2.energy.EuItemHelper;
import com.felgyle.ir.ic2.energy.IElectricItem;
import com.felgyle.ir.ic2.item.BatteryItem;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/**
 * Authoritative server-side engine for all IC2 Classic Stage 2 wearable mechanics:
 * - Fuel Jetpack, Electric Jetpack, and Quantum Jetplate flight + Hover Mode + particles + sounds
 * - BatPack, LapPack, Quantum Pack, and Quantum Jetplate inventory tool charging
 * - Solar Helmet & Advanced Solar Helmet sunlight charging
 * - Static Boots kinetic EU generation while walking
 * - Hazmat full-set immunity (fire, lava, poison, wither, underwater breathing)
 * - Nightvision Goggles, Nano Helmet & Quantum Helmet Night Vision toggle
 * - NanoSuit (90% EU absorption) & QuantumSuit (100% EU absorption, auto-feed, sprint speed, super jump, fall immunity)
 * - Rubber Boots 85% fall reduction & bare-wire cable shock insulation
 */
public final class Ic2ArmorHandler {
	public record PlayerInput(boolean jumpHeld, boolean boostHeld, boolean forwardHeld) {
		public static final PlayerInput NONE = new PlayerInput(false, false, false);
	}

	private static final DustParticleOptions ELECTRIC_EXHAUST = new DustParticleOptions(0x55EEFF, 0.9F);
	private static final Map<UUID, PlayerInput> INPUTS = new ConcurrentHashMap<>();
	private static final Map<UUID, Double> STATIC_WALK_DIST = new ConcurrentHashMap<>();
	private static final Map<UUID, Vec3> LAST_POS = new ConcurrentHashMap<>();
	private static final Map<UUID, Integer> JETPACK_SOUND_COOLDOWN = new ConcurrentHashMap<>();

	private Ic2ArmorHandler() {
	}

	public static void initialize() {
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			for (ServerPlayer player : server.getPlayerList().getPlayers()) {
				tickPlayer(player);
			}
		});
		ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
			UUID id = handler.player.getUUID();
			INPUTS.remove(id);
			STATIC_WALK_DIST.remove(id);
			LAST_POS.remove(id);
			JETPACK_SOUND_COOLDOWN.remove(id);
		});
	}

	public static void clearAll() {
		INPUTS.clear();
		STATIC_WALK_DIST.clear();
		LAST_POS.clear();
		JETPACK_SOUND_COOLDOWN.clear();
	}

	public static void updateInput(final UUID playerId, final boolean jump, final boolean boost, final boolean forward) {
		INPUTS.put(playerId, new PlayerInput(jump, boost, forward));
	}

	public static PlayerInput getInput(final UUID playerId) {
		return INPUTS.getOrDefault(playerId, PlayerInput.NONE);
	}

	public static boolean hasFullHazmat(final LivingEntity entity) {
		return entity.getItemBySlot(EquipmentSlot.HEAD).is(Ic2Items.SCUBA_HELMET)
			&& entity.getItemBySlot(EquipmentSlot.CHEST).is(Ic2Items.HAZMAT_SUIT)
			&& entity.getItemBySlot(EquipmentSlot.LEGS).is(Ic2Items.HAZMAT_LEGGINGS)
			&& entity.getItemBySlot(EquipmentSlot.FEET).is(Ic2Items.RUBBER_BOOTS);
	}

	private static boolean isRadioactiveItem(final ItemStack stack) {
		return !stack.isEmpty() && (
			stack.is(Ic2Items.RAW_URANIUM)
			|| stack.is(Ic2Items.URANIUM_INGOT)
			|| stack.is(Ic2Items.URANIUM_CELL)
			|| stack.is(Ic2Items.DUAL_URANIUM_CELL)
			|| stack.is(Ic2Items.QUAD_URANIUM_CELL)
			|| stack.is(Ic2Items.URANIUM_ROD_NETHER_STAR)
			|| stack.is(Ic2Items.QUAD_URANIUM_ROD_NETHER_STAR)
			|| stack.is(Ic2Items.URANIUM_ROD_ISOTOPIC)
			|| stack.is(Ic2Items.URANIUM_ROD_RE_ENRICHED)
			|| stack.is(Ic2Items.DUAL_URANIUM_ROD_REDSTONE)
			|| stack.is(Ic2Items.URANIUM_DUST)
			|| stack.is(Ic2Items.ENRICHED_URANIUM_INGOT)
			|| stack.is(Ic2Items.NUCLEAR_WASTE)
		);
	}

	public static boolean isCableInsulated(final LivingEntity entity) {
		if (entity.getItemBySlot(EquipmentSlot.FEET).is(Ic2Items.RUBBER_BOOTS) || hasFullHazmat(entity)) {
			return true;
		}
		ItemStack chest = entity.getItemBySlot(EquipmentSlot.CHEST);
		if (chest.getItem() instanceof Ic2ElectricArmorItem armor
			&& (armor.getKind().isNano() || armor.getKind().isQuantum())
			&& EuItemHelper.getEu(chest) >= 1000) {
			return true;
		}
		return false;
	}

	public static void tickPlayer(final ServerPlayer player) {
		if (player.isSpectator() || !player.isAlive()) {
			return;
		}
		ServerLevel level = (ServerLevel) player.level();
		PlayerInput input = getInput(player.getUUID());
		boolean creative = player.getAbilities().instabuild;

		ItemStack head = player.getItemBySlot(EquipmentSlot.HEAD);
		ItemStack chest = player.getItemBySlot(EquipmentSlot.CHEST);
		ItemStack legs = player.getItemBySlot(EquipmentSlot.LEGS);
		ItemStack feet = player.getItemBySlot(EquipmentSlot.FEET);

		// 0. Authentic IC2 Radiation exposure when carrying unshielded Uranium without full Hazmat Suit
		if (!creative && level.getGameTime() % 80 == 0 && !hasFullHazmat(player)) {
			ItemStack main = player.getMainHandItem();
			ItemStack off = player.getOffhandItem();
			boolean radioactive = isRadioactiveItem(main) || isRadioactiveItem(off);
			if (radioactive) {
				player.addEffect(new MobEffectInstance(Ic2MobEffects.RADIATION, 120, 0, false, true, true));
			}
		}

		// 1. Solar Helmet / Advanced Solar Helmet sunlight EU charging
		if (head.is(Ic2Items.SOLAR_HELMET) || head.is(Ic2Items.ADVANCED_SOLAR_HELMET)) {
			BlockPos eyeBlock = BlockPos.containing(player.getX(), player.getEyeY() + 0.2, player.getZ());
			boolean sun = level.dimensionType().hasSkyLight()
				&& !level.isDarkOutside()
				&& !level.isRaining()
				&& level.canSeeSky(eyeBlock);
			if (sun) {
				int eu = head.is(Ic2Items.ADVANCED_SOLAR_HELMET) ? 8 : 1;
				int tier = head.is(Ic2Items.ADVANCED_SOLAR_HELMET) ? 4 : 3;
				if (!chest.isEmpty() && chest.getItem() instanceof IElectricItem) {
					eu -= EuItemHelper.charge(chest, eu, tier, true);
				}
				if (eu > 0 && head.is(Ic2Items.ADVANCED_SOLAR_HELMET)) {
					chargePlayerTools(player, eu, tier, chest);
				}
			}
		}

		// 2. Static Boots kinetic EU generation while walking on ground
		if (feet.is(Ic2Items.STATIC_BOOTS)) {
			Vec3 now = player.position();
			Vec3 prev = LAST_POS.put(player.getUUID(), now);
			if (prev != null && player.onGround() && !player.isPassenger()) {
				double dx = now.x - prev.x;
				double dz = now.z - prev.z;
				double moved = Math.sqrt(dx * dx + dz * dz);
				if (moved > 0.01 && moved < 2.0) {
					double total = STATIC_WALK_DIST.getOrDefault(player.getUUID(), 0.0) + moved;
					int generated = (int) (total / 5.0);
					if (generated > 0) {
						total -= generated * 5.0;
						int rem = generated;
						if (!legs.isEmpty() && legs.getItem() instanceof IElectricItem) {
							rem -= EuItemHelper.charge(legs, rem, 4, true);
						}
						if (rem > 0 && !chest.isEmpty() && chest.getItem() instanceof IElectricItem) {
							EuItemHelper.charge(chest, rem, 4, true);
						}
					}
					STATIC_WALK_DIST.put(player.getUUID(), total);
				}
			}
		} else {
			LAST_POS.remove(player.getUUID());
		}

		// 3. Power Packs & Quantum Jetplate continuous inventory tool charging
		if (chest.getItem() instanceof Ic2ElectricArmorItem packArmor && packArmor.getKind().providesInventoryCharge()) {
			int stored = EuItemHelper.getEu(chest);
			if (stored > 0) {
				int budget = Math.min(stored, packArmor.getKind().chargeRatePerTick());
				int spent = chargePlayerTools(player, budget, packArmor.getKind().tier.level(), chest);
				if (spent > 0 && !creative) {
					EuItemHelper.useEu(chest, spent);
				}
			}
		}

		// 4. Jetpacks & Quantum Jetplate Flight + Hover Physics
		tickJetpackFlight(player, level, chest, input, creative);

		// 5. Hazmat Suit & Scuba Helmet
		if (head.is(Ic2Items.SCUBA_HELMET) && player.getAirSupply() < player.getMaxAirSupply() - 20) {
			player.setAirSupply(player.getMaxAirSupply());
		}
		if (hasFullHazmat(player)) {
			if (player.isOnFire()) {
				player.clearFire();
			}
			player.removeEffect(MobEffects.POISON);
			player.removeEffect(MobEffects.WITHER);
		}

		// 6. Night Vision (Nightvision Goggles, Nano Helmet, Quantum Helmet)
		if (head.getItem() instanceof Ic2ElectricArmorItem headArmor && headArmor.getKind().hasNightVision()) {
			if (Ic2ElectricArmorItem.isNightVisionEnabled(head)) {
				if (creative || EuItemHelper.useEu(head, 1)) {
					player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 260, 0, true, false, false));
				} else {
					Ic2ElectricArmorItem.setNightVisionEnabled(head, false);
					player.removeEffect(MobEffects.NIGHT_VISION);
				}
			}
		}

		// 7. Quantum Helmet superpowers (Infinite breath, Cure Poison/Wither, Auto-Feed)
		if (head.getItem() instanceof Ic2ElectricArmorItem headArmor && headArmor.getKind() == Ic2ElectricArmorItem.Kind.QUANTUM_HELMET) {
			if (player.getAirSupply() < player.getMaxAirSupply() - 20 && (creative || EuItemHelper.useEu(head, 100))) {
				player.setAirSupply(player.getMaxAirSupply());
			}
			if (player.hasEffect(MobEffects.POISON) && (creative || EuItemHelper.useEu(head, 10_000))) {
				player.removeEffect(MobEffects.POISON);
			}
			if (player.hasEffect(MobEffects.WITHER) && (creative || EuItemHelper.useEu(head, 10_000))) {
				player.removeEffect(MobEffects.WITHER);
			}
			if (player.getFoodData().getFoodLevel() < 18 && (creative || EuItemHelper.useEu(head, 1_000))) {
				player.getFoodData().eat(2, 0.6F);
			}
		}

		// 8. Quantum Chestplate / Jetplate fire extinguishing
		if (chest.getItem() instanceof Ic2ElectricArmorItem chestArmor
			&& (chestArmor.getKind() == Ic2ElectricArmorItem.Kind.QUANTUM_BODYARMOR
				|| chestArmor.getKind() == Ic2ElectricArmorItem.Kind.QUANTUM_JETPLATE)) {
			if (player.isOnFire() && (creative || EuItemHelper.getEu(chest) >= 1000)) {
				player.clearFire();
			}
		}

		// 9. Quantum Leggings Sprint / Boost Super-Speed
		if (legs.getItem() instanceof Ic2ElectricArmorItem legArmor && legArmor.getKind() == Ic2ElectricArmorItem.Kind.QUANTUM_LEGGINGS) {
			if ((input.boostHeld() || player.isSprinting()) && (creative || EuItemHelper.useEu(legs, 100))) {
				player.addEffect(new MobEffectInstance(MobEffects.SPEED, 12, 2, true, false, false));
			}
		}

		// 10. Quantum Boots Super-Jump on Boost key
		if (feet.getItem() instanceof Ic2ElectricArmorItem feetArmor && feetArmor.getKind() == Ic2ElectricArmorItem.Kind.QUANTUM_BOOTS) {
			if (input.boostHeld() && (creative || EuItemHelper.useEu(feet, 100))) {
				player.addEffect(new MobEffectInstance(MobEffects.JUMP_BOOST, 12, 3, true, false, false));
			}
		}

		// 11. Nuclear Jetpack & Compacted Nuclear Jetpack passive nuclear EU recharge!
		if (chest.getItem() instanceof Ic2ElectricArmorItem jArm) {
			if (jArm.getKind() == Ic2ElectricArmorItem.Kind.NUCLEAR_JETPACK) {
				EuItemHelper.charge(chest, 25, 4, true);
			} else if (jArm.getKind() == Ic2ElectricArmorItem.Kind.COMPACTED_NUCLEAR_JETPACK) {
				EuItemHelper.charge(chest, 40, 4, true);
			}
		}

		// 12. Stage 8 Removable Armor Modules live execution across all 4 worn armor slots!
		tickInstalledModules(player, level, new ItemStack[]{head, chest, legs, feet}, input, creative);
	}

	private static final net.minecraft.resources.Identifier STEP_ASSIST_MOD_ID = com.felgyle.ir.IndustrialReNew.id("ic2_step_assist");

	private static void tickInstalledModules(
		final ServerPlayer player,
		final ServerLevel level,
		final ItemStack[] worn,
		final PlayerInput input,
		final boolean creative
	) {
		boolean stepAssist = false;
		for (ItemStack piece : worn) {
			if (piece.isEmpty() || !(piece.getItem() instanceof Ic2ElectricArmorItem)) continue;
			var mods = Ic2ArmorModuleItem.getInstalledModules(piece);
			if (mods.isEmpty()) continue;
			for (Ic2ArmorModuleItem.ModuleType mod : mods) {
				switch (mod) {
					case AIR_REFILL -> {
						if (player.getAirSupply() < player.getMaxAirSupply() - 10 && (creative || EuItemHelper.useEu(piece, 50))) {
							player.setAirSupply(player.getMaxAirSupply());
						}
					}
					case AUTO_FEED, FOOD_STORAGE -> {
						if (player.getFoodData().getFoodLevel() < 18 && (creative || EuItemHelper.useEu(piece, 400))) {
							player.getFoodData().eat(2, 0.5F);
						}
					}
					case CHARGER -> {
						int avail = EuItemHelper.getEu(piece);
						if (avail > 0) {
							int spent = chargePlayerTools(player, Math.min(avail, 256), 4, piece);
							if (spent > 0 && !creative) EuItemHelper.useEu(piece, spent);
						}
					}
					case ENERGY_HUD -> {
						if (level.getGameTime() % 40 == 0) {
							player.sendOverlayMessage(net.minecraft.network.chat.Component.literal(
								String.format("Armor EU: %,d / %,d", EuItemHelper.getEu(piece), ((IElectricItem) piece.getItem()).getMaxEu(piece))
							));
						}
					}
					case EXTINGUISH, LAVA_PROTECTION -> {
						if (player.isOnFire() && (creative || EuItemHelper.useEu(piece, 200))) {
							player.clearFire();
						}
					}
					case GOLDEN -> {
						if (level.getGameTime() % 60 == 0) {
							player.addEffect(new MobEffectInstance(MobEffects.LUCK, 80, 0, true, false, false));
						}
					}
					case JUMP_BOOST -> {
						if ((input.boostHeld() || player.isSprinting()) && (creative || EuItemHelper.useEu(piece, 40))) {
							player.addEffect(new MobEffectInstance(MobEffects.JUMP_BOOST, 20, 1, true, false, false));
						}
					}
					case LIGHT -> {
						if (creative || EuItemHelper.useEu(piece, 1)) {
							player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 240, 0, true, false, false));
						}
					}
					case PARACHUTE -> {
						if (!player.onGround() && player.fallDistance > 3.0F && player.getDeltaMovement().y < -0.2D
							&& (creative || EuItemHelper.useEu(piece, 20))) {
							player.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 30, 0, true, false, false));
						}
					}
					case POTION_PROTECTION -> {
						if (player.hasEffect(MobEffects.POISON)) { player.removeEffect(MobEffects.POISON); EuItemHelper.useEu(piece, 500); }
						if (player.hasEffect(MobEffects.WITHER)) { player.removeEffect(MobEffects.WITHER); EuItemHelper.useEu(piece, 500); }
						if (player.hasEffect(MobEffects.BLINDNESS)) { player.removeEffect(MobEffects.BLINDNESS); EuItemHelper.useEu(piece, 200); }
						if (player.hasEffect(MobEffects.MINING_FATIGUE)) { player.removeEffect(MobEffects.MINING_FATIGUE); EuItemHelper.useEu(piece, 200); }
					}
					case SONAR -> {
						if (level.getGameTime() % 40 == 0 && (creative || EuItemHelper.useEu(piece, 200))) {
							net.minecraft.world.phys.AABB box = player.getBoundingBox().inflate(16.0D);
							for (LivingEntity mob : level.getEntitiesOfClass(LivingEntity.class, box, e -> e != player && e.isAlive())) {
								mob.addEffect(new MobEffectInstance(MobEffects.GLOWING, 50, 0, true, false, false));
							}
						}
					}
					case SPEED -> {
						if (player.isSprinting() && (creative || EuItemHelper.useEu(piece, 40))) {
							player.addEffect(new MobEffectInstance(MobEffects.SPEED, 20, 1, true, false, false));
						}
					}
					case STEP_ASSIST -> {
						if (creative || EuItemHelper.getEu(piece) >= 10) {
							stepAssist = true;
						}
					}
					case WATER_WALKER -> {
						if (player.isInWater() && (creative || EuItemHelper.useEu(piece, 20))) {
							player.addEffect(new MobEffectInstance(MobEffects.DOLPHINS_GRACE, 30, 0, true, false, false));
						}
					}
					default -> {
					}
				}
			}
		}

		var stepAttr = player.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.STEP_HEIGHT);
		if (stepAttr != null) {
			boolean has = stepAttr.hasModifier(STEP_ASSIST_MOD_ID);
			if (stepAssist && !has) {
				stepAttr.addTransientModifier(new net.minecraft.world.entity.ai.attributes.AttributeModifier(
					STEP_ASSIST_MOD_ID, 0.5D, net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADD_VALUE
				));
			} else if (!stepAssist && has) {
				stepAttr.removeModifier(STEP_ASSIST_MOD_ID);
			}
		}
	}

	private static void tickJetpackFlight(
		final ServerPlayer player,
		final ServerLevel level,
		final ItemStack chest,
		final PlayerInput input,
		final boolean creative
	) {
		if (player.getAbilities().flying || player.isPassenger()) {
			return;
		}
		boolean isFuelJetpack = chest.getItem() instanceof FuelJetpackItem;
		boolean isElectricJetpack = chest.getItem() instanceof Ic2ElectricArmorItem arm && arm.getKind().hasJetpack();
		if (!isFuelJetpack && !isElectricJetpack) {
			return;
		}
		boolean isQuantumJet = isElectricJetpack
			&& ((Ic2ElectricArmorItem) chest.getItem()).getKind() == Ic2ElectricArmorItem.Kind.QUANTUM_JETPLATE;

		boolean hover = Ic2ElectricArmorItem.isHoverMode(chest);
		boolean thrusting = input.jumpHeld();
		boolean hovering = hover && !player.onGround() && !thrusting;
		if (!thrusting && !hovering) {
			return;
		}

		// Consume fuel / EU
		boolean powered;
		if (creative) {
			powered = true;
		} else if (isFuelJetpack) {
			powered = FuelJetpackItem.useFuel(chest, thrusting ? 8 : 4);
		} else {
			int cost = isQuantumJet ? (thrusting ? 60 : 25) : (thrusting ? 8 : 4);
			powered = EuItemHelper.useEu(chest, cost);
		}
		if (!powered) {
			return;
		}

		Vec3 vel = player.getDeltaMovement();
		double maxRise = isQuantumJet ? 0.68D : 0.48D;
		double thrustAccel = isQuantumJet ? 0.165D : 0.135D;
		double newVy;
		if (thrusting) {
			if (hover) {
				newVy = Math.min(vel.y + thrustAccel * 0.65D, maxRise * 0.55D);
			} else {
				newVy = Math.min(vel.y + thrustAccel, maxRise);
			}
		} else {
			// Gentle Hover Mode descent
			newVy = Math.max(vel.y, -0.075D);
		}

		double newVx = vel.x;
		double newVz = vel.z;
		if ((input.forwardHeld() || input.boostHeld()) && (thrusting || hovering)) {
			Vec3 look = player.getLookAngle();
			Vec3 horiz = new Vec3(look.x, 0.0D, look.z);
			if (horiz.lengthSqr() > 1.0E-4) {
				horiz = horiz.normalize();
				double horizPush = (isQuantumJet ? 0.095D : 0.045D) * (input.boostHeld() ? 1.6D : 1.0D);
				newVx += horiz.x * horizPush;
				newVz += horiz.z * horizPush;
				double maxHoriz = isQuantumJet ? 0.95D : 0.55D;
				double speedSq = newVx * newVx + newVz * newVz;
				if (speedSq > maxHoriz * maxHoriz) {
					double scale = maxHoriz / Math.sqrt(speedSq);
					newVx *= scale;
					newVz *= scale;
				}
			}
		}

		player.setDeltaMovement(newVx, newVy, newVz);
		player.resetFallDistance();
		if (player.connection != null) {
			player.connection.resetFlyingTicks();
		}

		// Exhaust particles behind player's back
		Vec3 back = Vec3.directionFromRotation(0.0F, player.getYRot()).scale(-0.32D);
		double px = player.getX() + back.x;
		double py = player.getY() + 0.85D;
		double pz = player.getZ() + back.z;
		if (isFuelJetpack) {
			level.sendParticles(ParticleTypes.FLAME, px, py, pz, thrusting ? 3 : 1, 0.12, 0.08, 0.12, 0.02);
			level.sendParticles(ParticleTypes.SMOKE, px, py - 0.15, pz, 1, 0.1, 0.05, 0.1, 0.01);
		} else {
			level.sendParticles(ELECTRIC_EXHAUST, px, py, pz, thrusting ? 3 : 1, 0.14, 0.08, 0.14, 0.02);
		}

		int cd = JETPACK_SOUND_COOLDOWN.getOrDefault(player.getUUID(), 0);
		if (cd <= 0) {
			level.playSound(
				null,
				player.blockPosition(),
				isFuelJetpack ? Ic2Sounds.JETPACK_FIRE : Ic2Sounds.JETPACK_LOOP,
				SoundSource.PLAYERS,
				0.35F,
				isQuantumJet ? 1.25F : 1.0F
			);
			JETPACK_SOUND_COOLDOWN.put(player.getUUID(), 12);
		} else {
			JETPACK_SOUND_COOLDOWN.put(player.getUUID(), cd - 1);
		}
	}

	private static int chargePlayerTools(final ServerPlayer player, final int maxBudget, final int sourceTier, final ItemStack exclude) {
		int remaining = maxBudget;
		int total = 0;
		for (int i = 0; i < player.getInventory().getContainerSize() && remaining > 0; i++) {
			ItemStack stack = player.getInventory().getItem(i);
			if (stack == exclude || stack.isEmpty() || !(stack.getItem() instanceof IElectricItem)) {
				continue;
			}
			// Do not loop-charge batteries or other power packs
			if (stack.getItem() instanceof BatteryItem) {
				continue;
			}
			if (stack.getItem() instanceof Ic2ElectricArmorItem arm && arm.getKind().providesInventoryCharge()) {
				continue;
			}
			int added = EuItemHelper.charge(stack, remaining, sourceTier, false);
			if (added > 0) {
				remaining -= added;
				total += added;
			}
		}
		return total;
	}

	/**
	 * Intercepts incoming LivingEntity damage to apply classic IC2 Rubber Boots, Hazmat, NanoSuit, and QuantumSuit protection.
	 * Returns modified damage amount (0.0F cancels the hit completely).
	 */
	public static float modifyIncomingDamage(final LivingEntity entity, final ServerLevel level, final DamageSource source, final float amount) {
		if (amount <= 0.0F || entity.isDeadOrDying() || entity.isInvulnerableTo(level, source) || source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
			return amount;
		}
		float damage = amount;

		// 1. Full Hazmat Suit: total fire, lava, and drowning protection
		if (hasFullHazmat(entity)) {
			if (source.is(DamageTypeTags.IS_FIRE) || source.is(DamageTypeTags.IS_DROWNING)) {
				return 0.0F;
			}
		}

		// 2. Boots fall-damage mitigation (Quantum Boots = 100%, Nano Boots = 85%, Rubber Boots = 85% + trampoline bounce!)
		if (source.is(DamageTypeTags.IS_FALL)) {
			ItemStack feet = entity.getItemBySlot(EquipmentSlot.FEET);
			if (feet.getItem() instanceof Ic2ElectricArmorItem feetArmor) {
				if (feetArmor.getKind() == Ic2ElectricArmorItem.Kind.QUANTUM_BOOTS) {
					int cost = Math.max(100, Math.round(damage * 1000.0F));
					if (EuItemHelper.useEu(feet, cost)) {
						return 0.0F;
					}
				} else if (feetArmor.getKind() == Ic2ElectricArmorItem.Kind.NANO_BOOTS) {
					int cost = Math.max(100, Math.round(damage * 600.0F));
					if (EuItemHelper.useEu(feet, cost)) {
						damage *= 0.15F;
					}
				}
			} else if (feet.is(Ic2Items.RUBBER_BOOTS)) {
				if (damage >= 4.0F && entity.level() instanceof ServerLevel sl) {
					sl.playSound(null, entity.blockPosition(), Ic2Sounds.TRAMPOLINE, SoundSource.PLAYERS, 0.85F, 1.0F);
				}
				damage *= 0.15F;
				if (damage < 0.75F) {
					return 0.0F;
				}
			}
		}

		// 3. NanoSuit & QuantumSuit EU-powered damage absorption
		float totalAbsorbRatio = 0.0F;
		ItemStack[] worn = {
			entity.getItemBySlot(EquipmentSlot.HEAD),
			entity.getItemBySlot(EquipmentSlot.CHEST),
			entity.getItemBySlot(EquipmentSlot.LEGS),
			entity.getItemBySlot(EquipmentSlot.FEET)
		};
		for (ItemStack piece : worn) {
			if (piece.getItem() instanceof Ic2ElectricArmorItem armor) {
				if (source.is(DamageTypeTags.IS_FIRE) && Ic2ArmorModuleItem.hasModule(piece, Ic2ArmorModuleItem.ModuleType.LAVA_PROTECTION)) {
					if (EuItemHelper.useEu(piece, Math.max(100, Math.round(damage * 400.0F)))) {
						return 0.0F;
					}
				}
				float pieceShare = armor.getKind().damageAbsorptionRatio();
				if (Ic2ArmorModuleItem.hasModule(piece, Ic2ArmorModuleItem.ModuleType.ENERGY_SHIELD)) {
					pieceShare += 0.15F;
				}
				if (pieceShare > 0.0F) {
					float absorbedDmg = damage * pieceShare;
					int euNeeded = Math.max(1, Math.round(absorbedDmg * Math.max(400, armor.getKind().euPerDamage())));
					if (EuItemHelper.useEu(piece, euNeeded)) {
						totalAbsorbRatio += pieceShare;
					}
				}
			}
		}

		if (totalAbsorbRatio >= 0.99F) {
			return 0.0F;
		}
		if (totalAbsorbRatio > 0.0F) {
			damage *= (1.0F - totalAbsorbRatio);
		}
		return damage;
	}
}
