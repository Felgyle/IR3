package com.felgyle.ir.client.trident;

import net.minecraft.client.model.HumanoidModel.ArmPose;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.SwingAnimationType;
import net.minecraft.world.item.component.SwingAnimation;

/**
 * Better Tridents melee jab visuals: holds Tridents in the Spear pose and performs a stab thrust in 1st person.
 */
public final class TridentMeleeJabHandler {
	public static final float HOLD_UP_OFFSET = 0.2F;
	public static final float JAB_FORWARD_OFFSET = 0.5F;

	private TridentMeleeJabHandler() {
	}

	public static void onExtractRenderState(final Entity entity, final EntityRenderState renderState, final float partialTick) {
		if (entity instanceof Player player && renderState instanceof AvatarRenderState avatarRenderState) {
			if (isMeleeJabItem(player.getMainHandItem())) {
				if (!player.isAutoSpinAttack() && (!player.isUsingItem() || player.getUsedItemHand() != InteractionHand.MAIN_HAND)) {
					if (player.getMainArm() == HumanoidArm.RIGHT) {
						avatarRenderState.rightArmPose = ArmPose.SPEAR;
					} else {
						avatarRenderState.leftArmPose = ArmPose.SPEAR;
					}
				}
			}
		}
	}

	public static boolean isMeleeJabItem(final ItemStack itemStack) {
		if (!itemStack.is(Items.TRIDENT)) {
			return false;
		}
		SwingAnimation attackAnimation = itemStack.get(DataComponents.ATTACK_ANIMATION);
		return attackAnimation != null && attackAnimation.type() == SwingAnimationType.STAB;
	}
}
