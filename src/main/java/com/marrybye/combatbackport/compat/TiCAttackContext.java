package com.marrybye.combatbackport.compat;

/**
 * Per-attack scratch state shared between the Tinkers' Construct mixin hooks. Server attacks run sequentially on the
 * world thread, so simple fields are sufficient; they are reset at the start of every attack.
 */
public final class TiCAttackContext {

    public static float charge = 1.0F;
    public static float baseDamage = 0.0F;
    public static boolean attempted = false;
    public static boolean succeeded = false;

    private TiCAttackContext() {}
}
