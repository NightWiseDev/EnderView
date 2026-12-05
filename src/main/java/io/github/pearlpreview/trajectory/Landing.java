package io.github.pearlpreview.trajectory;

import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** The block the thrower ends up standing on, and the top of its collision shape. */
public record Landing(BlockPos block, AABB surface) {
    // Fences and walls are the tallest collision shapes
    private static final double MAX_SHAPE_HEIGHT = 1.5;

    /**
     * The pearl teleports its owner to where it was at the start of the tick it hit something,
     * not to the point of impact. From there the owner falls straight down.
     *
     * @return null if there is no ground below, or it isn't loaded
     */
    static Landing below(Level level, Entity owner, Vec3 teleport) {
        double halfWidth = owner.getBbWidth() / 2;
        int minX = Mth.floor(teleport.x - halfWidth);
        int maxX = Mth.floor(teleport.x + halfWidth);
        int minZ = Mth.floor(teleport.z - halfWidth);
        int maxZ = Mth.floor(teleport.z + halfWidth);
        AABB feet = new AABB(teleport.x - halfWidth, teleport.y, teleport.z - halfWidth,
                teleport.x + halfWidth, teleport.y, teleport.z + halfWidth);

        Landing best = null;
        double bestOffset = 0;
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();

        for (int y = Mth.floor(teleport.y); y >= level.getMinY()
                && (best == null || y + MAX_SHAPE_HEIGHT > best.surface.maxY); y--) {
            for (int x = minX; x <= maxX; x++) {
                for (int z = minZ; z <= maxZ; z++) {
                    pos.set(x, y, z);
                    if (!LoadedChunks.contains(level, pos)) {
                        return null;
                    }
                    for (AABB local : level.getBlockState(pos).getCollisionShape(level, pos).toAabbs()) {
                        AABB part = local.move(pos);
                        if (part.maxY > feet.minY + 1.0e-7 || !overlapsHorizontally(part, feet)) {
                            continue;
                        }
                        double offset = horizontalDistanceSquared(part, teleport);
                        // Highest surface wins; between equal ones, the one most under the player
                        if (best == null || part.maxY > best.surface.maxY
                                || (part.maxY == best.surface.maxY && offset < bestOffset)) {
                            best = new Landing(pos.immutable(), part);
                            bestOffset = offset;
                        }
                    }
                }
            }
        }
        return best;
    }

    private static boolean overlapsHorizontally(AABB a, AABB b) {
        return a.maxX > b.minX && a.minX < b.maxX && a.maxZ > b.minZ && a.minZ < b.maxZ;
    }

    private static double horizontalDistanceSquared(AABB box, Vec3 point) {
        double x = point.x - Math.clamp(point.x, box.minX, box.maxX);
        double z = point.z - Math.clamp(point.z, box.minZ, box.maxZ);
        return x * x + z * z;
    }
}
