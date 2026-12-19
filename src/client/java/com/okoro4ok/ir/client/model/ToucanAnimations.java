package com.okoro4ok.ir.client.model;

import net.minecraft.client.animation.AnimationChannel;
import net.minecraft.client.animation.AnimationDefinition;
import net.minecraft.client.animation.Keyframe;
import net.minecraft.client.animation.KeyframeAnimations;

public final class ToucanAnimations {
    private ToucanAnimations() {}

    public static final AnimationDefinition IDLE = AnimationDefinition.Builder.withLength(2.40F)
        .looping()
        .addAnimation("body", new AnimationChannel(AnimationChannel.Targets.POSITION,
            new Keyframe(0.00F, KeyframeAnimations.posVec(0.00F, 0.00F, 0.00F), AnimationChannel.Interpolations.CATMULLROM),
            new Keyframe(1.20F, KeyframeAnimations.posVec(0.00F, -0.15F, 0.00F), AnimationChannel.Interpolations.CATMULLROM),
            new Keyframe(2.40F, KeyframeAnimations.posVec(0.00F, 0.00F, 0.00F), AnimationChannel.Interpolations.CATMULLROM)
        ))
        .addAnimation("body", new AnimationChannel(AnimationChannel.Targets.ROTATION,
            new Keyframe(0.00F, KeyframeAnimations.degreeVec(0.00F, 0.00F, 0.00F), AnimationChannel.Interpolations.CATMULLROM),
            new Keyframe(1.20F, KeyframeAnimations.degreeVec(2.00F, 0.00F, 0.00F), AnimationChannel.Interpolations.CATMULLROM),
            new Keyframe(2.40F, KeyframeAnimations.degreeVec(0.00F, 0.00F, 0.00F), AnimationChannel.Interpolations.CATMULLROM)
        ))
        .addAnimation("head", new AnimationChannel(AnimationChannel.Targets.ROTATION,
            new Keyframe(0.00F, KeyframeAnimations.degreeVec(0.00F, 0.00F, 0.00F), AnimationChannel.Interpolations.CATMULLROM),
            new Keyframe(0.60F, KeyframeAnimations.degreeVec(-4.00F, -14.00F, -3.00F), AnimationChannel.Interpolations.CATMULLROM),
            new Keyframe(1.40F, KeyframeAnimations.degreeVec(3.00F, 12.00F, 3.00F), AnimationChannel.Interpolations.CATMULLROM),
            new Keyframe(2.40F, KeyframeAnimations.degreeVec(0.00F, 0.00F, 0.00F), AnimationChannel.Interpolations.CATMULLROM)
        ))
        .addAnimation("beak_lower", new AnimationChannel(AnimationChannel.Targets.ROTATION,
            new Keyframe(0.00F, KeyframeAnimations.degreeVec(0.00F, 0.00F, 0.00F), AnimationChannel.Interpolations.CATMULLROM),
            new Keyframe(0.70F, KeyframeAnimations.degreeVec(0.00F, 0.00F, 0.00F), AnimationChannel.Interpolations.CATMULLROM),
            new Keyframe(0.90F, KeyframeAnimations.degreeVec(22.00F, 0.00F, 0.00F), AnimationChannel.Interpolations.CATMULLROM),
            new Keyframe(1.15F, KeyframeAnimations.degreeVec(18.00F, 0.00F, 0.00F), AnimationChannel.Interpolations.CATMULLROM),
            new Keyframe(1.38F, KeyframeAnimations.degreeVec(0.00F, 0.00F, 0.00F), AnimationChannel.Interpolations.CATMULLROM),
            new Keyframe(2.40F, KeyframeAnimations.degreeVec(0.00F, 0.00F, 0.00F), AnimationChannel.Interpolations.CATMULLROM)
        ))
        .addAnimation("tail", new AnimationChannel(AnimationChannel.Targets.ROTATION,
            new Keyframe(0.00F, KeyframeAnimations.degreeVec(0.00F, 0.00F, 0.00F), AnimationChannel.Interpolations.CATMULLROM),
            new Keyframe(1.20F, KeyframeAnimations.degreeVec(-8.00F, 0.00F, 0.00F), AnimationChannel.Interpolations.CATMULLROM),
            new Keyframe(2.40F, KeyframeAnimations.degreeVec(0.00F, 0.00F, 0.00F), AnimationChannel.Interpolations.CATMULLROM)
        ))
        .build();

    public static final AnimationDefinition WALK = AnimationDefinition.Builder.withLength(0.32F)
        .looping()
        .addAnimation("body", new AnimationChannel(AnimationChannel.Targets.POSITION,
            new Keyframe(0.00F, KeyframeAnimations.posVec(0.00F, 0.00F, 0.00F), AnimationChannel.Interpolations.CATMULLROM),
            new Keyframe(0.08F, KeyframeAnimations.posVec(0.00F, -0.58F, 0.00F), AnimationChannel.Interpolations.CATMULLROM),
            new Keyframe(0.16F, KeyframeAnimations.posVec(0.00F, 0.00F, 0.00F), AnimationChannel.Interpolations.CATMULLROM),
            new Keyframe(0.24F, KeyframeAnimations.posVec(0.00F, -0.58F, 0.00F), AnimationChannel.Interpolations.CATMULLROM),
            new Keyframe(0.32F, KeyframeAnimations.posVec(0.00F, 0.00F, 0.00F), AnimationChannel.Interpolations.CATMULLROM)
        ))
        .addAnimation("body", new AnimationChannel(AnimationChannel.Targets.ROTATION,
            new Keyframe(0.00F, KeyframeAnimations.degreeVec(4.00F, 0.00F, 7.00F), AnimationChannel.Interpolations.CATMULLROM),
            new Keyframe(0.16F, KeyframeAnimations.degreeVec(4.00F, 0.00F, -7.00F), AnimationChannel.Interpolations.CATMULLROM),
            new Keyframe(0.32F, KeyframeAnimations.degreeVec(4.00F, 0.00F, 7.00F), AnimationChannel.Interpolations.CATMULLROM)
        ))
        .addAnimation("head", new AnimationChannel(AnimationChannel.Targets.ROTATION,
            new Keyframe(0.00F, KeyframeAnimations.degreeVec(-5.00F, -6.00F, -4.00F), AnimationChannel.Interpolations.CATMULLROM),
            new Keyframe(0.16F, KeyframeAnimations.degreeVec(-5.00F, 6.00F, 4.00F), AnimationChannel.Interpolations.CATMULLROM),
            new Keyframe(0.32F, KeyframeAnimations.degreeVec(-5.00F, -6.00F, -4.00F), AnimationChannel.Interpolations.CATMULLROM)
        ))
        .addAnimation("wing_left", new AnimationChannel(AnimationChannel.Targets.ROTATION,
            new Keyframe(0.00F, KeyframeAnimations.degreeVec(0.00F, 0.00F, 12.00F), AnimationChannel.Interpolations.CATMULLROM),
            new Keyframe(0.16F, KeyframeAnimations.degreeVec(0.00F, 0.00F, 2.00F), AnimationChannel.Interpolations.CATMULLROM),
            new Keyframe(0.32F, KeyframeAnimations.degreeVec(0.00F, 0.00F, 12.00F), AnimationChannel.Interpolations.CATMULLROM)
        ))
        .addAnimation("wing_right", new AnimationChannel(AnimationChannel.Targets.ROTATION,
            new Keyframe(0.00F, KeyframeAnimations.degreeVec(0.00F, 0.00F, -2.00F), AnimationChannel.Interpolations.CATMULLROM),
            new Keyframe(0.16F, KeyframeAnimations.degreeVec(0.00F, 0.00F, -12.00F), AnimationChannel.Interpolations.CATMULLROM),
            new Keyframe(0.32F, KeyframeAnimations.degreeVec(0.00F, 0.00F, -2.00F), AnimationChannel.Interpolations.CATMULLROM)
        ))
        .addAnimation("leg_left", new AnimationChannel(AnimationChannel.Targets.POSITION,
            new Keyframe(0.00F, KeyframeAnimations.posVec(0.00F, 0.00F, 0.65F), AnimationChannel.Interpolations.CATMULLROM),
            new Keyframe(0.08F, KeyframeAnimations.posVec(0.00F, -1.10F, -0.50F), AnimationChannel.Interpolations.CATMULLROM),
            new Keyframe(0.16F, KeyframeAnimations.posVec(0.00F, 0.00F, -0.90F), AnimationChannel.Interpolations.CATMULLROM),
            new Keyframe(0.24F, KeyframeAnimations.posVec(0.00F, 0.00F, -0.10F), AnimationChannel.Interpolations.CATMULLROM),
            new Keyframe(0.32F, KeyframeAnimations.posVec(0.00F, 0.00F, 0.65F), AnimationChannel.Interpolations.CATMULLROM)
        ))
        .addAnimation("leg_left", new AnimationChannel(AnimationChannel.Targets.ROTATION,
            new Keyframe(0.00F, KeyframeAnimations.degreeVec(12.00F, 0.00F, 0.00F), AnimationChannel.Interpolations.CATMULLROM),
            new Keyframe(0.08F, KeyframeAnimations.degreeVec(-18.00F, 0.00F, 0.00F), AnimationChannel.Interpolations.CATMULLROM),
            new Keyframe(0.16F, KeyframeAnimations.degreeVec(-8.00F, 0.00F, 0.00F), AnimationChannel.Interpolations.CATMULLROM),
            new Keyframe(0.24F, KeyframeAnimations.degreeVec(6.00F, 0.00F, 0.00F), AnimationChannel.Interpolations.CATMULLROM),
            new Keyframe(0.32F, KeyframeAnimations.degreeVec(12.00F, 0.00F, 0.00F), AnimationChannel.Interpolations.CATMULLROM)
        ))
        .addAnimation("foot_left", new AnimationChannel(AnimationChannel.Targets.ROTATION,
            new Keyframe(0.00F, KeyframeAnimations.degreeVec(-12.00F, 0.00F, 0.00F), AnimationChannel.Interpolations.CATMULLROM),
            new Keyframe(0.08F, KeyframeAnimations.degreeVec(16.00F, 0.00F, 0.00F), AnimationChannel.Interpolations.CATMULLROM),
            new Keyframe(0.16F, KeyframeAnimations.degreeVec(8.00F, 0.00F, 0.00F), AnimationChannel.Interpolations.CATMULLROM),
            new Keyframe(0.24F, KeyframeAnimations.degreeVec(-6.00F, 0.00F, 0.00F), AnimationChannel.Interpolations.CATMULLROM),
            new Keyframe(0.32F, KeyframeAnimations.degreeVec(-12.00F, 0.00F, 0.00F), AnimationChannel.Interpolations.CATMULLROM)
        ))
        .addAnimation("leg_right", new AnimationChannel(AnimationChannel.Targets.POSITION,
            new Keyframe(0.00F, KeyframeAnimations.posVec(0.00F, 0.00F, -0.90F), AnimationChannel.Interpolations.CATMULLROM),
            new Keyframe(0.08F, KeyframeAnimations.posVec(0.00F, 0.00F, -0.10F), AnimationChannel.Interpolations.CATMULLROM),
            new Keyframe(0.16F, KeyframeAnimations.posVec(0.00F, 0.00F, 0.65F), AnimationChannel.Interpolations.CATMULLROM),
            new Keyframe(0.24F, KeyframeAnimations.posVec(0.00F, -1.10F, -0.50F), AnimationChannel.Interpolations.CATMULLROM),
            new Keyframe(0.32F, KeyframeAnimations.posVec(0.00F, 0.00F, -0.90F), AnimationChannel.Interpolations.CATMULLROM)
        ))
        .addAnimation("leg_right", new AnimationChannel(AnimationChannel.Targets.ROTATION,
            new Keyframe(0.00F, KeyframeAnimations.degreeVec(-8.00F, 0.00F, 0.00F), AnimationChannel.Interpolations.CATMULLROM),
            new Keyframe(0.08F, KeyframeAnimations.degreeVec(6.00F, 0.00F, 0.00F), AnimationChannel.Interpolations.CATMULLROM),
            new Keyframe(0.16F, KeyframeAnimations.degreeVec(12.00F, 0.00F, 0.00F), AnimationChannel.Interpolations.CATMULLROM),
            new Keyframe(0.24F, KeyframeAnimations.degreeVec(-18.00F, 0.00F, 0.00F), AnimationChannel.Interpolations.CATMULLROM),
            new Keyframe(0.32F, KeyframeAnimations.degreeVec(-8.00F, 0.00F, 0.00F), AnimationChannel.Interpolations.CATMULLROM)
        ))
        .addAnimation("foot_right", new AnimationChannel(AnimationChannel.Targets.ROTATION,
            new Keyframe(0.00F, KeyframeAnimations.degreeVec(8.00F, 0.00F, 0.00F), AnimationChannel.Interpolations.CATMULLROM),
            new Keyframe(0.08F, KeyframeAnimations.degreeVec(-6.00F, 0.00F, 0.00F), AnimationChannel.Interpolations.CATMULLROM),
            new Keyframe(0.16F, KeyframeAnimations.degreeVec(-12.00F, 0.00F, 0.00F), AnimationChannel.Interpolations.CATMULLROM),
            new Keyframe(0.24F, KeyframeAnimations.degreeVec(16.00F, 0.00F, 0.00F), AnimationChannel.Interpolations.CATMULLROM),
            new Keyframe(0.32F, KeyframeAnimations.degreeVec(8.00F, 0.00F, 0.00F), AnimationChannel.Interpolations.CATMULLROM)
        ))
        .build();

    // Video-accurate wingbeat cycle: v_062 upstroke -> v_068 horizontal spread -> v_063 angled downstroke!
    // (Main flight leg/foot dangle blend is smoothly driven by CritterRenderState.flyAmount in ToucanModel.)
    public static final AnimationDefinition FLY = AnimationDefinition.Builder.withLength(0.28F)
        .looping()
        .addAnimation("body", new AnimationChannel(AnimationChannel.Targets.POSITION,
            new Keyframe(0.00F, KeyframeAnimations.posVec(0.00F, -0.55F, 0.00F), AnimationChannel.Interpolations.CATMULLROM),
            new Keyframe(0.14F, KeyframeAnimations.posVec(0.00F, 0.55F, 0.00F), AnimationChannel.Interpolations.CATMULLROM),
            new Keyframe(0.28F, KeyframeAnimations.posVec(0.00F, -0.55F, 0.00F), AnimationChannel.Interpolations.CATMULLROM)
        ))
        .addAnimation("body", new AnimationChannel(AnimationChannel.Targets.ROTATION,
            new Keyframe(0.00F, KeyframeAnimations.degreeVec(5.00F, 0.00F, 0.00F), AnimationChannel.Interpolations.CATMULLROM),
            new Keyframe(0.14F, KeyframeAnimations.degreeVec(-2.00F, 0.00F, 0.00F), AnimationChannel.Interpolations.CATMULLROM),
            new Keyframe(0.28F, KeyframeAnimations.degreeVec(5.00F, 0.00F, 0.00F), AnimationChannel.Interpolations.CATMULLROM)
        ))
        .addAnimation("head", new AnimationChannel(AnimationChannel.Targets.ROTATION,
            new Keyframe(0.00F, KeyframeAnimations.degreeVec(-5.00F, 0.00F, 0.00F), AnimationChannel.Interpolations.CATMULLROM),
            new Keyframe(0.14F, KeyframeAnimations.degreeVec(2.00F, 0.00F, 0.00F), AnimationChannel.Interpolations.CATMULLROM),
            new Keyframe(0.28F, KeyframeAnimations.degreeVec(-5.00F, 0.00F, 0.00F), AnimationChannel.Interpolations.CATMULLROM)
        ))
        .addAnimation("wing_left", new AnimationChannel(AnimationChannel.Targets.ROTATION,
            new Keyframe(0.00F, KeyframeAnimations.degreeVec(14.00F, -10.00F, 114.00F), AnimationChannel.Interpolations.CATMULLROM),
            new Keyframe(0.07F, KeyframeAnimations.degreeVec(-18.00F, -14.00F, 76.00F), AnimationChannel.Interpolations.CATMULLROM),
            new Keyframe(0.14F, KeyframeAnimations.degreeVec(0.00F, 0.00F, 4.00F), AnimationChannel.Interpolations.CATMULLROM),
            new Keyframe(0.21F, KeyframeAnimations.degreeVec(-18.00F, -14.00F, 76.00F), AnimationChannel.Interpolations.CATMULLROM),
            new Keyframe(0.28F, KeyframeAnimations.degreeVec(14.00F, -10.00F, 114.00F), AnimationChannel.Interpolations.CATMULLROM)
        ))
        .addAnimation("wing_right", new AnimationChannel(AnimationChannel.Targets.ROTATION,
            new Keyframe(0.00F, KeyframeAnimations.degreeVec(14.00F, 10.00F, -114.00F), AnimationChannel.Interpolations.CATMULLROM),
            new Keyframe(0.07F, KeyframeAnimations.degreeVec(-18.00F, 14.00F, -76.00F), AnimationChannel.Interpolations.CATMULLROM),
            new Keyframe(0.14F, KeyframeAnimations.degreeVec(0.00F, 0.00F, -4.00F), AnimationChannel.Interpolations.CATMULLROM),
            new Keyframe(0.21F, KeyframeAnimations.degreeVec(-18.00F, 14.00F, -76.00F), AnimationChannel.Interpolations.CATMULLROM),
            new Keyframe(0.28F, KeyframeAnimations.degreeVec(14.00F, 10.00F, -114.00F), AnimationChannel.Interpolations.CATMULLROM)
        ))
        .addAnimation("tail", new AnimationChannel(AnimationChannel.Targets.ROTATION,
            new Keyframe(0.00F, KeyframeAnimations.degreeVec(-12.00F, 0.00F, 0.00F), AnimationChannel.Interpolations.CATMULLROM),
            new Keyframe(0.14F, KeyframeAnimations.degreeVec(10.00F, 0.00F, 0.00F), AnimationChannel.Interpolations.CATMULLROM),
            new Keyframe(0.28F, KeyframeAnimations.degreeVec(-12.00F, 0.00F, 0.00F), AnimationChannel.Interpolations.CATMULLROM)
        ))
        .addAnimation("leg_left", new AnimationChannel(AnimationChannel.Targets.POSITION,
            new Keyframe(0.00F, KeyframeAnimations.posVec(0.00F, -0.45F, 0.00F), AnimationChannel.Interpolations.CATMULLROM),
            new Keyframe(0.14F, KeyframeAnimations.posVec(0.00F, 0.35F, 0.00F), AnimationChannel.Interpolations.CATMULLROM),
            new Keyframe(0.28F, KeyframeAnimations.posVec(0.00F, -0.45F, 0.00F), AnimationChannel.Interpolations.CATMULLROM)
        ))
        .addAnimation("foot_left", new AnimationChannel(AnimationChannel.Targets.ROTATION,
            new Keyframe(0.00F, KeyframeAnimations.degreeVec(-4.00F, 0.00F, 0.00F), AnimationChannel.Interpolations.CATMULLROM),
            new Keyframe(0.14F, KeyframeAnimations.degreeVec(5.00F, 0.00F, 0.00F), AnimationChannel.Interpolations.CATMULLROM),
            new Keyframe(0.28F, KeyframeAnimations.degreeVec(-4.00F, 0.00F, 0.00F), AnimationChannel.Interpolations.CATMULLROM)
        ))
        .addAnimation("leg_right", new AnimationChannel(AnimationChannel.Targets.POSITION,
            new Keyframe(0.00F, KeyframeAnimations.posVec(0.00F, -0.45F, 0.00F), AnimationChannel.Interpolations.CATMULLROM),
            new Keyframe(0.14F, KeyframeAnimations.posVec(0.00F, 0.35F, 0.00F), AnimationChannel.Interpolations.CATMULLROM),
            new Keyframe(0.28F, KeyframeAnimations.posVec(0.00F, -0.45F, 0.00F), AnimationChannel.Interpolations.CATMULLROM)
        ))
        .addAnimation("foot_right", new AnimationChannel(AnimationChannel.Targets.ROTATION,
            new Keyframe(0.00F, KeyframeAnimations.degreeVec(-4.00F, 0.00F, 0.00F), AnimationChannel.Interpolations.CATMULLROM),
            new Keyframe(0.14F, KeyframeAnimations.degreeVec(5.00F, 0.00F, 0.00F), AnimationChannel.Interpolations.CATMULLROM),
            new Keyframe(0.28F, KeyframeAnimations.degreeVec(-4.00F, 0.00F, 0.00F), AnimationChannel.Interpolations.CATMULLROM)
        ))
        .build();

}
