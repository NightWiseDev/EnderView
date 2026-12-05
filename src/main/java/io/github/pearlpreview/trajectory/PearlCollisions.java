package io.github.pearlpreview.trajectory;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;

final class PearlCollisions {
    private static final float MAX_ENTITY_MARGIN = 0.3F;

    /** Result of one tick of movement. {@code hit} is null for portals and unloaded chunks. */
    record Step(Vec3 end, HitResult hit, boolean stop) {}

    Step trace(Level level, Entity owner, boolean leftOwner, int tick, Vec3 start, Vec3 end, AABB box) {
        double loaded = LoadedChunks.fraction(level, start, end);
        if (loaded == 0) {
            return new Step(start, null, true);
        }
        Vec3 loadedEnd = loaded < 1 ? start.lerp(end, Math.nextDown(loaded)) : end;

        var blockHit = level.clipIncludingBorder(new ClipContext(start, loadedEnd,
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, CollisionContext.positionContext(box.minY)));
        boolean hitBlock = blockHit.getType() != HitResult.Type.MISS;
        Vec3 target = hitBlock ? blockHit.getLocation() : loadedEnd;

        // Vanilla grows the entity hitbox margin during the first ticks of flight
        float margin = Math.clamp((tick - 2) / 20.0F, 0.0F, MAX_ENTITY_MARGIN);
        var entityHit = ProjectileUtil.getEntityHitResult(level, null, start, target,
                box.expandTowards(loadedEnd.subtract(start)).inflate(1.0),
                candidate -> candidate.canBeHitByProjectile()
                        && (leftOwner || owner == null || !owner.isPassengerOfSameVehicle(candidate)),
                margin);
        if (entityHit != null) {
            target = entityHit.getLocation();
        }

        Vec3 portal = findPortal(level, start, target);
        if (portal != null) {
            return new Step(portal, null, true);
        }
        if (entityHit != null) {
            return new Step(target, entityHit, true);
        }
        if (hitBlock) {
            return new Step(target, blockHit, true);
        }
        return new Step(loadedEnd, null, loaded < 1);
    }

    /** A pearl can't hit its thrower until it has flown clear of them. */
    boolean hasLeftOwner(Entity owner, AABB box, Vec3 velocity) {
        if (owner == null) {
            return true;
        }
        AABB nearby = box.expandTowards(velocity).inflate(1.0);
        return owner.getRootVehicle().getSelfAndPassengers()
                .noneMatch(entity -> EntitySelector.CAN_BE_PICKED.test(entity)
                        && nearby.intersects(entity.getBoundingBox()));
    }

    private static Vec3 findPortal(Level level, Vec3 start, Vec3 end) {
        return BlockGetter.traverseBlocks(start, end, level, (world, pos) -> {
            if (!isPortal(world.getBlockState(pos))) {
                return null;
            }
            if (pos.equals(BlockPos.containing(start))) {
                return start;
            }
            return new AABB(pos).clip(start, end).orElse(null);
        }, world -> null);
    }

    private static boolean isPortal(BlockState state) {
        return state.is(Blocks.NETHER_PORTAL) || state.is(Blocks.END_PORTAL) || state.is(Blocks.END_GATEWAY);
    }
}
