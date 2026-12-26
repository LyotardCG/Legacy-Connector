package org.kylebeep.legacyconnector.core;

/** A hosted legacy block whose collision boxes are only known in a world, so that they may reach outside its cell (a fence or wall 1.5 high). */
public interface BeyondCell {
    /** Asked by {@code LargeCollisionShapeHookMixin} for {@code hasLargeCollisionShape}: true makes movement ask for the block's shape from the cells around it. */
    boolean mayCollideBeyondCell();
}
