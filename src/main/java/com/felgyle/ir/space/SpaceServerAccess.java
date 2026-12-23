package com.felgyle.ir.space;

/**
 * Internal mixin bridge allowing SpaceManager to safely wipe & recreate the ir:space ServerLevel
 * (used by /spaces space wipe).
 */
public interface SpaceServerAccess {
	boolean ir$rebuildSpaceLevel(long newWorldSalt);
}
