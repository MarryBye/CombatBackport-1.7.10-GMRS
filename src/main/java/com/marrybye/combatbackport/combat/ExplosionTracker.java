package com.marrybye.combatbackport.combat;

import net.minecraft.world.Explosion;

/**
 * Remembers which explosion is currently dealing damage. 1.7.10 explosion damage sources carry no position, but 26.4
 * shields only block an explosion that is in front of the player.
 */
public final class ExplosionTracker {

    private static final ThreadLocal<Explosion> CURRENT = new ThreadLocal<Explosion>();

    private ExplosionTracker() {}

    public static Explosion getCurrent() {
        return CURRENT.get();
    }

    public static void setCurrent(Explosion explosion) {
        if (explosion == null) {
            CURRENT.remove();
        } else {
            CURRENT.set(explosion);
        }
    }
}
