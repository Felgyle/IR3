package com.felgyle.ir.client.holddrop;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.felgyle.ir.holddrop.Grip;
import com.felgyle.ir.holddrop.HandClaim;
import com.felgyle.ir.holddrop.Heavy;
import com.felgyle.ir.holddrop.InputClaim;
import com.felgyle.ir.holddrop.LitTnt;
import com.felgyle.ir.holddrop.Rules;
import com.felgyle.ir.holddrop.Settings;
import com.felgyle.ir.holddrop.ThrowGate;
import com.felgyle.ir.holddrop.ThrowMotion;
import com.felgyle.ir.holddrop.View;
import java.lang.reflect.Field;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.ClientInput;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import com.felgyle.ir.client.ModKeyBindings;
import com.felgyle.ir.holddrop.mc.HeavyFacts;
import com.felgyle.ir.holddrop.mc.Loader;
import com.felgyle.ir.holddrop.mc.Net;
import com.felgyle.ir.holddrop.mc.Throwing;
import com.felgyle.ir.holddrop.mc.ThrownThing;
import com.felgyle.ir.holddrop.mc.ThrownWeapon;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResult.Success;
import net.minecraft.world.InteractionResult.SwingSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.FireChargeItem;
import net.minecraft.world.item.FlintAndSteelItem;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.SwingAnimation;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec2;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;
import org.joml.Matrix3f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

public final class ClientThrow {
   private static boolean toldNoServer;
   private static final int JOIN_WAIT = 40;
   private static final int TAP = 4;
   private static final int WAIT_TICKS = 10;
   private static boolean pressed;
   private static boolean dropPulse;
   private static int qWaiting;
   private static boolean charging;
   private static boolean ctrlDrop;
   private static boolean cancelled;
   private static boolean byUse;
   private static boolean useAsked;
   private static int held;
   private static int slotAtPress;
   private static boolean litOn;
   private static float litStart;
   private static float litLight;
   private static float litLeave;
   private static boolean litStrikes;
   static KeyMapping THROW_KEY;
   private static Field moveField;
   private static final int AFTER_NONE = 0;
   private static final int AFTER_THROW = 1;
   private static final int AFTER_CANCEL = 2;
   private static int after;
   private static float afterAt;
   private static float afterFrom;
   private static int afterStyle;
   private static boolean afterDrawsBack;
   private static int afterSlot;
   private static ItemStack afterStack = ItemStack.EMPTY;
   private static final float[] NO_SHIFT = new float[]{0.0F, 0.0F, 0.0F};

   private ClientThrow() {
   }

   public static void start() {
      THROW_KEY = ModKeyBindings.HOLD_DROP_THROW;
      Grip.measured = GripMeasure.measurer();
      Heavy.facts = HeavyFacts::of;
   }

   public static void fromServer(Object message) {
      if (message instanceof Net.Pose m) {
         ThrowPose.set(m.entity(), m.state());
      } else if (message instanceof Net.RulesNow m) {
         rulesNow(m);
      } else if (message instanceof Net.ListsNow m) {
         listsNow(m);
      }
   }

   public static void tick() {
      try {
         tickThrow();
      } finally {
         HoldDropClient.setBlockingAttack(charging);
      }
   }

   private static void tickThrow() {
      Minecraft mc = Minecraft.getInstance();
      LocalPlayer player = mc.player;
      Settings settings = Loader.clientSettings();
      boolean present = player != null && mc.getConnection() != null && Loader.client() != null && Loader.client().serverHasMod();
      View.serverHasIt = present;
      ThrowPose.useTick();
      if (player != null) {
         where(mc);
      }

      if (THROW_KEY == null) { return; }
      if (player != null && settings != null && settings.enabled && present) {
         ThrownWeapon stuck = charging ? null : stuckNear(mc);
         View.stuckName = stuck == null ? null : stuck.getItem().getHoverName().getString();
         View.catchName = null;
         if (!charging && View.rule("catchThrows") != 0 && mc.hitResult instanceof EntityHitResult near) {
            if (near.getEntity() instanceof ThrownThing thing && thing.catchableBy(player)) {
               View.catchName = thing.shown().getHoverName().getString();
            } else if (near.getEntity() instanceof ThrownWeapon weapon && weapon.catchableBy(player)) {
               View.catchName = weapon.getItem().getHoverName().getString();
            }
         }

         if (mc.gui.screen() != null) {
            if (pressed) {
               reset(true);
            }

            qWaiting = 0;
         } else {
            KeyMapping drop = mc.options.keyDrop;
            boolean shared = THROW_KEY.same(drop);
            if (dropPulse) {
               dropPulse = false;
               drop.setDown(false);
            }

            boolean clicked = false;

            while (THROW_KEY.consumeClick()) {
               clicked = true;
            }

            while (shared && drop.consumeClick()) {
               clicked = true;
            }

            boolean keyDown = THROW_KEY.isDown() || shared && drop.isDown();
            boolean down = byUse ? mc.options.keyUse.isDown() : keyDown;
            if (!pressed && InputClaim.takenByOther("hold_drop_to_throw_kkp")) {
               useAsked = false;
               if (clicked) {
                  qWaiting = 10;
               } else if (qWaiting > 0) {
                  qWaiting--;
               }
            } else {
               boolean late = qWaiting > 0 && !pressed;
               qWaiting = 0;
               if (!pressed && useAsked) {
                  useAsked = false;
                  pressed = true;
                  byUse = true;
                  down = mc.options.keyUse.isDown();
                  held = 0;
                  cancelled = false;
                  ctrlDrop = false;
                  slotAtPress = player.getInventory().getSelectedSlot();
               } else if (!pressed && (clicked || keyDown || late)) {
                  pressed = true;
                  byUse = false;
                  held = 0;
                  cancelled = false;
                  ctrlDrop = false;
                  slotAtPress = player.getInventory().getSelectedSlot();
                  if (Minecraft.getInstance().hasControlDown()) {
                     ctrlDrop = true;
                     vanillaDrop(player, true);
                  } else if (player.getMainHandItem().isEmpty() || player.isSpectator()) {
                     cancelled = true;
                  } else if (!mayThrow(player.getMainHandItem())) {
                     ctrlDrop = true;
                     sayClosed(player, player.getMainHandItem());
                     vanillaDrop(player, false);
                  }
               }

               if (pressed) {
                  InputClaim.claim("hold_drop_to_throw_kkp");
                  if (shared && !byUse && !ctrlDrop && down && THROW_KEY.isDown() && drop.isDown()) {
                     drop.setDown(false);
                  }

                  if (!down) {
                     if (!ctrlDrop && !cancelled) {
                        if (charging) {
                           throwNow(player, settings);
                        } else if (byUse) {
                           vanillaUse(mc, player);
                        } else {
                           tapDrop(player, drop, shared);
                        }
                     }

                     reset(false);
                  } else {
                     held++;
                     if (!ctrlDrop && !cancelled && (player.getInventory().getSelectedSlot() != slotAtPress || player.getMainHandItem().isEmpty())) {
                        cancel();
                     }

                     if (!ctrlDrop && !cancelled && !charging && held >= 4 && Throwing.riptide(mc.level, player.getMainHandItem())) {
                        cancelled = true;
                        player.sendOverlayMessage(Component.translatable("holddrop.msg.riptide"));
                     }

                     if (!ctrlDrop && !cancelled && !charging && held >= 4 && player.getCooldowns().isOnCooldown(player.getMainHandItem())) {
                        cancelled = true;
                        player.sendOverlayMessage(Component.translatable("holddrop.msg.cooldown"));
                     }

                     if (!ctrlDrop && !cancelled && !charging && held >= 4 && twoHandsNeeded(player)) {
                        cancelled = true;
                        sayTwoHands(player, player.getMainHandItem());
                     }

                     if (!ctrlDrop && !cancelled && !charging && held >= 4) {
                        charging = true;
                        after = 0;
                        Loader.client().toServer(new Net.Charge(true));
                        ThrowPose.set(player.getId(), (byte)1);
                        litOn = litMay(player);
                        litStrikes = !(player.getOffhandItem().getItem() instanceof FireChargeItem);
                        litStart = player.tickCount;
                        litLight = LitTnt.lightTicks(View.rule("tntLightTenths"));
                        litLeave = LitTnt.touchEnd(litLight);
                     }

                     if (charging && litBurnt(player)) {
                        litOut(player);
                     }

                     if (charging) {
                        View.power = power(0.0F);
                        View.charging = true;
                        litFuse(player);
                        View.arc = View.rule("aimGuide") != 0 ? arc(mc, player, View.power) : new double[0];
                     }
                  }
               }
            }
         }
      } else if (player != null
         && settings != null
         && settings.enabled
         && !present
         && mc.getConnection() != null
         && mc.gui.screen() == null
         && player.tickCount < 40
         && THROW_KEY.same(mc.options.keyDrop)
         && (THROW_KEY.isDown() || mc.options.keyDrop.isDown())) {
         while (THROW_KEY.consumeClick()) {
         }

         while (mc.options.keyDrop.consumeClick()) {
         }
      } else {
         if (pressed) {
            reset(true);
         }

         while (THROW_KEY.consumeClick()) {
            if (player != null && settings != null && settings.enabled && !present && mc.getConnection() != null && !toldNoServer) {
               toldNoServer = true;
               player.sendOverlayMessage(Component.translatable("holddrop.msg.noserver"));
            }

            if (player != null && mc.gui.screen() == null && !Loader.client().sharedKeyFeedsBoth() && THROW_KEY.same(mc.options.keyDrop)) {
               vanillaDrop(player, Minecraft.getInstance().hasControlDown());
            }
         }

         View.stuckName = null;
         if (player == null) {
            toldNoServer = false;
         }
      }
   }

   static boolean litMay(LivingEntity entity) {
      ItemStack main = entity.getMainHandItem();
      ItemStack off = entity.getOffhandItem();
      return View.rule("litTnt") != 0 && main.is(Items.TNT) && !off.isEmpty()
         ? off.getItem() instanceof FlintAndSteelItem || off.getItem() instanceof FireChargeItem || View.list("lighters").contains(Throwing.idOf(off))
         : false;
   }

   private static void litFuse(LocalPlayer player) {
      View.fuse = -1.0F;
      View.fuseBlink = false;
      if (litOn && player.getMainHandItem().is(Items.TNT)) {
         float since = player.tickCount - litStart - litLight;
         int fuse = LitTnt.fuseTicks(View.rule("tntFuseTenths"));
         if (since >= 0.0F && since < fuse) {
            View.fuse = LitTnt.fuseLeft(since, fuse);
            View.fuseBlink = LitTnt.fuseBlink(since, fuse, player.tickCount);
         }
      }
   }

   private static void litLet() {
      LocalPlayer player = Minecraft.getInstance().player;
      if (litOn && player != null) {
         litLeave = Math.min(litLeave, player.tickCount - litStart);
      }

      View.fuse = -1.0F;
      View.fuseBlink = false;
   }

   static boolean litShowing() {
      LocalPlayer player = Minecraft.getInstance().player;
      return litOn && player != null && LitTnt.offRunning(player.tickCount - litStart, litLeave);
   }

   static boolean renderOffHand(LocalPlayer player, PoseStack pose, SubmitNodeCollector buffers, int light, float partial) {
      float s = player.tickCount + partial - litStart;
      if (litOn && LitTnt.offRunning(s, litLeave)) {
         boolean right = player.getMainArm() == HumanoidArm.RIGHT;
         float side = right ? 1.0F : -1.0F;
         boolean offRight = !right;
         ItemDisplayContext hold = offRight ? ItemDisplayContext.FIRST_PERSON_RIGHT_HAND : ItemDisplayContext.FIRST_PERSON_LEFT_HAND;
         ItemStack off = player.getOffhandItem();
         float[] h = LitTnt.offHand(s, litLight, litLeave);
         if (!off.isEmpty() && h[4] < 1.0F) {
            pose.pushPose();
            pose.translate(-side * 0.56F, -0.52F, -0.72F);
            heldItem(player, off, hold, pose, buffers, light);
            pose.popPose();
         }

         if (h[3] > 0.01F) {
            float[] want = new float[]{side * h[0], h[1], h[2]};
            float[] moved = armOn(player, pose, buffers, light, want, h[3], NO_SHIFT, offRight, true, LitTnt.OFF_SHOULDER);
            if (!off.isEmpty() && h[4] >= 1.0F) {
               float[] g = ThrowMotion.gripOf(new float[]{0.0F, 0.0F, 0.0F, 0.0F, 0.0F}, -side, false);
               pose.pushPose();
               pose.translate(want[0] + moved[0], want[1] + moved[1], want[2] + moved[2]);
               if (litStrikes) {
                  pose.rotate(Axis.ZP.rotationDegrees(-side * 35.0F * LitTnt.strike(s, litLight)));
               }

               pose.translate(-g[0], -g[1], -g[2]);
               heldItem(player, off, hold, pose, buffers, light);
               pose.popPose();
            }
         }

         return true;
      } else {
         return false;
      }
   }

   private static void heldItem(LocalPlayer player, ItemStack stack, ItemDisplayContext hold, PoseStack pose, SubmitNodeCollector buffers, int light) {
      ItemStackRenderState held = new ItemStackRenderState();
      Minecraft.getInstance().getItemModelResolver().updateForLiving(held, stack, hold, player);
      held.submit(pose, buffers, light, OverlayTexture.NO_OVERLAY, 0);
   }

   private static float power(float partial) {
      return Mth.clamp((held + partial - 4.0F) / Throwing.chargeTicks(View.rule("chargeTenths"), heldLong()), 0.0F, 1.0F);
   }

   private static boolean heldLong() {
      Minecraft mc = Minecraft.getInstance();
      return mc.player != null && longFlight(mc.player.getMainHandItem());
   }

   private static void vanillaUse(Minecraft mc, LocalPlayer player) {
      if (mc.gameMode != null && player.getInventory().getSelectedSlot() == slotAtPress) {
         InteractionResult result = InteractionResult.PASS;
         if (mc.hitResult instanceof EntityHitResult hit) {
            result = mc.gameMode.interact(player, hit.getEntity(), hit, InteractionHand.MAIN_HAND);
         } else if (mc.hitResult instanceof BlockHitResult block && block.getType() != Type.MISS) {
            result = mc.gameMode.useItemOn(player, InteractionHand.MAIN_HAND, block);
         }

         if (!result.consumesAction()) {
            result = mc.gameMode.useItem(player, InteractionHand.MAIN_HAND);
         }

         if (result instanceof Success success && success.swingSource() == SwingSource.PREDICTED) {
            player.swing(InteractionHand.MAIN_HAND, SwingAnimation.DEFAULT, false);
         }
      }
   }

   private static void tapDrop(LocalPlayer player, KeyMapping drop, boolean shared) {
      ItemStack before = player.getMainHandItem().copy();
      vanillaDrop(player, false);
      if (shared && !before.isEmpty() && !player.isSpectator() && ItemStack.matches(before, player.getMainHandItem())) {
         drop.setDown(true);
         dropPulse = true;
      }
   }

   private static void vanillaDrop(LocalPlayer player, boolean all) {
      if (!player.isSpectator() && Minecraft.getInstance().gameMode != null) {
         Minecraft.getInstance().gameMode.dropItem(player, all);
      }
   }

   private static void throwNow(LocalPlayer player, Settings settings) {
      Loader.client().toServer(new Net.Throw(player.getInventory().getSelectedSlot(), power(0.0F)));
      ThrowPose.set(player.getId(), (byte)2);
      begin(1, player);
      litLet();
      player.swing(InteractionHand.MAIN_HAND, SwingAnimation.DEFAULT, false);
   }

   private static void cancel() {
      if (charging) {
         Loader.client().toServer(new Net.Charge(false));
         lowerOwn();
         LocalPlayer player = Minecraft.getInstance().player;
         if (player != null) {
            begin(2, player);
         }

         litLet();
      }

      charging = false;
      cancelled = true;
      View.charging = false;
      View.arc = new double[0];
   }

   private static void reset(boolean tellServer) {
      if (charging && tellServer) {
         Loader.client().toServer(new Net.Charge(false));
      }

      if (charging) {
         lowerOwn();
         litLet();
      }

      charging = false;
      pressed = false;
      InputClaim.release("hold_drop_to_throw_kkp");
      cancelled = false;
      ctrlDrop = false;
      byUse = false;
      useAsked = false;
      held = 0;
      View.charging = false;
      View.power = 0.0F;
      View.arc = new double[0];
      View.landKind = 0;
   }

   public static boolean useKey(boolean use, boolean attack, InteractionHand hand) {
      Minecraft mc = Minecraft.getInstance();
      if (use && hand == InteractionHand.MAIN_HAND && !charging && mc.player != null && mc.gameMode != null && !(mc.hitResult instanceof EntityHitResult)) {
         ThrownWeapon stuck = stuckNear(mc);
         if (stuck != null) {
            mc.gameMode.interact(mc.player, stuck, new EntityHitResult(stuck), InteractionHand.MAIN_HAND);
            mc.player.swing(InteractionHand.MAIN_HAND, SwingAnimation.DEFAULT, false);
            return true;
         }
      }

      if (use && hand == InteractionHand.MAIN_HAND && takesUse()) {
         if (!pressed) {
            useAsked = true;
         }

         return true;
      } else if (charging && use) {
         cancel();
         return true;
      } else {
         return attack
            && Minecraft.getInstance().hitResult instanceof EntityHitResult hit
            && (hit.getEntity() instanceof ThrownWeapon || hit.getEntity() instanceof ThrownThing);
      }
   }

   private static boolean takesUse() {
      Minecraft mc = Minecraft.getInstance();
      Settings settings = Loader.clientSettings();
      return byUse && pressed
         ? true
         : !InputClaim.takenByOther("hold_drop_to_throw_kkp")
            && !pressed
            && settings != null
            && settings.enabled
            && settings.rightClick
            && View.serverHasIt
            && mc.player != null
            && mc.gui.screen() == null
            && !mc.player.isSpectator()
            && byRightClick(settings, mc.player)
            && mayThrow(mc.player.getMainHandItem())
            && !(
               mc.hitResult instanceof EntityHitResult near
                  && (
                     near.getEntity() instanceof ThrownThing thing && thing.catchableBy(mc.player)
                        || near.getEntity() instanceof ThrownWeapon weapon && (weapon.takable() || weapon.catchableBy(mc.player))
                  )
            )
            && stuckNear(mc) == null;
   }

   private static boolean byRightClick(Settings settings, LocalPlayer player) {
      ItemStack hand = player.getMainHandItem();
      if (settings.rightClick && Throwing.throwsOnUse(hand)) {
         return true;
      } else if (settings.rightClickWeapons
         && Throwing.kindOf(hand) == Throwing.Kind.WEAPON
         && !Throwing.isLong(hand, View.list("longWeapons"), List.of())
         && hand.getUseAnimation() == ItemUseAnimation.NONE
         && hand.getUseDuration(player) <= 0) {
         ItemStack off = player.getOffhandItem();
         return off.isEmpty()
            || off.getUseAnimation() == ItemUseAnimation.NONE
               && off.getUseDuration(player) <= 0
               && !(off.getItem() instanceof BlockItem)
               && !off.has(DataComponents.FOOD);
      } else {
         return false;
      }
   }

   static ThrownWeapon stuckNear(Minecraft mc) {
      if (mc.level != null && mc.player != null) {
         if (!(mc.hitResult instanceof EntityHitResult hit)) {
            if (mc.hitResult instanceof BlockHitResult block && block.getType() != Type.MISS) {
               Vec3 at = block.getLocation();
               ThrownWeapon best = null;
               double bestDist = 0.5625;

               for (ThrownWeapon weapon : mc.level.getEntitiesOfClass(ThrownWeapon.class, new AABB(at, at).inflate(1.0), ThrownWeapon::takable)) {
                  double d = weapon.getBoundingBox().getCenter().distanceToSqr(at);
                  if (d < bestDist && weapon.distanceToSqr(mc.player.getEyePosition()) < 25.0) {
                     best = weapon;
                     bestDist = d;
                  }
               }

               return best;
            } else {
               return null;
            }
         } else {
            return hit.getEntity() instanceof ThrownWeapon weaponx && weaponx.takable() ? weaponx : null;
         }
      } else {
         return null;
      }
   }

   private static boolean twoHandsNeeded(LocalPlayer player) {
      int[] rules = View.rules;
      boolean ruleOn = rules != null && rules.length > Rules.KEYS.indexOf("twoHandHeavy") && View.rule("twoHandHeavy") != 0;
      return Throwing.needsFreeHand(player, player.getMainHandItem(), ruleOn, View::list);
   }

   private static void sayTwoHands(LocalPlayer player, ItemStack stack) {
      Component why = Component.translatable("holddrop.msg.twohands", new Object[]{stack.getHoverName()});
      player.sendOverlayMessage(why);
   }

   static boolean twoHanded(LivingEntity entity) {
      return entity.getOffhandItem().isEmpty() && Throwing.heavy(entity.getMainHandItem(), View::list);
   }

   private static boolean mayThrow(ItemStack stack) {
      return closedBy(stack) == null;
   }

   private static String closedBy(ItemStack stack) {
      return ThrowGate.closedBy(Throwing.idOf(stack), Throwing.kindKey(stack, View::list), View::list);
   }

   private static void sayClosed(LocalPlayer player, ItemStack stack) {
      String by = closedBy(stack);
      if (by != null) {
         Component why = switch (by) {
            case "kind" -> Component.translatable(
               "holddrop.msg.closed.kind", new Object[]{Component.translatable("holddrop.kind." + Throwing.kindKey(stack, View::list))}
            );
            case "mod" -> Component.translatable("holddrop.msg.closed.mod", new Object[]{Loader.get().modName(ThrowGate.namespace(Throwing.idOf(stack)))});
            default -> Component.translatable("holddrop.msg.closed.item");
         };
         player.sendOverlayMessage(why);
      }
   }

   static boolean longFlight(ItemStack stack) {
      return View.rule("longWeaponFlight") != 0 && Throwing.isLong(stack, View.list("longWeapons"), View.list("notLongWeapons"));
   }

   public static void loggedOut() {
      reset(false);
      litOn = false;
      ThrowPose.clear();
      View.serverHasIt = false;
      View.forgetRules();
   }

   private static void listsNow(Net.ListsNow m) {
      Map<String, List<String>> lists = new HashMap<>();

      for (int i = 0; i < Rules.LISTS.size() && i < m.lists().size(); i++) {
         lists.put(Rules.LISTS.get(i), m.lists().get(i));
      }

      View.lists = Map.copyOf(lists);
      View.setList = Net::setList;
   }

   private static void rulesNow(Net.RulesNow m) {
      View.rules = m.values().length == Rules.KEYS.size() ? (int[])m.values().clone() : null;
      View.mayChange = m.mayChange();
      View.changedBy = m.changedBy();
      View.changedAgo = m.ago();
      View.rulesAt = System.currentTimeMillis();
      View.setRule = Net::setRule;
   }

   private static void where(Minecraft mc) {
      IntegratedServer own = mc.getSingleplayerServer();
      if (own != null) {
         View.place = own.isPublished() ? 1 : 0;
         View.placeName = own.getWorldData().getLevelName();
      } else {
         View.place = 2;
         View.placeName = mc.getCurrentServer() != null ? mc.getCurrentServer().name : "";
      }
   }

   private static double[] arc(Minecraft mc, LocalPlayer player, float power) {
      ItemStack stack = player.getMainHandItem();
      Throwing.Kind kind = Throwing.kindOf(stack);
      Vec3 dir = Throwing.aim(player, Throwing.lift(kind));
      Vec3 at = Throwing.startPoint(player);
      Vec3 v = dir.scale(
            Throwing.speedOf(
               kind, power, longFlight(stack), View.rule("throwRangePercent"), View.rule("longRangePercent"), View.rule("lasso") != 0, View.rule("lassoRange")
            )
         )
         .add(player.getDeltaMovement().x, player.onGround() ? 0.0 : player.getDeltaMovement().y, player.getDeltaMovement().z);
      double gravity = Throwing.gravity(kind);
      double drag = 0.99;
      double[] out = new double[180];
      int n = 0;
      double walked = 0.0;
      double nextDot = 1.0;

      for (int i = 0; i < 100 && n < out.length - 3; i++) {
         Vec3 next = at.add(v);
         BlockHitResult hit = mc.level.clip(new ClipContext(at, next, Block.COLLIDER, Fluid.NONE, player));
         Vec3 end = hit.getType() != Type.MISS ? hit.getLocation() : next;
         Vec3 mob = mobOnTheWay(mc, player, at, end);
         if (mob != null || hit.getType() != Type.MISS) {
            Vec3 last = mob != null ? mob : end;
            View.landKind = mob != null ? 1 : (usedThere(kind) ? 2 : 0);
            byte var10000;
            if (mob != null) {
               var10000 = 3;
            } else {
               switch (hit.getDirection().getAxis()) {
                  case X:
                     var10000 = 1;
                     break;
                  case Z:
                     var10000 = 2;
                     break;
                  default:
                     var10000 = 0;
               }
            }

            View.landFace = var10000;
            out[n++] = last.x;
            out[n++] = last.y;
            out[n++] = last.z;
            return Arrays.copyOf(out, n);
         }

         walked += next.distanceTo(at);
         at = next;
         v = v.scale(drag).subtract(0.0, gravity, 0.0);
         if (walked >= nextDot) {
            nextDot++;
            out[n++] = next.x;
            out[n++] = next.y;
            out[n++] = next.z;
         }
      }

      View.landKind = 0;
      View.landFace = 0;
      return Arrays.copyOf(out, n);
   }

   private static Vec3 mobOnTheWay(Minecraft mc, LocalPlayer player, Vec3 from, Vec3 to) {
      Vec3 best = null;
      double bestDist = Double.MAX_VALUE;
      AABB box = new AABB(from, to).inflate(1.0);

      for (Entity e : mc.level.getEntities(player, box, ex -> ex instanceof LivingEntity && ex.isAlive() && !ex.isSpectator())) {
         Optional<Vec3> on = e.getBoundingBox().inflate(0.3).clip(from, to);
         if (on.isPresent() && from.distanceToSqr(on.get()) < bestDist) {
            best = on.get();
            bestDist = from.distanceToSqr(best);
         }
      }

      return best;
   }

   private static boolean usedThere(Throwing.Kind kind) {
      return switch (kind) {
         case BLOCK -> View.rule("placeBlocks") != 0 && !View.list("noPlace").contains(Throwing.idOf(Minecraft.getInstance().player.getMainHandItem()));
         case EGG -> View.rule("hatchEggs") != 0;
         case BUCKET -> View.rule("pourWater") != 0 || View.rule("pourLava") != 0;
         case SPLASH, XP, VANILLA -> true;
         case BONEMEAL -> true;
         case FIRE -> View.rule("fireCharge") != 0;
         default -> false;
      };
   }

   public static void slow(ClientInput input, LocalPlayer player) {
      if (charging && View.rule("slowCharge") != 0 && player == Minecraft.getInstance().player) {
         setMove(input, input.getMoveVector().scale(0.4F));
         player.setSprinting(false);
      }
   }

   private static void setMove(ClientInput input, Vec2 move) {
      try {
         if (moveField == null) {
            for (Field field : ClientInput.class.getDeclaredFields()) {
               if (field.getType() == Vec2.class) {
                  field.setAccessible(true);
                  moveField = field;
               }
            }
         }

         if (moveField != null) {
            moveField.set(input, move);
         }
      } catch (RuntimeException | ReflectiveOperationException var6) {
      }
   }

   public static boolean hidesItemName() {
      return charging;
   }

   private static void lowerOwn() {
      LocalPlayer player = Minecraft.getInstance().player;
      if (player != null) {
         ThrowPose.set(player.getId(), (byte)0);
      }
   }

   static void useEnded(boolean thrown, float from) {
      LocalPlayer player = Minecraft.getInstance().player;
      if (player != null && !charging) {
         ItemStack held = player.getMainHandItem();
         begin(thrown ? 1 : 2, player);
         after = thrown ? 1 : 2;
         afterFrom = from;
         afterStyle = 2;
         afterDrawsBack = false;
         afterStack = thrown ? ItemStack.EMPTY : held.copyWithCount(1);
      }
   }

   public static boolean renderHand(InteractionHand hand, ItemStack stack, PoseStack pose, SubmitNodeCollector buffers, int light, float equip, float partial) {
      if (!Hands.inside
         && Loader.clientSettings() != null
         && Loader.animates()
         && Hands.handsOn()
         && Loader.clientSettings().ownHands()
         && hand == InteractionHand.MAIN_HAND
         && !HandClaim.takenByOther("hold_drop_to_throw_kkp")) {
         float use = charging ? -1.0F : ThrowPose.useCharge(partial);
         boolean drawn;
         if (charging) {
            drawn = !Hands.drawsBack(stack) && windUp(stack, pose, buffers, light, equip, partial);
         } else if (use >= 0.0F && !stack.isEmpty() && !InputClaim.takenByOther("hold_drop_to_throw_kkp")) {
            LocalPlayer player = Minecraft.getInstance().player;
            javelinAt(
               player,
               stack,
               pose,
               buffers,
               light,
               ThrowMotion.javelin(use, player.tickCount + partial),
               ThrowMotion.fistShow(use) * (1.0F - Math.min(1.0F, equip)),
               NO_SHIFT
            );
            drawn = true;
         } else {
            drawn = afterDraw(stack, pose, buffers, light, partial);
         }

         if (drawn) {
            HandClaim.claim("hold_drop_to_throw_kkp");
         }

         return drawn;
      } else {
         return hand == InteractionHand.MAIN_HAND
            && !Hands.inside
            && !HandClaim.takenByOther("hold_drop_to_throw_kkp")
            && LitGlow.gameHand(stack, pose, buffers, light, equip, partial);
      }
   }

   static boolean windingUp() {
      return charging && !InputClaim.takenByOther("hold_drop_to_throw_kkp");
   }

   static boolean afterShowing() {
      LocalPlayer player = Minecraft.getInstance().player;
      return !charging && player != null && afterOn(player, 0.0F);
   }

   static float charged(float partial) {
      return power(partial);
   }

   static float eased(float partial) {
      float k = power(partial);
      return 1.0F - (1.0F - k) * (1.0F - k);
   }

   private static int style(ItemStack stack) {
      Throwing.Kind kind = Throwing.kindOf(stack);
      if (kind == Throwing.Kind.BLOCK || kind == Throwing.Kind.BUCKET) {
         return litNow(stack) ? 0 : 1;
      } else if (longFlight(stack)) {
         return 2;
      } else {
         LocalPlayer player = Minecraft.getInstance().player;
         return player != null && twoHanded(player) ? 3 : 0;
      }
   }

   private static boolean litNow(ItemStack stack) {
      LocalPlayer player = Minecraft.getInstance().player;
      return litOn && charging && player != null && stack.is(Items.TNT) && player.tickCount - litStart >= litLight;
   }

   private static boolean litBurnt(LocalPlayer player) {
      int end = LitTnt.fuseTicks(View.rule("tntFuseTenths")) - (View.rule("tntBlastInHand") != 0 ? 0 : 10);
      return litOn && player.getMainHandItem().is(Items.TNT) && player.tickCount - litStart - litLight >= end;
   }

   private static void litOut(LocalPlayer player) {
      lowerOwn();
      begin(2, player);
      litLet();
      charging = false;
      cancelled = true;
      View.charging = false;
      View.arc = new double[0];
   }

   private static void begin(int what, LocalPlayer player) {
      ItemStack stack = player.getMainHandItem();
      after = stack.isEmpty() ? 0 : what;
      afterAt = player.tickCount;
      afterFrom = power(0.0F);
      if (litOn && charging) {
         afterFrom = LitTnt.wind(player.tickCount - litStart, litLight, Throwing.chargeTicks(View.rule("chargeTenths"), false));
      }

      afterStyle = style(stack);
      afterDrawsBack = Hands.drawsBack(stack);
      afterSlot = player.getInventory().getSelectedSlot();
      afterStack = stack.copyWithCount(1);
   }

   private static boolean afterOn(LocalPlayer player, float partial) {
      if (after == 0) {
         return false;
      } else {
         float u = player.tickCount + partial - afterAt;
         boolean on = player.getInventory().getSelectedSlot() == afterSlot && u >= 0.0F && (after == 1 ? ThrowMotion.throwing(afterStyle, u) : u < 5.0F);
         if (!on) {
            after = 0;
         }

         return on;
      }
   }

   private static boolean windUp(ItemStack stack, PoseStack pose, SubmitNodeCollector buffers, int light, float equip, float partial) {
      if (!stack.isEmpty() && !InputClaim.takenByOther("hold_drop_to_throw_kkp")) {
         LocalPlayer player = Minecraft.getInstance().player;
         if (player == null) {
            return false;
         } else {
            float k = power(partial);
            float t = player.tickCount + partial;
            int style = style(stack);
            float drop = ThrowMotion.reach(k) + equip * 0.6F;
            if (litOn && charging && stack.is(Items.TNT)) {
               int var16 = 0;
               float s = t - litStart;
               float full = Throwing.chargeTicks(View.rule("chargeTenths"), false);
               float w = LitTnt.wind(s, litLight, full);
               float[] p = (float[])ThrowMotion.wound(var16, w, t).clone();
               float[] c = LitTnt.chest(s, litLight, full);
               p[0] += c[0];
               p[1] += c[1];
               p[2] += c[2];
               LitGlow.first = LitTnt.white(s - litLight, LitTnt.fuseTicks(View.rule("tntFuseTenths")));
               itemAt(player, stack, pose, buffers, light, p, var16, ThrowMotion.reach(w) + equip * 0.6F);
               LitGlow.first = false;
               return true;
            } else {
               if (style == 2) {
                  javelinAt(player, stack, pose, buffers, light, ThrowMotion.javelin(k, t), ThrowMotion.fistShow(k) * (1.0F - Math.min(1.0F, equip)), NO_SHIFT);
               } else if (style == 3) {
                  heavyAt(
                     player,
                     stack,
                     pose,
                     buffers,
                     light,
                     ThrowMotion.heave(k, -1.0F, t, player.getMainArm() == HumanoidArm.RIGHT ? 1.0F : -1.0F),
                     1.0F - Math.min(1.0F, equip)
                  );
               } else {
                  itemAt(player, stack, pose, buffers, light, ThrowMotion.wound(style, k, t), style, drop);
               }

               return true;
            }
         }
      } else {
         return false;
      }
   }

   private static boolean afterDraw(ItemStack stack, PoseStack pose, SubmitNodeCollector buffers, int light, float partial) {
      LocalPlayer player = Minecraft.getInstance().player;
      if (player != null && afterOn(player, partial)) {
         float u = player.tickCount + partial - afterAt;
         boolean right = player.getMainArm() == HumanoidArm.RIGHT;
         float side = right ? 1.0F : -1.0F;
         if (after != 2) {
            float dur = ThrowMotion.duration(afterStyle);
            float[] grip;
            if (afterDrawsBack) {
               float[] g = spearGrip(1.0F);
               float q = ThrowMotion.easeOut(Math.min(u, dur) / dur);
               grip = new float[]{g[0] + side * 0.05F * q, g[1] - 0.06F * q, g[2] - 0.45F * q};
            } else {
               if (afterStyle == 2) {
                  javelinAfter(player, stack, pose, buffers, light, u, side, right);
                  return true;
               }

               if (afterStyle == 3) {
                  heavyAfter(player, stack, pose, buffers, light, u, side, right);
                  return true;
               }

               float[] p = ThrowMotion.thrown(afterStyle, afterFrom, Math.min(u, dur));
               if (u < 2.0F) {
                  itemAt(player, afterStack, pose, buffers, light, p, afterStyle, 0.0F);
                  return true;
               }

               grip = gripOf(p, afterStyle, side, afterStack);
            }

            float back = ThrowMotion.back(afterStyle, u);
            if (stack.isEmpty()) {
               oneHandArm(player, pose, buffers, light, grip, 1.0F - ThrowMotion.smooth(back * 2.0F), right);
               if (back > 0.5F) {
                  bareArm(player, pose, buffers, light, -0.55F * (1.0F - ThrowMotion.smooth(back * 2.0F - 1.0F)), right);
               }
            } else {
               oneHandArm(player, pose, buffers, light, grip, 1.0F - back, right);
               if (back > 0.0F) {
                  float[] rest = ThrowMotion.REST;
                  itemAt(player, stack, pose, buffers, light, new float[]{rest[0], rest[1] - 0.6F * (1.0F - back), rest[2], 0.0F, 0.0F}, 0, -1.0F);
               }
            }

            return true;
         } else if (afterDrawsBack) {
            return false;
         } else {
            float drop = 0.55F * ThrowMotion.smooth(u / 5.0F * 2.0F - 1.0F);
            float[] p = ThrowMotion.lowered(afterStyle, afterFrom, u);
            if (afterStyle == 2) {
               javelinAt(player, stack.isEmpty() ? afterStack : stack, pose, buffers, light, p, 1.0F - ThrowMotion.smooth((u / 5.0F - 0.7F) / 0.3F), NO_SHIFT);
            } else if (afterStyle == 3) {
               heavyAt(
                  player,
                  stack.isEmpty() ? afterStack : stack,
                  pose,
                  buffers,
                  light,
                  ThrowMotion.heave(afterFrom * (1.0F - ThrowMotion.smooth(u / 5.0F)), -1.0F, 0.0F, side),
                  1.0F
               );
            } else {
               itemAt(player, stack.isEmpty() ? afterStack : stack, pose, buffers, light, p, afterStyle, drop);
            }

            return true;
         }
      } else {
         return false;
      }
   }

   private static float lerp(float a, float b, float k) {
      return a + (b - a) * k;
   }

   private static float[] gripOf(float[] p, int style, float side, ItemStack stack) {
      return ThrowMotion.gripOf(p, side, stack.getItem() instanceof BlockItem);
   }

   private static void itemAt(LocalPlayer player, ItemStack stack, PoseStack pose, SubmitNodeCollector buffers, int light, float[] p, int style, float drop) {
      boolean right = player.getMainArm() == HumanoidArm.RIGHT;
      float side = right ? 1.0F : -1.0F;
      float[] moved = NO_SHIFT;
      if (drop >= 0.0F && drop < 0.55F) {
         moved = armOne(player, pose, buffers, light, gripOf(p, style, side, stack), 1.0F - drop / 0.55F, right);
      }

      pose.pushPose();
      pose.translate(side * p[0] + moved[0], p[1] + moved[1], p[2] + moved[2]);
      pose.rotate(Axis.ZP.rotationDegrees(side * p[3]));
      pose.rotate(Axis.XP.rotationDegrees(p[4]));
      ItemStackRenderState held = new ItemStackRenderState();
      Minecraft.getInstance()
         .getItemModelResolver()
         .updateForLiving(held, stack, right ? ItemDisplayContext.FIRST_PERSON_RIGHT_HAND : ItemDisplayContext.FIRST_PERSON_LEFT_HAND, player);
      held.submit(pose, buffers, light, LitGlow.first ? LitGlow.WHITE : OverlayTexture.NO_OVERLAY, 0);
      pose.popPose();
   }

   private static void javelinAt(
      LocalPlayer player, ItemStack stack, PoseStack pose, SubmitNodeCollector buffers, int light, float[] p, float show, float[] shift
   ) {
      boolean right = player.getMainArm() == HumanoidArm.RIGHT;
      float side = right ? 1.0F : -1.0F;
      float[] moved = NO_SHIFT;
      if (show > 0.01F) {
         moved = armOn(player, pose, buffers, light, new float[]{side * p[0], p[1] - 0.07F, p[2]}, show, shift, right, false);
      }

      pose.pushPose();
      pose.translate(side * p[0] + moved[0], p[1] + moved[1], p[2] + moved[2]);
      pose.rotate(Axis.YP.rotationDegrees(ThrowMotion.javelinYaw(side)));
      pose.rotate(Axis.XP.rotationDegrees(p[3]));
      if (!stack.isEmpty()) {
         JavelinHold.draw(stack, pose, buffers, light, 0.72F, player, 0.4F);
      }

      pose.popPose();
   }

   private static float[] lean(float[] p0, float[] p, float side) {
      float k = 0.7F;
      return new float[]{side * (p[0] - p0[0]) * k, (p[1] - p0[1]) * k, (p[2] - p0[2]) * k};
   }

   private static void javelinAfter(
      LocalPlayer player, ItemStack stack, PoseStack pose, SubmitNodeCollector buffers, int light, float u, float side, boolean right
   ) {
      float[] p0 = ThrowMotion.javelin(afterFrom, 0.0F);
      if (u < 2.0F) {
         float[] p = ThrowMotion.javelinThrust(afterFrom, u);
         javelinAt(player, afterStack, pose, buffers, light, p, 1.0F, lean(p0, p, side));
      } else {
         float[] end = ThrowMotion.javelinEnd();
         float[] hand = ThrowMotion.javelinFollow(u);
         float down = ThrowMotion.fistDrop(u);
         if (down < 1.0F) {
            float d = -1.2F * down;
            float[] shift = lean(p0, end, side);
            shift[0] += side * (hand[0] - end[0]) * 0.8F;
            shift[1] += (hand[1] - end[1]) * 0.8F + d;
            shift[2] += (hand[2] - end[2]) * 0.8F;
            armOn(
               player,
               pose,
               buffers,
               light,
               new float[]{side * hand[0], hand[1] - 0.07F, hand[2]},
               1.0F - down,
               new float[]{shift[0], shift[1] - d, shift[2]},
               right,
               false
            );
         }

         float back = ThrowMotion.back(2, u);
         if (!(back <= 0.0F)) {
            if (stack.isEmpty()) {
               bareArm(player, pose, buffers, light, -0.55F * (1.0F - back), right);
            } else {
               float[] rest = ThrowMotion.REST;
               itemAt(player, stack, pose, buffers, light, new float[]{rest[0], rest[1] - 0.6F * (1.0F - back), rest[2], 0.0F, 0.0F}, 0, -1.0F);
            }
         }
      }
   }

   private static void oneHandArm(LocalPlayer player, PoseStack pose, SubmitNodeCollector buffers, int light, float[] grip, float show, boolean right) {
      if (afterDrawsBack) {
         armOn(player, pose, buffers, light, grip, show, NO_SHIFT, right, false);
      } else {
         armOne(player, pose, buffers, light, grip, show, right);
      }
   }

   private static float[] armOn(
      LocalPlayer player, PoseStack pose, SubmitNodeCollector buffers, int light, float[] want, float show, float[] lean, boolean rightModel, boolean other
   ) {
      return armOn(player, pose, buffers, light, want, show, lean, rightModel, other, other ? ThrowMotion.ARM_PIVOT_OTHER : ThrowMotion.ARM_PIVOT);
   }

   private static float[] armOne(LocalPlayer player, PoseStack pose, SubmitNodeCollector buffers, int light, float[] want, float show, boolean rightModel) {
      return armOn(player, pose, buffers, light, want, show, NO_SHIFT, rightModel, false, ThrowMotion.ARM_PIVOT_ONE);
   }

   private static float[] armOn(
      LocalPlayer player,
      PoseStack pose,
      SubmitNodeCollector buffers,
      int light,
      float[] want,
      float show,
      float[] lean,
      boolean rightModel,
      boolean other,
      float[] base
   ) {
      if (show <= 0.01F) {
         return NO_SHIFT;
      } else {
         float[] f = ThrowMotion.rigid(want, show, lean, rightModel != other ? 1.0F : -1.0F, base);
         if (!player.isInvisible()) {
            Quaternionf turn = new Quaternionf().setFromNormalized(new Matrix3f(f[9], f[10], f[11], f[3], f[4], f[5], f[6], f[7], f[8]));
            float size = 0.8F;
            pose.pushPose();
            pose.translate(f[0], f[1], f[2]);
            pose.rotate(turn);
            pose.scale(size, size, size);
            pose.translate((rightModel ? 6.0F : -6.0F) / 16.0F, -0.75F, 0.0F);
            pose.translate((rightModel ? -5.0F : 5.0F) / 16.0F, 0.125F, 0.0F);
            pose.rotate(Axis.ZP.rotation(rightModel ? -0.1F : 0.1F));
            pose.translate((rightModel ? 5.0F : -5.0F) / 16.0F, -0.125F, 0.0F);
            plainArm(player, pose, buffers, light, rightModel);
            pose.popPose();
         }

         return ThrowMotion.shiftOf(f);
      }
   }

   private static void heavyAt(LocalPlayer player, ItemStack stack, PoseStack pose, SubmitNodeCollector buffers, int light, float[] h, float arms) {
      boolean right = player.getMainArm() == HumanoidArm.RIGHT;
      float side = right ? 1.0F : -1.0F;
      float show = h[9];
      if (h[10] > 0.0F && !stack.isEmpty()) {
         float[] r = ThrowMotion.REST;
         float[] rest = ThrowMotion.gripOf(new float[]{r[0], r[1], r[2], 0.0F, 0.0F}, side, false);
         float[] w = ThrowMotion.REST_WAY;
         heavyItem(
            player,
            stack,
            pose,
            buffers,
            light,
            new float[]{lerp(rest[0], h[0], show), lerp(rest[1], h[1], show), lerp(rest[2], h[2], show)},
            new float[]{lerp(side * w[0], h[3], show), lerp(w[1], h[4], show), lerp(w[2], h[5], show)}
         );
      }

      if (arms > 0.01F) {
         armOn(player, pose, buffers, light, new float[]{h[0], h[1], h[2]}, show * arms, NO_SHIFT, right, false);
         armOn(player, pose, buffers, light, new float[]{h[6], h[7], h[8]}, show * arms, NO_SHIFT, !right, true);
      }
   }

   private static void heavyItem(LocalPlayer player, ItemStack stack, PoseStack pose, SubmitNodeCollector buffers, int light, float[] at, float[] way) {
      Vector3f z = new Vector3f(way[0], way[1], way[2]);
      if (!(z.lengthSquared() < 1.0E-6F)) {
         z.normalize();
         Vector3f y = new Vector3f(z).cross(new Vector3f(-at[0], -at[1], -at[2]));
         if (y.lengthSquared() < 1.0E-6F) {
            y.set(1.0F, 0.0F, 0.0F).cross(z);
         }

         y.normalize();
         Vector3f x = new Vector3f(y).cross(z).normalize();
         pose.pushPose();
         pose.translate(at[0], at[1], at[2]);
         pose.rotate(new Quaternionf().setFromNormalized(new Matrix3f(x.x, x.y, x.z, y.x, y.y, y.z, z.x, z.y, z.z)));
         JavelinHold.draw(stack, pose, buffers, light, 0.72F, player, 0.15F);
         pose.popPose();
      }
   }

   private static void heavyAfter(
      LocalPlayer player, ItemStack stack, PoseStack pose, SubmitNodeCollector buffers, int light, float u, float side, boolean right
   ) {
      heavyAt(player, afterStack, pose, buffers, light, ThrowMotion.heave(1.0F, u, 0.0F, side), 1.0F - ThrowMotion.smooth((u - 6.0F) / 3.0F));
      float back = ThrowMotion.back(3, u);
      if (!(back <= 0.0F)) {
         if (stack.isEmpty()) {
            if (back > 0.5F) {
               bareArm(player, pose, buffers, light, -0.55F * (1.0F - ThrowMotion.smooth(back * 2.0F - 1.0F)), right);
            }
         } else {
            float[] rest = ThrowMotion.REST;
            itemAt(player, stack, pose, buffers, light, new float[]{rest[0], rest[1] - 0.6F * (1.0F - back), rest[2], 0.0F, 0.0F}, 0, -1.0F);
         }
      }
   }

   static float[] spearGrip(float pull) {
      LocalPlayer player = Minecraft.getInstance().player;
      return ThrowMotion.spearGrip(pull, player != null && player.getMainArm() == HumanoidArm.LEFT ? -1.0F : 1.0F);
   }

   static void armOnDrawnBack(LocalPlayer player, PoseStack pose, SubmitNodeCollector buffers, int light, float partial) {
      float k = power(partial);
      float[] g = spearGrip(Math.min(1.0F, k));
      armOn(player, pose, buffers, light, g, 1.0F - ThrowMotion.reach(k) / 0.55F, NO_SHIFT, player.getMainArm() == HumanoidArm.RIGHT, false);
   }

   private static void bareArm(LocalPlayer player, PoseStack pose, SubmitNodeCollector buffers, int light, float dy, boolean rightModel) {
      if (!player.isInvisible()) {
         float f = rightModel ? 1.0F : -1.0F;
         pose.pushPose();
         pose.translate(0.0F, dy, 0.0F);
         pose.translate(f * 0.64F, -0.6F, -0.72F);
         pose.rotate(Axis.YP.rotationDegrees(f * 45.0F));
         pose.translate(f * -1.0F, 3.6F, 3.5F);
         pose.rotate(Axis.ZP.rotationDegrees(f * 120.0F));
         pose.rotate(Axis.XP.rotationDegrees(200.0F));
         pose.rotate(Axis.YP.rotationDegrees(f * -135.0F));
         pose.translate(f * 5.6F, 0.0F, 0.0F);
         plainArm(player, pose, buffers, light, rightModel);
         pose.popPose();
      }
   }

   private static void plainArm(LocalPlayer player, PoseStack pose, SubmitNodeCollector buffers, int light, boolean rightModel) {
      AvatarRenderer<AbstractClientPlayer> renderer = (AvatarRenderer<AbstractClientPlayer>)Minecraft.getInstance()
         .getEntityRenderDispatcher()
         .getRenderer(player);
      Identifier skin = player.getSkin().body().texturePath();
      if (rightModel) {
         renderer.renderRightHand(pose, buffers, light, skin, true);
      } else {
         renderer.renderLeftHand(pose, buffers, light, skin, true);
      }
   }

}
