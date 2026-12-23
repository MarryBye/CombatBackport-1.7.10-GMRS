package com.marrybye.combatbackport.compat;

/**
 * Per-attack scratch state shared between the Tinkers' Construct mixin hooks. In singleplayer the client and the server
 * both run the attack code on their own threads, so every thread has its own state.
 */
public final class TiCAttackContext {

    private static final ThreadLocal<TiCAttackContext> CURRENT = ThreadLocal.withInitial(TiCAttackContext::new);

    public float charge = 1.0F;
    public float baseDamage = 0.0F;
    public boolean attempted = false;
    public boolean succeeded = false;
    /** Sprint state at the moment of the hit; Tinkers' Construct stops the sprint before the attack method returns. */
    public boolean sprinting = false;

    private TiCAttackContext() {}

    public static TiCAttackContext get() {
        return CURRENT.get();
    }
}
