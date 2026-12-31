package com.example.domainmod.client.render;

import com.example.domainmod.DomainMod;
import com.example.domainmod.client.DomainModClient;
import com.example.domainmod.client.model.MahoragaModel;
import com.example.domainmod.client.render.state.MahoragaRenderState;
import com.example.domainmod.entity.MahoragaEntity;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.render.entity.MobEntityRenderer;
import net.minecraft.client.render.state.CameraRenderState;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;
import org.joml.Matrix4f;

public class MahoragaRenderer extends MobEntityRenderer<MahoragaEntity, MahoragaRenderState, MahoragaModel> {

    private static final Identifier TEXTURE = Identifier.of(DomainMod.MOD_ID, "textures/entity/mahoraga.png");

    public MahoragaRenderer(EntityRendererFactory.Context context) {
        super(context, new MahoragaModel(context.getPart(DomainModClient.MAHORAGA_LAYER)), 0.85F);
        this.addFeature(new MahoragaWheelLayer(this));
    }

    @Override
    public MahoragaRenderState createRenderState() {
        return new MahoragaRenderState();
    }

    @Override
    public void updateRenderState(MahoragaEntity entity, MahoragaRenderState state, float tickProgress) {
        super.updateRenderState(entity, state, tickProgress);
        state.summoning = entity.isSummoning();
        state.summonTicks = entity.getSummonTicks() + tickProgress;
        state.tamedShikigami = entity.isTamedShikigami();
        state.wheelClicks = entity.getWheelClickCount();
        state.ageTicks = entity.age + tickProgress;
        state.entityHeight = entity.getHeight();
    }

    @Override
    public Identifier getTexture(MahoragaRenderState state) {
        return TEXTURE;
    }

    @Override
    protected void scale(MahoragaRenderState state, MatrixStack matrices) {
        float baseScale = state.tamedShikigami ? 0.75F : 1.0F;
        matrices.scale(baseScale, baseScale, baseScale);
    }

    @Override
    public void render(MahoragaRenderState state, MatrixStack matrices,
                       OrderedRenderCommandQueue queue, CameraRenderState cameraState) {
        matrices.push();

        if (state.summoning) {
            renderRitualPool(state, matrices, queue);

            // Fase 1 (0-30): tersembunyi di bawah bayangan
            // Fase 2 (30-75): naik keluar dari tanah dengan ease-out cubic
            float riseT = MathHelper.clamp((state.summonTicks - 30.0F) / 45.0F, 0.0F, 1.0F);
            float easedRise = 1.0F - (float) Math.pow(1.0F - riseT, 3.0D);

            float hiddenDepth = state.entityHeight * 1.15F;
            float yOffset = MathHelper.lerp(easedRise, -hiddenDepth, 0.0F);
            matrices.translate(0.0D, yOffset, 0.0D);

            float tilt = (1.0F - easedRise) * 18.0F;
            matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(tilt));
        }

        super.render(state, matrices, queue, cameraState);
        matrices.pop();
    }

    private void renderRitualPool(MahoragaRenderState state, MatrixStack matrices, OrderedRenderCommandQueue queue) {
        float expandT = MathHelper.clamp(state.summonTicks / 35.0F, 0.0F, 1.0F);
        float fadeT = state.summonTicks > 75.0F
                ? MathHelper.clamp(1.0F - ((state.summonTicks - 75.0F) / 15.0F), 0.0F, 1.0F)
                : 1.0F;

        float maxRadius = state.tamedShikigami ? 3.2F : 4.8F;
        float radius = expandT * maxRadius;
        float alpha = 0.72F * fadeT;

        float r = state.tamedShikigami ? 0.55F : 1.0F;
        float g = state.tamedShikigami ? 0.15F : 0.75F;
        float b = state.tamedShikigami ? 0.95F : 0.2F;

        matrices.push();
        matrices.translate(0.0D, 0.06D, 0.0D);
        matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(state.summonTicks * 4.5F));

        queue.submitCustom(matrices, RenderLayers.lightning(), (entry, vc) ->
                drawPoolRing(vc, entry.getPositionMatrix(), radius, r, g, b, alpha));

        matrices.pop();
    }

    private static void drawPoolRing(VertexConsumer vc, Matrix4f mat,
                                     float radius, float r, float g, float b, float alpha) {
        int segments = 24;
        float innerR = radius * 0.78F;
        for (int i = 0; i < segments; i++) {
            float a0 = (float) ((2.0D * Math.PI * i) / segments);
            float a1 = (float) ((2.0D * Math.PI * (i + 1)) / segments);

            float x0 = MathHelper.cos(a0) * radius;
            float z0 = MathHelper.sin(a0) * radius;
            float x1 = MathHelper.cos(a1) * radius;
            float z1 = MathHelper.sin(a1) * radius;

            float ix0 = MathHelper.cos(a0) * innerR;
            float iz0 = MathHelper.sin(a0) * innerR;
            float ix1 = MathHelper.cos(a1) * innerR;
            float iz1 = MathHelper.sin(a1) * innerR;

            vc.vertex(mat, ix0, 0.0F, iz0).color(r, g, b, alpha);
            vc.vertex(mat, x0, 0.0F, z0).color(r, g, b, 0.0F);
            vc.vertex(mat, x1, 0.0F, z1).color(r, g, b, 0.0F);
            vc.vertex(mat, ix1, 0.0F, iz1).color(r, g, b, alpha);

            vc.vertex(mat, ix1, 0.0F, iz1).color(r, g, b, alpha);
            vc.vertex(mat, x1, 0.0F, z1).color(r, g, b, 0.0F);
            vc.vertex(mat, x0, 0.0F, z0).color(r, g, b, 0.0F);
            vc.vertex(mat, ix0, 0.0F, iz0).color(r, g, b, alpha);
        }
    }
}
