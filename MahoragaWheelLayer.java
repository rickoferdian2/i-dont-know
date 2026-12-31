package com.example.domainmod.client.render;

import com.example.domainmod.client.model.MahoragaModel;
import com.example.domainmod.client.render.state.MahoragaRenderState;
import com.example.domainmod.entity.MahoragaEntity;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.render.entity.feature.FeatureRenderer;
import net.minecraft.client.render.entity.feature.FeatureRendererContext;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;
import org.joml.Matrix4f;

/**
 * Render Roda Dharma 8 sudut berputar di atas kepala Mahoraga tanpa file tekstur eksternal.
 */
public class MahoragaWheelLayer extends FeatureRenderer<MahoragaRenderState, MahoragaModel> {

    public MahoragaWheelLayer(FeatureRendererContext<MahoragaRenderState, MahoragaModel> context) {
        super(context);
    }

    @Override
    public void render(MatrixStack matrices, OrderedRenderCommandQueue queue,
                       int light, MahoragaRenderState state, float limbAngle, float limbDistance) {
        float summonSpinBonus = 0.0F;
        if (state.summoning) {
            float t = MathHelper.clamp(state.summonTicks / (float) MahoragaEntity.SUMMON_DURATION, 0.0F, 1.0F);
            summonSpinBonus = (float) (Math.pow(1.0F - t, 2.0D) * 720.0D);
        }

        // Putaran dasar + klik 45 derajat per adaptasi + spin cepat saat muncul
        float totalDeg = (state.ageTicks * 1.4F) + (state.wheelClicks * 45.0F) + summonSpinBonus;

        // Warna: Emas-Putih untuk Boss, Ungu-Emas untuk Shikigami 1/4 Megumi
        float r = state.tamedShikigami ? 0.78F : 1.0F;
        float g = state.tamedShikigami ? 0.42F : 0.82F;
        float b = state.tamedShikigami ? 0.98F : 0.22F;

        matrices.push();
        matrices.translate(0.0D, -1.95D, 0.0D);
        matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(totalDeg));

        queue.submitCustom(matrices, RenderLayers.lightning(), (entry, vc) -> {
            Matrix4f mat = entry.getPositionMatrix();
            drawDharmaWheel(vc, mat, r, g, b, 0.92F);
        });

        matrices.pop();
    }

    private static void drawDharmaWheel(VertexConsumer vc, Matrix4f mat,
                                        float r, float g, float b, float a) {
        int facets = 8;
        float outerR = 0.95F;
        float innerR = 0.72F;
        float thick = 0.06F;

        // Cincin segi delapan
        for (int i = 0; i < facets; i++) {
            float a0 = (float) ((2.0D * Math.PI * i) / facets);
            float a1 = (float) ((2.0D * Math.PI * (i + 1)) / facets);

            float ox0 = MathHelper.cos(a0) * outerR;
            float oz0 = MathHelper.sin(a0) * outerR;
            float ox1 = MathHelper.cos(a1) * outerR;
            float oz1 = MathHelper.sin(a1) * outerR;

            float ix0 = MathHelper.cos(a0) * innerR;
            float iz0 = MathHelper.sin(a0) * innerR;
            float ix1 = MathHelper.cos(a1) * innerR;
            float iz1 = MathHelper.sin(a1) * innerR;

            quadDoubleSided(vc, mat, ix0, thick, iz0, ox0, thick, oz0, ox1, thick, oz1, ix1, thick, iz1, r, g, b, a);
            quadDoubleSided(vc, mat, ix0, -thick, iz0, ox0, -thick, oz0, ox1, -thick, oz1, ix1, -thick, iz1, r, g, b, a);

            // 8 jari-jari & pegangan menonjol di tiap sudut roda
            float nx = -MathHelper.sin(a0) * 0.05F;
            float nz = MathHelper.cos(a0) * 0.05F;
            float tipX = MathHelper.cos(a0) * (outerR + 0.28F);
            float tipZ = MathHelper.sin(a0) * (outerR + 0.28F);

            quadDoubleSided(vc, mat,
                    -nx, 0.0F, -nz,
                    nx, 0.0F, nz,
                    tipX + nx, 0.0F, tipZ + nz,
                    tipX - nx, 0.0F, tipZ - nz,
                    1.0F, 0.92F, 0.55F, a);
        }
    }

    private static void quadDoubleSided(VertexConsumer vc, Matrix4f mat,
                                        float x1, float y1, float z1,
                                        float x2, float y2, float z2,
                                        float x3, float y3, float z3,
                                        float x4, float y4, float z4,
                                        float r, float g, float b, float a) {
        vc.vertex(mat, x1, y1, z1).color(r, g, b, a);
        vc.vertex(mat, x2, y2, z2).color(r, g, b, a);
        vc.vertex(mat, x3, y3, z3).color(r, g, b, a);
        vc.vertex(mat, x4, y4, z4).color(r, g, b, a);

        vc.vertex(mat, x4, y4, z4).color(r, g, b, a);
        vc.vertex(mat, x3, y3, z3).color(r, g, b, a);
        vc.vertex(mat, x2, y2, z2).color(r, g, b, a);
        vc.vertex(mat, x1, y1, z1).color(r, g, b, a);
    }
}
