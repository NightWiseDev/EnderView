package io.github.pearlpreview.trajectory;

import net.minecraft.core.Direction;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import java.util.Arrays;

/** Replays the vanilla ender pearl tick by tick. The order of operations matters. */
public final class TrajectorySimulator {
    private static final int MAX_TICKS = 240;
    private static final double GRAVITY = 0.03;
    private static final double AIR_DRAG = 0.99F;
    private static final double WATER_DRAG = 0.8F;
    private static final int VOID_DEPTH = 64;

    private final PearlCollisions collisions = new PearlCollisions();
    private final PearlFluids fluids = new PearlFluids();
    private final Vec3[] points = new Vec3[MAX_TICKS + 1];

    public Prediction simulate(Level level, Entity owner, Launch launch, int range) {
        Vec3 origin = launch.origin();
        Vec3 position = origin;
        Vec3 velocity = launch.velocity();
        double rangeSquared = (double) range * range;
        boolean leftOwner = owner == null;
        boolean inWater = false;
        Impact impact = null;
        Landing landing = null;

        int count = 0;
        points[count++] = position;

        for (int tick = 1; tick <= MAX_TICKS; tick++) {
            AABB box = boundingBox(position);
            if (tick == 1) {
                velocity = fluids.applyBubbles(level, box, velocity);
            }
            velocity = velocity.add(0, -GRAVITY, 0).scale(inWater ? WATER_DRAG : AIR_DRAG);

            Vec3 target = position.add(velocity);
            boolean outOfRange = origin.distanceToSqr(target) > rangeSquared;
            if (outOfRange) {
                target = clipToRange(origin, position, velocity, rangeSquared);
            }

            PearlCollisions.Step step = collisions.trace(level, owner, leftOwner, tick, position, target, box);
            Vec3 next = step.end();
            if (next.distanceToSqr(position) > 1.0e-12) {
                points[count++] = next;
            }
            if (step.hit() != null) {
                Direction face = step.hit() instanceof BlockHitResult block ? block.getDirection() : null;
                impact = new Impact(next, face, origin.distanceTo(next), tick);
                if (owner != null) {
                    landing = Landing.below(level, owner, position);
                }
            }
            if (step.stop() || outOfRange || next.y < level.getMinY() - VOID_DEPTH) {
                break;
            }

            box = boundingBox(next);
            velocity = fluids.applyBubblesAlongMove(level, box, velocity, position, next);
            position = next;
            if (!leftOwner) {
                leftOwner = collisions.hasLeftOwner(owner, box, velocity);
            }
            velocity = fluids.applyCurrents(level, box, velocity);
            inWater = fluids.inWater();
        }

        Prediction prediction = new Prediction(Arrays.copyOf(points, count), impact, landing);
        Arrays.fill(points, 0, count, null);
        return prediction;
    }

    private static AABB boundingBox(Vec3 position) {
        return EntityTypes.ENDER_PEARL.getDimensions().makeBoundingBox(position);
    }

    // Point where this tick's movement crosses the range sphere
    private static Vec3 clipToRange(Vec3 origin, Vec3 position, Vec3 velocity, double rangeSquared) {
        Vec3 offset = position.subtract(origin);
        double a = velocity.lengthSqr();
        double b = offset.dot(velocity);
        double c = offset.lengthSqr() - rangeSquared;
        double fraction = (-b + Math.sqrt(Math.max(0, b * b - a * c))) / a;
        return position.add(velocity.scale(Math.clamp(fraction, 0, 1)));
    }
}
