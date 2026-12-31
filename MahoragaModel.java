package com.example.domainmod.client.model;

import com.example.domainmod.client.render.state.MahoragaRenderState;
import net.minecraft.client.model.Dilation;
import net.minecraft.client.model.ModelData;
import net.minecraft.client.model.ModelPart;
import net.minecraft.client.model.ModelPartBuilder;
import net.minecraft.client.model.ModelPartData;
import net.minecraft.client.model.ModelTransform;
import net.minecraft.client.model.TexturedModelData;
import net.minecraft.client.render.entity.model.EntityModel;
import net.minecraft.util.math.MathHelper;

public class MahoragaModel extends EntityModel<MahoragaRenderState> {

    private final ModelPart head;
    private final ModelPart body;
    private final ModelPart rightArm;
    private final ModelPart leftArm;
    private final ModelPart rightLeg;
    private final ModelPart leftLeg;

    public MahoragaModel(ModelPart root) {
        super(root);
        this.head = root.getChild("head");
        this.body = root.getChild("body");
        this.rightArm = root.getChild("right_arm");
        this.leftArm = root.getChild("left_arm");
        this.rightLeg = root.getChild("right_leg");
        this.leftLeg = root.getChild("left_leg");
    }

    public static TexturedModelData getTexturedModelData() {
        ModelData modelData = new ModelData();
        ModelPartData root = modelData.getRoot();

        // Kepala dengan sayap samping + ekor panjang putih khas Mahoraga
        ModelPartData head = root.addChild("head",
                ModelPartBuilder.create().uv(0, 0).cuboid(-5.0F, -10.0F, -5.0F, 10.0F, 10.0F, 10.0F, Dilation.NONE),
                ModelTransform.origin(0.0F, -14.0F, 0.0F));
        head.addChild("left_wing",
                ModelPartBuilder.create().uv(32, 0).cuboid(5.0F, -8.0F, -1.0F, 7.0F, 4.0F, 2.0F, Dilation.NONE),
                ModelTransform.origin(0.0F, 0.0F, 0.0F));
        head.addChild("right_wing",
                ModelPartBuilder.create().uv(32, 0).cuboid(-12.0F, -8.0F, -1.0F, 7.0F, 4.0F, 2.0F, Dilation.NONE),
                ModelTransform.origin(0.0F, 0.0F, 0.0F));
        head.addChild("mane_tail",
                ModelPartBuilder.create().uv(34, 6).cuboid(-3.0F, -5.0F, 5.0F, 6.0F, 14.0F, 3.0F, Dilation.NONE),
                ModelTransform.origin(0.0F, 0.0F, 0.0F));

        // Tubuh kekar berotot + bagian hakama
        ModelPartData body = root.addChild("body",
                ModelPartBuilder.create().uv(16, 16).cuboid(-8.0F, 0.0F, -5.0F, 16.0F, 19.0F, 10.0F, Dilation.NONE),
                ModelTransform.origin(0.0F, -14.0F, 0.0F));
        body.addChild("hakama_skirt",
                ModelPartBuilder.create().uv(16, 48).cuboid(-8.5F, 16.0F, -5.5F, 17.0F, 10.0F, 11.0F, Dilation.NONE),
                ModelTransform.origin(0.0F, 0.0F, 0.0F));

        // Lengan kanan + Sword of Extermination terpasang di lengan bawah
        ModelPartData rightArm = root.addChild("right_arm",
                ModelPartBuilder.create().uv(40, 16).cuboid(-6.0F, -2.0F, -3.5F, 6.0F, 20.0F, 7.0F, Dilation.NONE),
                ModelTransform.origin(-8.0F, -12.0F, 0.0F));
        rightArm.addChild("sword_blade",
                ModelPartBuilder.create().uv(0, 48).cuboid(-5.0F, 14.0F, -2.0F, 2.0F, 16.0F, 4.0F, Dilation.NONE),
                ModelTransform.origin(0.0F, 0.0F, 0.0F));

        // Lengan kiri berotot
        root.addChild("left_arm",
                ModelPartBuilder.create().uv(40, 16).cuboid(0.0F, -2.0F, -3.5F, 6.0F, 20.0F, 7.0F, Dilation.NONE),
                ModelTransform.origin(8.0F, -12.0F, 0.0F));

        // Kaki
        root.addChild("right_leg",
                ModelPartBuilder.create().uv(0, 16).cuboid(-3.5F, 0.0F, -3.5F, 7.0F, 19.0F, 7.0F, Dilation.NONE),
                ModelTransform.origin(-4.2F, 5.0F, 0.0F));
        root.addChild("left_leg",
                ModelPartBuilder.create().uv(0, 16).cuboid(-3.5F, 0.0F, -3.5F, 7.0F, 19.0F, 7.0F, Dilation.NONE),
                ModelTransform.origin(4.2F, 5.0F, 0.0F));

        return TexturedModelData.of(modelData, 64, 64);
    }

    @Override
    public void setAngles(MahoragaRenderState state) {
        super.setAngles(state);

        // Reset rotasi dasar
        this.head.pitch = state.pitch * ((float) Math.PI / 180.0F);
        this.head.yaw = state.relativeHeadYaw * ((float) Math.PI / 180.0F);

        if (state.summoning) {
            // Animasi bangkit: tangan terangkat terbuka & kepala mendongak meraung
            float t = MathHelper.clamp((state.summonTicks - 30.0F) / 45.0F, 0.0F, 1.0F);
            float ease = 1.0F - (float) Math.pow(1.0F - t, 3.0D);
            float settle = 1.0F - ease;

            this.head.pitch = -0.45F * settle;
            this.rightArm.pitch = -1.65F * settle - 0.15F;
            this.leftArm.pitch = -1.65F * settle - 0.15F;
            this.rightArm.roll = 0.45F * settle;
            this.leftArm.roll = -0.45F * settle;
            this.rightLeg.pitch = 0.0F;
            this.leftLeg.pitch = 0.0F;
            return;
        }

        // Animasi berjalan normal
        float limbPos = state.limbSwingAnimationProgress;
        float limbAmp = state.limbSwingAmplitude;
        this.rightLeg.pitch = MathHelper.cos(limbPos * 0.6662F) * 0.9F * limbAmp;
        this.leftLeg.pitch = MathHelper.cos(limbPos * 0.6662F + (float) Math.PI) * 0.9F * limbAmp;

        this.rightArm.pitch = MathHelper.cos(limbPos * 0.6662F + (float) Math.PI) * 0.7F * limbAmp - 0.1F;
        this.leftArm.pitch = MathHelper.cos(limbPos * 0.6662F) * 0.7F * limbAmp;
        this.rightArm.roll = 0.08F + MathHelper.sin(state.ageTicks * 0.07F) * 0.04F;
        this.leftArm.roll = -0.08F - MathHelper.sin(state.ageTicks * 0.07F) * 0.04F;
    }
}
