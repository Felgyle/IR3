package com.okoro4ok.ir.client.model;

import net.minecraft.client.animation.AnimationChannel;
import net.minecraft.client.animation.AnimationDefinition;
import net.minecraft.client.animation.Keyframe;
import net.minecraft.client.animation.KeyframeAnimations;

public final class GeckoAnimations {
    private GeckoAnimations() {}

    public static final AnimationDefinition IDLE = AnimationDefinition.Builder.withLength(2.40F)
        .looping()
        .addAnimation("body", new AnimationChannel(AnimationChannel.Targets.POSITION,
            new Keyframe(0.00F, KeyframeAnimations.posVec(0.00F, 0.00F, 0.00F), AnimationChannel.Interpolations.CATMULLROM),
            new Keyframe(1.20F, KeyframeAnimations.posVec(0.00F, 0.14F, 0.00F), AnimationChannel.Interpolations.CATMULLROM),
            new Keyframe(2.40F, KeyframeAnimations.posVec(0.00F, 0.00F, 0.00F), AnimationChannel.Interpolations.CATMULLROM)
        ))
        .addAnimation("head", new AnimationChannel(AnimationChannel.Targets.ROTATION,
            new Keyframe(0.00F, KeyframeAnimations.degreeVec(0.00F, 0.00F, 0.00F), AnimationChannel.Interpolations.CATMULLROM),
            new Keyframe(0.60F, KeyframeAnimations.degreeVec(-2.00F, 6.00F, 0.00F), AnimationChannel.Interpolations.CATMULLROM),
            new Keyframe(1.40F, KeyframeAnimations.degreeVec(2.00F, -6.00F, 0.00F), AnimationChannel.Interpolations.CATMULLROM),
            new Keyframe(2.40F, KeyframeAnimations.degreeVec(0.00F, 0.00F, 0.00F), AnimationChannel.Interpolations.CATMULLROM)
        ))
        .addAnimation("tail_base", new AnimationChannel(AnimationChannel.Targets.ROTATION,
            new Keyframe(0.00F, KeyframeAnimations.degreeVec(0.00F, 6.00F, 0.00F), AnimationChannel.Interpolations.CATMULLROM),
            new Keyframe(1.20F, KeyframeAnimations.degreeVec(2.00F, -6.00F, 0.00F), AnimationChannel.Interpolations.CATMULLROM),
            new Keyframe(2.40F, KeyframeAnimations.degreeVec(0.00F, 6.00F, 0.00F), AnimationChannel.Interpolations.CATMULLROM)
        ))
        .addAnimation("tail_tip", new AnimationChannel(AnimationChannel.Targets.ROTATION,
            new Keyframe(0.00F, KeyframeAnimations.degreeVec(0.00F, -8.00F, 0.00F), AnimationChannel.Interpolations.CATMULLROM),
            new Keyframe(0.60F, KeyframeAnimations.degreeVec(3.00F, 6.00F, 0.00F), AnimationChannel.Interpolations.CATMULLROM),
            new Keyframe(1.80F, KeyframeAnimations.degreeVec(3.00F, -10.00F, 0.00F), AnimationChannel.Interpolations.CATMULLROM),
            new Keyframe(2.40F, KeyframeAnimations.degreeVec(0.00F, -8.00F, 0.00F), AnimationChannel.Interpolations.CATMULLROM)
        ))
        .build();

    public static final AnimationDefinition WALK = AnimationDefinition.Builder.withLength(0.38F)
        .looping()
        .addAnimation("body", new AnimationChannel(AnimationChannel.Targets.POSITION,
            new Keyframe(0.00F, KeyframeAnimations.posVec(0.00F, 0.00F, 0.00F), AnimationChannel.Interpolations.CATMULLROM),
            new Keyframe(0.10F, KeyframeAnimations.posVec(0.00F, 0.20F, 0.00F), AnimationChannel.Interpolations.CATMULLROM),
            new Keyframe(0.19F, KeyframeAnimations.posVec(0.00F, 0.00F, 0.00F), AnimationChannel.Interpolations.CATMULLROM),
            new Keyframe(0.28F, KeyframeAnimations.posVec(0.00F, 0.20F, 0.00F), AnimationChannel.Interpolations.CATMULLROM),
            new Keyframe(0.38F, KeyframeAnimations.posVec(0.00F, 0.00F, 0.00F), AnimationChannel.Interpolations.CATMULLROM)
        ))
        .addAnimation("body", new AnimationChannel(AnimationChannel.Targets.ROTATION,
            new Keyframe(0.00F, KeyframeAnimations.degreeVec(0.00F, 10.00F, 0.00F), AnimationChannel.Interpolations.CATMULLROM),
            new Keyframe(0.19F, KeyframeAnimations.degreeVec(0.00F, -10.00F, 0.00F), AnimationChannel.Interpolations.CATMULLROM),
            new Keyframe(0.38F, KeyframeAnimations.degreeVec(0.00F, 10.00F, 0.00F), AnimationChannel.Interpolations.CATMULLROM)
        ))
        .addAnimation("head", new AnimationChannel(AnimationChannel.Targets.ROTATION,
            new Keyframe(0.00F, KeyframeAnimations.degreeVec(-2.00F, -8.00F, 0.00F), AnimationChannel.Interpolations.CATMULLROM),
            new Keyframe(0.19F, KeyframeAnimations.degreeVec(2.00F, 8.00F, 0.00F), AnimationChannel.Interpolations.CATMULLROM),
            new Keyframe(0.38F, KeyframeAnimations.degreeVec(-2.00F, -8.00F, 0.00F), AnimationChannel.Interpolations.CATMULLROM)
        ))
        .addAnimation("tail_base", new AnimationChannel(AnimationChannel.Targets.ROTATION,
            new Keyframe(0.00F, KeyframeAnimations.degreeVec(0.00F, -20.00F, 0.00F), AnimationChannel.Interpolations.CATMULLROM),
            new Keyframe(0.19F, KeyframeAnimations.degreeVec(0.00F, 20.00F, 0.00F), AnimationChannel.Interpolations.CATMULLROM),
            new Keyframe(0.38F, KeyframeAnimations.degreeVec(0.00F, -20.00F, 0.00F), AnimationChannel.Interpolations.CATMULLROM)
        ))
        .addAnimation("tail_tip", new AnimationChannel(AnimationChannel.Targets.ROTATION,
            new Keyframe(0.00F, KeyframeAnimations.degreeVec(3.00F, 24.00F, 0.00F), AnimationChannel.Interpolations.CATMULLROM),
            new Keyframe(0.19F, KeyframeAnimations.degreeVec(3.00F, -24.00F, 0.00F), AnimationChannel.Interpolations.CATMULLROM),
            new Keyframe(0.38F, KeyframeAnimations.degreeVec(3.00F, 24.00F, 0.00F), AnimationChannel.Interpolations.CATMULLROM)
        ))
        .addAnimation("leg_front_left", new AnimationChannel(AnimationChannel.Targets.ROTATION,
            new Keyframe(0.00F, KeyframeAnimations.degreeVec(0.00F, 40.00F, 0.00F), AnimationChannel.Interpolations.CATMULLROM),
            new Keyframe(0.10F, KeyframeAnimations.degreeVec(0.00F, 0.00F, 32.00F), AnimationChannel.Interpolations.CATMULLROM),
            new Keyframe(0.19F, KeyframeAnimations.degreeVec(0.00F, -40.00F, 0.00F), AnimationChannel.Interpolations.CATMULLROM),
            new Keyframe(0.28F, KeyframeAnimations.degreeVec(0.00F, 0.00F, 0.00F), AnimationChannel.Interpolations.CATMULLROM),
            new Keyframe(0.38F, KeyframeAnimations.degreeVec(0.00F, 40.00F, 0.00F), AnimationChannel.Interpolations.CATMULLROM)
        ))
        .addAnimation("leg_back_right", new AnimationChannel(AnimationChannel.Targets.ROTATION,
            new Keyframe(0.00F, KeyframeAnimations.degreeVec(0.00F, -40.00F, 0.00F), AnimationChannel.Interpolations.CATMULLROM),
            new Keyframe(0.10F, KeyframeAnimations.degreeVec(0.00F, 0.00F, -32.00F), AnimationChannel.Interpolations.CATMULLROM),
            new Keyframe(0.19F, KeyframeAnimations.degreeVec(0.00F, 40.00F, 0.00F), AnimationChannel.Interpolations.CATMULLROM),
            new Keyframe(0.28F, KeyframeAnimations.degreeVec(0.00F, 0.00F, 0.00F), AnimationChannel.Interpolations.CATMULLROM),
            new Keyframe(0.38F, KeyframeAnimations.degreeVec(0.00F, -40.00F, 0.00F), AnimationChannel.Interpolations.CATMULLROM)
        ))
        .addAnimation("leg_front_right", new AnimationChannel(AnimationChannel.Targets.ROTATION,
            new Keyframe(0.00F, KeyframeAnimations.degreeVec(0.00F, 40.00F, 0.00F), AnimationChannel.Interpolations.CATMULLROM),
            new Keyframe(0.10F, KeyframeAnimations.degreeVec(0.00F, 0.00F, 0.00F), AnimationChannel.Interpolations.CATMULLROM),
            new Keyframe(0.19F, KeyframeAnimations.degreeVec(0.00F, -40.00F, 0.00F), AnimationChannel.Interpolations.CATMULLROM),
            new Keyframe(0.28F, KeyframeAnimations.degreeVec(0.00F, 0.00F, -32.00F), AnimationChannel.Interpolations.CATMULLROM),
            new Keyframe(0.38F, KeyframeAnimations.degreeVec(0.00F, 40.00F, 0.00F), AnimationChannel.Interpolations.CATMULLROM)
        ))
        .addAnimation("leg_back_left", new AnimationChannel(AnimationChannel.Targets.ROTATION,
            new Keyframe(0.00F, KeyframeAnimations.degreeVec(0.00F, -40.00F, 0.00F), AnimationChannel.Interpolations.CATMULLROM),
            new Keyframe(0.10F, KeyframeAnimations.degreeVec(0.00F, 0.00F, 0.00F), AnimationChannel.Interpolations.CATMULLROM),
            new Keyframe(0.19F, KeyframeAnimations.degreeVec(0.00F, 40.00F, 0.00F), AnimationChannel.Interpolations.CATMULLROM),
            new Keyframe(0.28F, KeyframeAnimations.degreeVec(0.00F, 0.00F, 32.00F), AnimationChannel.Interpolations.CATMULLROM),
            new Keyframe(0.38F, KeyframeAnimations.degreeVec(0.00F, -40.00F, 0.00F), AnimationChannel.Interpolations.CATMULLROM)
        ))
        .build();

    public static final AnimationDefinition CLIMB = AnimationDefinition.Builder.withLength(0.44F)
        .looping()
        .addAnimation("body", new AnimationChannel(AnimationChannel.Targets.POSITION,
            new Keyframe(0.00F, KeyframeAnimations.posVec(0.00F, 0.35F, 0.00F), AnimationChannel.Interpolations.CATMULLROM),
            new Keyframe(0.11F, KeyframeAnimations.posVec(0.25F, 0.25F, 0.00F), AnimationChannel.Interpolations.CATMULLROM),
            new Keyframe(0.22F, KeyframeAnimations.posVec(0.00F, 0.35F, 0.00F), AnimationChannel.Interpolations.CATMULLROM),
            new Keyframe(0.33F, KeyframeAnimations.posVec(-0.25F, 0.25F, 0.00F), AnimationChannel.Interpolations.CATMULLROM),
            new Keyframe(0.44F, KeyframeAnimations.posVec(0.00F, 0.35F, 0.00F), AnimationChannel.Interpolations.CATMULLROM)
        ))
        .addAnimation("body", new AnimationChannel(AnimationChannel.Targets.ROTATION,
            new Keyframe(0.00F, KeyframeAnimations.degreeVec(0.00F, 14.00F, 0.00F), AnimationChannel.Interpolations.CATMULLROM),
            new Keyframe(0.22F, KeyframeAnimations.degreeVec(0.00F, -14.00F, 0.00F), AnimationChannel.Interpolations.CATMULLROM),
            new Keyframe(0.44F, KeyframeAnimations.degreeVec(0.00F, 14.00F, 0.00F), AnimationChannel.Interpolations.CATMULLROM)
        ))
        .addAnimation("head", new AnimationChannel(AnimationChannel.Targets.ROTATION,
            new Keyframe(0.00F, KeyframeAnimations.degreeVec(0.00F, -12.00F, 0.00F), AnimationChannel.Interpolations.CATMULLROM),
            new Keyframe(0.22F, KeyframeAnimations.degreeVec(0.00F, 12.00F, 0.00F), AnimationChannel.Interpolations.CATMULLROM),
            new Keyframe(0.44F, KeyframeAnimations.degreeVec(0.00F, -12.00F, 0.00F), AnimationChannel.Interpolations.CATMULLROM)
        ))
        .addAnimation("tail_base", new AnimationChannel(AnimationChannel.Targets.ROTATION,
            new Keyframe(0.00F, KeyframeAnimations.degreeVec(-6.00F, -22.00F, 0.00F), AnimationChannel.Interpolations.CATMULLROM),
            new Keyframe(0.22F, KeyframeAnimations.degreeVec(-6.00F, 22.00F, 0.00F), AnimationChannel.Interpolations.CATMULLROM),
            new Keyframe(0.44F, KeyframeAnimations.degreeVec(-6.00F, -22.00F, 0.00F), AnimationChannel.Interpolations.CATMULLROM)
        ))
        .addAnimation("tail_tip", new AnimationChannel(AnimationChannel.Targets.ROTATION,
            new Keyframe(0.00F, KeyframeAnimations.degreeVec(-6.00F, 26.00F, 0.00F), AnimationChannel.Interpolations.CATMULLROM),
            new Keyframe(0.22F, KeyframeAnimations.degreeVec(-6.00F, -26.00F, 0.00F), AnimationChannel.Interpolations.CATMULLROM),
            new Keyframe(0.44F, KeyframeAnimations.degreeVec(-6.00F, 26.00F, 0.00F), AnimationChannel.Interpolations.CATMULLROM)
        ))
        .addAnimation("leg_front_left", new AnimationChannel(AnimationChannel.Targets.ROTATION,
            new Keyframe(0.00F, KeyframeAnimations.degreeVec(0.00F, 50.00F, 0.00F), AnimationChannel.Interpolations.CATMULLROM),
            new Keyframe(0.11F, KeyframeAnimations.degreeVec(0.00F, 5.00F, 28.00F), AnimationChannel.Interpolations.CATMULLROM),
            new Keyframe(0.22F, KeyframeAnimations.degreeVec(0.00F, -48.00F, 0.00F), AnimationChannel.Interpolations.CATMULLROM),
            new Keyframe(0.33F, KeyframeAnimations.degreeVec(0.00F, 0.00F, -6.00F), AnimationChannel.Interpolations.CATMULLROM),
            new Keyframe(0.44F, KeyframeAnimations.degreeVec(0.00F, 50.00F, 0.00F), AnimationChannel.Interpolations.CATMULLROM)
        ))
        .addAnimation("leg_back_right", new AnimationChannel(AnimationChannel.Targets.ROTATION,
            new Keyframe(0.00F, KeyframeAnimations.degreeVec(0.00F, -48.00F, 0.00F), AnimationChannel.Interpolations.CATMULLROM),
            new Keyframe(0.11F, KeyframeAnimations.degreeVec(0.00F, -5.00F, -28.00F), AnimationChannel.Interpolations.CATMULLROM),
            new Keyframe(0.22F, KeyframeAnimations.degreeVec(0.00F, 50.00F, 0.00F), AnimationChannel.Interpolations.CATMULLROM),
            new Keyframe(0.33F, KeyframeAnimations.degreeVec(0.00F, 0.00F, 6.00F), AnimationChannel.Interpolations.CATMULLROM),
            new Keyframe(0.44F, KeyframeAnimations.degreeVec(0.00F, -48.00F, 0.00F), AnimationChannel.Interpolations.CATMULLROM)
        ))
        .addAnimation("leg_front_right", new AnimationChannel(AnimationChannel.Targets.ROTATION,
            new Keyframe(0.00F, KeyframeAnimations.degreeVec(0.00F, 48.00F, 0.00F), AnimationChannel.Interpolations.CATMULLROM),
            new Keyframe(0.11F, KeyframeAnimations.degreeVec(0.00F, 0.00F, 6.00F), AnimationChannel.Interpolations.CATMULLROM),
            new Keyframe(0.22F, KeyframeAnimations.degreeVec(0.00F, -50.00F, 0.00F), AnimationChannel.Interpolations.CATMULLROM),
            new Keyframe(0.33F, KeyframeAnimations.degreeVec(0.00F, -5.00F, -28.00F), AnimationChannel.Interpolations.CATMULLROM),
            new Keyframe(0.44F, KeyframeAnimations.degreeVec(0.00F, 48.00F, 0.00F), AnimationChannel.Interpolations.CATMULLROM)
        ))
        .addAnimation("leg_back_left", new AnimationChannel(AnimationChannel.Targets.ROTATION,
            new Keyframe(0.00F, KeyframeAnimations.degreeVec(0.00F, -50.00F, 0.00F), AnimationChannel.Interpolations.CATMULLROM),
            new Keyframe(0.11F, KeyframeAnimations.degreeVec(0.00F, 0.00F, -6.00F), AnimationChannel.Interpolations.CATMULLROM),
            new Keyframe(0.22F, KeyframeAnimations.degreeVec(0.00F, 48.00F, 0.00F), AnimationChannel.Interpolations.CATMULLROM),
            new Keyframe(0.33F, KeyframeAnimations.degreeVec(0.00F, 5.00F, 28.00F), AnimationChannel.Interpolations.CATMULLROM),
            new Keyframe(0.44F, KeyframeAnimations.degreeVec(0.00F, -50.00F, 0.00F), AnimationChannel.Interpolations.CATMULLROM)
        ))
        .build();

}
