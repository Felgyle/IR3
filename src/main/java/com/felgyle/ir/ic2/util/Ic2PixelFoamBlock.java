package com.felgyle.ir.ic2.util;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;

/**
 * IC2 Classic Pixel Foam block: decorative reinforced foam with 12 switchable iconic pixel-art motifs
 * (IC2 logo, Nuclear, Bolt, Heart, Crown, Fire, Triforce, Portal, Rose, Half-Life, Muffin Button, Greg)
 * cycled via Right-Click with the IC2 Painter!
 */
public class Ic2PixelFoamBlock extends Block {
	public static final int PATTERN_COUNT = 12;
	public static final IntegerProperty PATTERN = IntegerProperty.create("pattern", 0, PATTERN_COUNT - 1);

	public Ic2PixelFoamBlock(final BlockBehaviour.Properties properties) {
		super(properties);
		this.registerDefaultState(this.stateDefinition.any().setValue(PATTERN, 0));
	}

	@Override
	protected void createBlockStateDefinition(final StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(PATTERN);
	}
}
