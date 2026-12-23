package com.marrybye.combatbackport.combat;

/**
 * Internal per-player state driven by the server tick.
 *
 * <p>
 * In 1.7.10 the server runs {@code EntityPlayer#onUpdate} once per received movement packet, so every timer advanced
 * there can be sped up by a client that sends extra packets. The server clock advances these timers instead.
 */
public interface ServerTickAccess {

    /**
     * Advances the attack, shield and hunger timers. Called exactly once per server tick.
     *
     * @param elapsedTicks combat ticks that passed in real time, see {@link ServerClock#advance()}
     */
    void combatbackport$serverTick(int elapsedTicks);

    /**
     * Consumes one hunger update. The small reserve only absorbs network jitter.
     *
     * @return false when the client has already used up the updates granted by the server clock
     */
    boolean combatbackport$consumeFoodTick();

    /**
     * Charge for damage that bypasses the vanilla attack method. Every target hit in the same tick shares one value, so
     * a modded area attack is not reduced to the minimum charge after its first target.
     */
    float combatbackport$getFallbackCharge();
}
