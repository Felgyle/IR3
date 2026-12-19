package com.okoro4ok.ir.client.renderer.state;

import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.world.entity.AnimationState;

/**
 * Render state carrying idle, flight, wall-climbing, swimming, curling, variant, and pounce animation state for ambient critters.
 */
public class CritterRenderState extends LivingEntityRenderState {
	public final AnimationState idleAnimationState = new AnimationState();
	public final AnimationState flyAnimationState = new AnimationState();
	public int entityId;
	public int variant;
	public int animFrame;
	public float flyAmount;
	public float climbAmount;
	public float ceilingAmount;
	public float descendAmount;
	public float climbWallYaw;
	public float climbRollDeg;
	public float climbAnimPos;
	public float climbAnimSpeed;
	// Gecko mouth/pounce & mudskipper blink animation fields
	public float mouthOpen;
	public float pounceCrouch;
	public float pounceWiggle;
	public boolean pouncing;
	public float chewPhase;
	public float leftEyeBlink;
	public float rightEyeBlink;
	// Otter amphibious swim/float/eat/beg/pebble fields
	public float swimAmount;
	public boolean floating;
	public float eatAmount;
	public float begAmount;
	public boolean hasPebble;
	public boolean hasStoredStone;
	public int pebbleVariant;
	public boolean leftHanded;
	// Jumping spider leap & Roly-Poly curl fields
	public float leapAmount;
	public float curlAmount;
}
