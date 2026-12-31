package com.example.domainmod.client.render;

import com.example.domainmod.client.render.state.FugaArrowRenderState;
import com.example.domainmod.entity.FugaArrowEntity;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.render.entity.EntityRenderer;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.render.state.CameraRenderState;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;
import org.joml.Matrix4f;

public class FugaArrowRenderer extends EntityRenderer<FugaArrowEntity, FugaArrowRenderState> {

    public FugaArrowRenderer(EntityRendererFactory.Context context) {
        super(context);
    }

    @Override
    public FugaArrowRenderState createRenderState() {
        return new FugaArrowRenderState();
    }

    @Override
    public void updateRenderState(FugaArrowEntity entity, FugaArrowRenderState state, float tickProgress) {
        super.updateRenderState(entity, state, tickProgress);
        state.domainBoosted = entity.isDomainBoosted();
        state.yaw = MathHelper.lerp(tickProgress, entity.lastYaw, entity.getYaw());
        state.pitch = MathHelper.lerp(tickProgress, entity.lastPitch, entity.getPitch());
    }

    @Override
    public void render(FugaArrowRenderState state, MatrixStack matrices,
                       OrderedRenderCommandQueue queue, CameraRenderState cameraState) {
        matrices.push();
        matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(state.yaw));
        matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(-state.pitch));

        float scaleBoost = state.domainBoosted ? 1.45F : 1.0F;
        matrices.scale(scaleBoost, scaleBoost, scaleBoost);

        queue.submitCustom(matrices, RenderLayers.lightning(), (entry, vc) -> {
            Matrix4f mat = entry.getPositionMatrix();
            drawBox(vc, mat, 0.08F, 0.08F, 1.35F, 1.0F, 0.98F, 0.82F, 0.95F);
            drawBox(vc, mat, 0.16F, 0.16F, 1.75F, 1.0F, 0.65F, 0.08F, 0.65F);
            drawBox(vc, mat, 0.28F, 0.28F, 2.25F, 0.95F, 0.15F, 0.02F, 0.35F);
        });

        matrices.pop();
        super.render(state, matrices, queue, cameraState);
    }

    private static void drawBox(VertexConsumer vc, Matrix4f mat,
                                float hw, float hh, float hl,
                                float r, float g, float b, float a) {
        quad(vc, mat, -hw, -hh, hl,  hw, -hh, hl,  hw, hh, hl, -hw, hh, hl, r, g, b, a);
        quad(vc, mat,  hw, -hh, -hl, -hw, -hh, -hl, -hw, hh, -hl,  hw, hh, -hl, r, g, b, a);
        quad(vc, mat,  hw, -hh,  hl,  hw, -hh, -hl,  hw, hh, -hl,  hw, hh,  hl, r, g, b, a);
        quad(vc, mat, -hw, -hh, -hl, -hw, -hh,  hl, -hw, hh,  hl, -hw, hh, -hl, r, g, b, a);
        quad(vc, mat, -hw,  hh,  hl,  hw,  hh,  hl,  hw, hh, -hl, -hw, hh, -hl, r, g, b, a);
        quad(vc, mat, -hw, -hh, -hl,  hw, -hh, -hl,  hw, -hh,  hl, -hw, -hh,  hl, r, g, b, a);
    }

    private static void quad(VertexConsumer vc, Matrix4f mat,
                             float x1, float y1, float z1,
                             float x2, float y2, float z2,
                             float x3, float y3, float z3,
                             float x4, float y4, float z4,
                             float r, float g, float b, float a) {
        vc.vertex(mat, x1, y1, z1).color(r, g, b, a);
        vc.vertex(mat, x2, y2, z2).color(r, g, b, a);
        vc.vertex(mat, x3, y3, z3).color(r, g, b, a);
        vc.vertex(mat, x4, y4, z4).color(r, g, b, a);
    }
}
