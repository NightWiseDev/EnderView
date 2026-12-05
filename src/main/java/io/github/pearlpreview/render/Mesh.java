package io.github.pearlpreview.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.phys.Vec3;

/** Writes quads. Textured quads need the extra attributes of the entity vertex format. */
record Mesh(VertexConsumer buffer, PoseStack.Pose pose, boolean textured) {
    void vertex(Vec3 center, Vec3 direction, double offset, int color, float alpha, Vec3 normal, int corner) {
        float x = (float) (center.x + direction.x * offset);
        float y = (float) (center.y + direction.y * offset);
        float z = (float) (center.z + direction.z * offset);
        int argb = color | Math.round(Math.clamp(alpha, 0, 1) * 255) << 24;
        buffer.addVertex(pose.pose(), x, y, z).setColor(argb);

        if (textured) {
            int u = corner == 1 || corner == 2 ? 1 : 0;
            int v = corner >= 2 ? 1 : 0;
            buffer.setUv(u, v)
                    .setOverlay(OverlayTexture.NO_OVERLAY)
                    .setLight(LightCoordsUtil.FULL_BRIGHT)
                    .setNormal(pose, (float) normal.x, (float) normal.y, (float) normal.z);
        }
    }
}
