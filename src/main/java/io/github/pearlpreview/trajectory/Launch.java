package io.github.pearlpreview.trajectory;

import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

/** Where a pearl would start and how fast, if thrown right now. */
public record Launch(Vec3 origin, Vec3 velocity) {
    private static final double EYE_OFFSET = 0.1F;
    private static final double THROW_SPEED = 1.5F;

    public static Launch from(Entity thrower, float partialTick) {
        Vec3 origin = thrower.getEyePosition(partialTick).add(0, -EYE_OFFSET, 0);

        float pitch = thrower.getXRot() * Mth.DEG_TO_RAD;
        float yaw = thrower.getYRot() * Mth.DEG_TO_RAD;
        float horizontal = Mth.cos(pitch);
        Vec3 look = new Vec3(-Mth.sin(yaw) * horizontal, -Mth.sin(pitch), Mth.cos(yaw) * horizontal);

        // The pearl inherits the thrower's movement, vertical only while airborne
        Vec3 movement = thrower.getKnownMovement();
        double inheritedY = thrower.onGround() ? 0 : movement.y;
        Vec3 velocity = look.normalize().scale(THROW_SPEED).add(movement.x, inheritedY, movement.z);

        return new Launch(origin, velocity);
    }
}
