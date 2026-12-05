package io.github.pearlpreview.trajectory;

import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.attribute.EnvironmentAttributes;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BubbleColumnBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.function.Consumer;

/** Water, lava and bubble column effects on a flying pearl. */
final class PearlFluids {
    private static final double WATER_PUSH = 0.014;
    private static final double LAVA_PUSH = 0.0023333333333333335;
    private static final double FAST_LAVA_PUSH = 0.007;

    private final BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
    private final LongOpenHashSet visitedBubbles = new LongOpenHashSet();
    private boolean inWater;
    private double bubbleVelocity;

    boolean inWater() {
        return inWater;
    }

    Vec3 applyCurrents(Level level, AABB projectileBox, Vec3 velocity) {
        AABB box = projectileBox.deflate(0.001);
        Current water = new Current();
        Current lava = new Current();
        inWater = false;

        forEachBlock(box, pos -> {
            if (!LoadedChunks.contains(level, pos)) {
                return;
            }
            var fluid = level.getFluidState(pos);
            if (fluid.isEmpty()) {
                return;
            }
            double depth = pos.getY() + fluid.getHeight(level, pos) - box.minY;
            if (depth < 0) {
                return;
            }
            if (fluid.is(FluidTags.WATER)) {
                inWater = true;
                water.add(fluid.getFlow(level, pos), depth);
            } else if (fluid.is(FluidTags.LAVA)) {
                lava.add(fluid.getFlow(level, pos), depth);
            }
        });

        velocity = water.push(velocity, WATER_PUSH);
        if (lava.isFlowing()) {
            boolean fastLava = level.environmentAttributes().getDimensionValue(EnvironmentAttributes.FAST_LAVA);
            velocity = lava.push(velocity, fastLava ? FAST_LAVA_PUSH : LAVA_PUSH);
        }
        return velocity;
    }

    Vec3 applyBubbles(Level level, AABB box, Vec3 velocity) {
        startBubbles(velocity);
        forEachBlock(box, pos -> applyBubble(level, pos));
        return withBubbleVelocity(velocity);
    }

    Vec3 applyBubblesAlongMove(Level level, AABB box, Vec3 velocity, Vec3 start, Vec3 end) {
        startBubbles(velocity);
        AABB inside = box.deflate(1.0e-5F);
        double fastMovement = 1.0 - 1.0e-5F;
        boolean checkAllSwept = start.distanceToSqr(end) > fastMovement * fastMovement;

        BlockGetter.forEachBlockIntersectedBetween(start, end, inside, (pos, step) -> {
            if (checkAllSwept || inside.intersects(pos)) {
                applyBubble(level, pos);
            }
            return true;
        });
        return withBubbleVelocity(velocity);
    }

    private void forEachBlock(AABB box, Consumer<BlockPos> action) {
        for (int x = Mth.floor(box.minX); x < Mth.ceil(box.maxX); x++) {
            for (int y = Mth.floor(box.minY); y < Mth.ceil(box.maxY); y++) {
                for (int z = Mth.floor(box.minZ); z < Mth.ceil(box.maxZ); z++) {
                    action.accept(cursor.set(x, y, z));
                }
            }
        }
    }

    private void startBubbles(Vec3 velocity) {
        bubbleVelocity = velocity.y;
        visitedBubbles.clear();
    }

    private Vec3 withBubbleVelocity(Vec3 velocity) {
        return bubbleVelocity == velocity.y ? velocity : new Vec3(velocity.x, bubbleVelocity, velocity.z);
    }

    private void applyBubble(Level level, BlockPos pos) {
        if (!LoadedChunks.contains(level, pos)) {
            return;
        }
        BlockState state = level.getBlockState(pos);
        if (!state.is(Blocks.BUBBLE_COLUMN) || !visitedBubbles.add(pos.asLong())) {
            return;
        }
        BlockState above = level.getBlockState(pos.above());
        boolean atSurface = above.getFluidState().isEmpty() && above.getCollisionShape(level, pos).isEmpty();

        if (state.getValue(BubbleColumnBlock.DRAG_DOWN)) {
            bubbleVelocity = Math.max(atSurface ? -0.9 : -0.3, bubbleVelocity - 0.03);
        } else {
            bubbleVelocity = Math.min(atSurface ? 1.8 : 0.7, bubbleVelocity + (atSurface ? 0.1 : 0.06));
        }
    }

    /** Combined flow of one fluid type across the blocks the pearl touches. */
    private static final class Current {
        private Vec3 flow = Vec3.ZERO;
        private double depth;

        void add(Vec3 blockFlow, double blockDepth) {
            depth = Math.max(depth, blockDepth);
            flow = flow.add(depth < 0.4 ? blockFlow.scale(depth) : blockFlow);
        }

        boolean isFlowing() {
            return flow.lengthSqr() > 0;
        }

        Vec3 push(Vec3 velocity, double strength) {
            return flow.lengthSqr() < 1.0e-5F ? velocity : velocity.add(flow.normalize().scale(strength));
        }
    }
}
