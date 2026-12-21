package com.marrybye.combatbackport.combat;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.block.BlockLeavesBase;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.MathHelper;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;

import com.marrybye.combatbackport.Config;

import cpw.mods.fml.common.registry.GameRegistry;

public final class SwingThroughGrassHelper {

    private SwingThroughGrassHelper() {}

    public static boolean isPassableForSwing(World world, int x, int y, int z, Block block) {
        if (world == null || block == null) {
            return false;
        }
        if (block.getMaterial() != null && block.getMaterial()
            .isLiquid()) {
            return false;
        }
        String regName = getBlockRegistryName(block);
        if (regName != null && Config.swingThroughCustomBlocks != null) {
            for (String entry : Config.swingThroughCustomBlocks) {
                if (entry != null && entry.trim()
                    .equalsIgnoreCase(regName)) {
                    return true;
                }
            }
        }
        if (block instanceof BlockLeavesBase) {
            return Config.swingThroughLeaves;
        }
        if (block instanceof net.minecraft.block.BlockWeb) {
            return true;
        }
        List<AxisAlignedBB> collisionBoxes = getCollisionBoxes(world, x, y, z, block);
        return collisionBoxes.isEmpty();
    }

    private static List<AxisAlignedBB> getCollisionBoxes(World world, int x, int y, int z, Block block) {
        List<AxisAlignedBB> boxes = new ArrayList<AxisAlignedBB>();
        AxisAlignedBB mask = AxisAlignedBB.getBoundingBox(x - 1.0D, y - 1.0D, z - 1.0D, x + 2.0D, y + 2.0D, z + 2.0D);
        block.addCollisionBoxesToList(world, x, y, z, mask, boxes, null);
        return boxes;
    }

    private static String getBlockRegistryName(Block block) {
        try {
            GameRegistry.UniqueIdentifier id = GameRegistry.findUniqueIdentifierFor(block);
            if (id != null) {
                return id.modId + ":" + id.name;
            }
        } catch (Throwable ignored) {}
        try {
            return Block.blockRegistry.getNameForObject(block);
        } catch (Throwable ignored) {
            return null;
        }
    }

    /**
     * Voxel DDA ray trace that skips passable swing-through blocks and stops at the first solid collision box.
     *
     * @return distance from start to the first solid block hit, or the full ray length when no solid block is hit
     */
    public static double rayTraceSolidDistance(World world, Vec3 start, Vec3 end) {
        if (world == null || start == null || end == null) {
            return 0.0D;
        }
        double dx = end.xCoord - start.xCoord;
        double dy = end.yCoord - start.yCoord;
        double dz = end.zCoord - start.zCoord;
        double fullLength = Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (fullLength <= 1.0E-7D) {
            return 0.0D;
        }
        double dirX = dx / fullLength;
        double dirY = dy / fullLength;
        double dirZ = dz / fullLength;

        int x = MathHelper.floor_double(start.xCoord);
        int y = MathHelper.floor_double(start.yCoord);
        int z = MathHelper.floor_double(start.zCoord);

        int stepX = dirX > 1.0E-7D ? 1 : (dirX < -1.0E-7D ? -1 : 0);
        int stepY = dirY > 1.0E-7D ? 1 : (dirY < -1.0E-7D ? -1 : 0);
        int stepZ = dirZ > 1.0E-7D ? 1 : (dirZ < -1.0E-7D ? -1 : 0);

        double tDeltaX = stepX == 0 ? Double.MAX_VALUE : Math.abs(1.0D / dirX);
        double tDeltaY = stepY == 0 ? Double.MAX_VALUE : Math.abs(1.0D / dirY);
        double tDeltaZ = stepZ == 0 ? Double.MAX_VALUE : Math.abs(1.0D / dirZ);

        double tMaxX = stepX == 0 ? Double.MAX_VALUE
            : (stepX > 0 ? (x + 1.0D - start.xCoord) / dirX : (x - start.xCoord) / dirX);
        double tMaxY = stepY == 0 ? Double.MAX_VALUE
            : (stepY > 0 ? (y + 1.0D - start.yCoord) / dirY : (y - start.yCoord) / dirY);
        double tMaxZ = stepZ == 0 ? Double.MAX_VALUE
            : (stepZ > 0 ? (z + 1.0D - start.zCoord) / dirZ : (z - start.zCoord) / dirZ);

        double currentT = 0.0D;
        for (int iterations = 0; iterations < 512 && currentT <= fullLength + 1.0E-6D; iterations++) {
            if (y >= 0 && y <= 255) {
                Block block;
                if (world.blockExists(x, y, z)) {
                    block = world.getBlock(x, y, z);
                } else {
                    // Unloaded terrain must never be treated as passable.
                    return Math.max(0.0D, Math.min(fullLength, currentT));
                }
                if (block != null && block.getMaterial() != null
                    && block.getMaterial() != net.minecraft.block.material.Material.air
                    && !isPassableForSwing(world, x, y, z, block)) {
                    List<AxisAlignedBB> collisionBoxes = getCollisionBoxes(world, x, y, z, block);
                    double bestHit = Double.MAX_VALUE;
                    for (AxisAlignedBB collisionBox : collisionBoxes) {
                        if (collisionBox == null) {
                            continue;
                        }
                        if (collisionBox.isVecInside(start)) {
                            return 0.0D;
                        }
                        MovingObjectPosition intercept = collisionBox.calculateIntercept(start, end);
                        if (intercept != null && intercept.hitVec != null) {
                            double hitDistance = start.distanceTo(intercept.hitVec);
                            if (hitDistance <= fullLength + 1.0E-4D && hitDistance < bestHit) {
                                bestHit = hitDistance;
                            }
                        }
                    }
                    if (bestHit != Double.MAX_VALUE) {
                        return Math.max(0.0D, bestHit);
                    }
                    if (collisionBoxes.isEmpty()) {
                        MovingObjectPosition fallback = block.collisionRayTrace(world, x, y, z, start, end);
                        if (fallback != null && fallback.hitVec != null) {
                            double hitDistance = start.distanceTo(fallback.hitVec);
                            if (hitDistance <= fullLength + 1.0E-4D) {
                                return Math.max(0.0D, hitDistance);
                            }
                        }
                    }
                }
            }

            if (tMaxX <= tMaxY && tMaxX <= tMaxZ) {
                currentT = tMaxX;
                x += stepX;
                tMaxX += tDeltaX;
            } else if (tMaxY <= tMaxZ) {
                currentT = tMaxY;
                y += stepY;
                tMaxY += tDeltaY;
            } else {
                currentT = tMaxZ;
                z += stepZ;
                tMaxZ += tDeltaZ;
            }
            if (stepX == 0 && stepY == 0 && stepZ == 0) {
                break;
            }
            if (currentT > fullLength + 1.0E-6D) {
                break;
            }
        }
        return fullLength;
    }

    private static Vec3 getViewerEyePosition(EntityLivingBase viewer, float partialTicks) {
        if (viewer.worldObj != null && viewer.worldObj.isRemote) {
            // On the client a player's posY is already at eye level; getPosition applies the 1.7.10
            // eye-height correction that matching EntityRenderer.getMouseOver uses.
            return viewer.getPosition(partialTicks);
        }
        return Vec3.createVectorHelper(viewer.posX, viewer.posY + (double) viewer.getEyeHeight(), viewer.posZ);
    }

    public static Entity findEntityThroughGrass(EntityLivingBase viewer, double reach, float partialTicks) {
        if (viewer == null || viewer.worldObj == null) {
            return null;
        }
        World world = viewer.worldObj;
        Vec3 start = getViewerEyePosition(viewer, partialTicks);
        Vec3 look = viewer.getLook(partialTicks);
        Vec3 end = Vec3.createVectorHelper(
            start.xCoord + look.xCoord * reach,
            start.yCoord + look.yCoord * reach,
            start.zCoord + look.zCoord * reach);
        double solidDistance = rayTraceSolidDistance(world, start, end);
        double maxDistance = Math.min(reach, solidDistance);
        if (maxDistance <= 0.0D) {
            return null;
        }

        AxisAlignedBB searchBox = viewer.boundingBox
            .addCoord(look.xCoord * reach, look.yCoord * reach, look.zCoord * reach)
            .expand(1.5D, 1.5D, 1.5D);
        List<?> entities = world.getEntitiesWithinAABBExcludingEntity(viewer, searchBox);
        Entity best = null;
        double bestDistance = maxDistance;

        for (Object obj : entities) {
            if (!(obj instanceof Entity)) {
                continue;
            }
            Entity candidate = (Entity) obj;
            if (candidate == viewer || !candidate.isEntityAlive() || !candidate.canBeCollidedWith()) {
                continue;
            }
            if (viewer.ridingEntity != null && candidate == viewer.ridingEntity && !candidate.canRiderInteract()) {
                continue;
            }
            AxisAlignedBB box = candidate.boundingBox.expand(
                candidate.getCollisionBorderSize(),
                candidate.getCollisionBorderSize(),
                candidate.getCollisionBorderSize());
            if (box.isVecInside(start)) {
                if (bestDistance > 0.0D) {
                    best = candidate;
                    bestDistance = 0.0D;
                }
                continue;
            }
            if (bestDistance <= 0.0D) {
                continue;
            }
            MovingObjectPosition intercept = box.calculateIntercept(start, end);
            if (intercept == null || intercept.hitVec == null) {
                continue;
            }
            double distance = start.distanceTo(intercept.hitVec);
            if (distance <= maxDistance + 1.0E-4D && distance < bestDistance) {
                best = candidate;
                bestDistance = distance;
            }
        }
        return best;
    }

    public static boolean hasLineOfSightThroughPassable(Entity viewer, Entity target) {
        if (viewer == null || target == null || viewer.worldObj == null) {
            return false;
        }
        World world = viewer.worldObj;
        Vec3 start = Vec3.createVectorHelper(viewer.posX, viewer.posY + (double) viewer.getEyeHeight(), viewer.posZ);
        Vec3 center = Vec3.createVectorHelper(target.posX, target.posY + (double) target.height * 0.5D, target.posZ);
        if (isLineClear(world, start, center)) {
            return true;
        }
        Vec3 eyes = Vec3.createVectorHelper(target.posX, target.posY + (double) target.getEyeHeight(), target.posZ);
        return isLineClear(world, start, eyes);
    }

    private static boolean isLineClear(World world, Vec3 start, Vec3 end) {
        double fullDistance = start.distanceTo(end);
        if (fullDistance <= 1.0E-5D) {
            return true;
        }
        double solidDistance = rayTraceSolidDistance(world, start, end);
        return solidDistance >= fullDistance - 1.0E-4D;
    }
}
