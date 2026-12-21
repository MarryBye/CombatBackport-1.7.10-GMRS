package com.marrybye.combatbackport.client;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Client-side cache of the synchronized shield blocking state of remote players.
 * hand: 1 = main hand, 2 = offhand.
 */
@cpw.mods.fml.relauncher.SideOnly(cpw.mods.fml.relauncher.Side.CLIENT)
public final class ClientShieldTracker {

    private static final Map<Integer, Integer> HAND_BY_ENTITY = new ConcurrentHashMap<>();

    private ClientShieldTracker() {}

    public static void setState(int entityId, int hand, boolean blocking) {
        if (!blocking || hand <= 0) {
            HAND_BY_ENTITY.remove(entityId);
        } else {
            HAND_BY_ENTITY.put(entityId, hand);
        }
    }

    public static void prune(net.minecraft.world.World world) {
        if (world == null) {
            HAND_BY_ENTITY.clear();
            return;
        }
        for (Integer entityId : HAND_BY_ENTITY.keySet()) {
            net.minecraft.entity.Entity entity = world.getEntityByID(entityId);
            if (entity == null || entity.isDead) {
                HAND_BY_ENTITY.remove(entityId);
            }
        }
    }

    public static int getHand(int entityId) {
        Integer hand = HAND_BY_ENTITY.get(entityId);
        return hand != null ? hand : 0;
    }

    public static boolean isBlocking(int entityId) {
        return getHand(entityId) != 0;
    }

    public static void clear() {
        HAND_BY_ENTITY.clear();
    }
}
