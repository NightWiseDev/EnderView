package io.github.pearlpreview.trajectory;

import net.minecraft.core.Direction;
import net.minecraft.world.phys.Vec3;

/** First thing the pearl hits. {@code face} is null for entities. */
public record Impact(Vec3 position, Direction face, double distance, int ticks) {}
