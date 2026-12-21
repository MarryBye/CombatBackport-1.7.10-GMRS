package com.marrybye.combatbackport.combat;

import net.minecraft.entity.Entity;

/**
 * Internal access to the player's horizontal movement over the last server tick. Server packet handling resets
 * {@code prevPosX}/{@code prevPosZ} to {@code posX}/{@code posZ} every tick, so the sweep speed check cannot use
 * vanilla's position delta.
 */
public interface MovementAccess {

    double combatbackport$getLastHorizontalMoveSq();

    void combatbackport$resetMovementTracking();

    static double getLastHorizontalMoveSq(Entity entity) {
        if (entity instanceof MovementAccess) {
            return ((MovementAccess) entity).combatbackport$getLastHorizontalMoveSq();
        }
        double dx = entity.posX - entity.prevPosX;
        double dz = entity.posZ - entity.prevPosZ;
        return dx * dx + dz * dz;
    }

    static void resetMovementTracking(Entity entity) {
        if (entity instanceof MovementAccess) {
            ((MovementAccess) entity).combatbackport$resetMovementTracking();
        }
    }
}
