package io.github.pearlpreview.trajectory;

import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** The client doesn't know what's inside unloaded chunks, so the prediction stops there. */
final class LoadedChunks {
    private LoadedChunks() {}

    static boolean contains(Level level, BlockPos pos) {
        return level.getChunkSource().hasChunk(pos.getX() >> 4, pos.getZ() >> 4);
    }

    /** How far along the segment (0 to 1) it stays inside loaded chunks. */
    static double fraction(Level level, Vec3 start, Vec3 end) {
        int chunkX = Mth.floor(start.x) >> 4;
        int chunkZ = Mth.floor(start.z) >> 4;
        if (!level.getChunkSource().hasChunk(chunkX, chunkZ)) {
            return 0;
        }

        double deltaX = end.x - start.x;
        double deltaZ = end.z - start.z;
        int stepX = Double.compare(deltaX, 0.0);
        int stepZ = Double.compare(deltaZ, 0.0);
        double nextX = firstBorder(start.x, deltaX, chunkX, stepX);
        double nextZ = firstBorder(start.z, deltaZ, chunkZ, stepZ);

        // Walk the chunk borders the segment crosses
        while (Math.min(nextX, nextZ) <= 1.0) {
            double crossing = Math.min(nextX, nextZ);
            if (nextX == crossing) {
                chunkX += stepX;
                nextX += 16.0 / Math.abs(deltaX);
            }
            if (nextZ == crossing) {
                chunkZ += stepZ;
                nextZ += 16.0 / Math.abs(deltaZ);
            }
            if (!level.getChunkSource().hasChunk(chunkX, chunkZ)) {
                return Math.min(crossing, Math.nextDown(1.0));
            }
        }
        return 1.0;
    }

    private static double firstBorder(double start, double delta, int chunk, int step) {
        if (delta == 0.0) {
            return Double.POSITIVE_INFINITY;
        }
        return (((chunk + (step > 0 ? 1 : 0)) * 16.0) - start) / delta;
    }
}
