package com.livingbuddy.client.render;

import net.minecraft.client.model.*;
import net.minecraft.client.render.entity.model.EntityModel;
import net.minecraft.client.render.entity.state.LivingEntityRenderState;
import net.minecraft.util.math.MathHelper;

public final class LivingBuddyModel extends EntityModel<LivingEntityRenderState> {
    private final ModelPart head;
    private final ModelPart body;
    private final ModelPart leftArm;
    private final ModelPart rightArm;
    private final ModelPart leftLeg;
    private final ModelPart rightLeg;

    public LivingBuddyModel(ModelPart root) {
        super(root);
        this.head = root.getChild("head");
        this.body = root.getChild("body");
        this.leftArm = root.getChild("left_arm");
        this.rightArm = root.getChild("right_arm");
        this.leftLeg = root.getChild("left_leg");
        this.rightLeg = root.getChild("right_leg");
    }

    public static TexturedModelData getTexturedModelData() {
        ModelData data = new ModelData();
        ModelPartData root = data.getRoot();

        root.addChild("head",
                ModelPartBuilder.create().uv(0, 0).cuboid(-4.0F, -8.0F, -4.0F, 8.0F, 8.0F, 8.0F),
                ModelTransform.pivot(0.0F, 0.0F, 0.0F));
        root.addChild("body",
                ModelPartBuilder.create().uv(0, 16).cuboid(-4.0F, 0.0F, -2.0F, 8.0F, 12.0F, 4.0F),
                ModelTransform.pivot(0.0F, 0.0F, 0.0F));
        root.addChild("left_arm",
                ModelPartBuilder.create().uv(24, 16).cuboid(-1.0F, -2.0F, -2.0F, 4.0F, 12.0F, 4.0F),
                ModelTransform.pivot(5.0F, 2.0F, 0.0F));
        root.addChild("right_arm",
                ModelPartBuilder.create().uv(40, 16).cuboid(-3.0F, -2.0F, -2.0F, 4.0F, 12.0F, 4.0F),
                ModelTransform.pivot(-5.0F, 2.0F, 0.0F));
        root.addChild("left_leg",
                ModelPartBuilder.create().uv(0, 32).cuboid(-2.0F, 0.0F, -2.0F, 4.0F, 12.0F, 4.0F),
                ModelTransform.pivot(2.0F, 12.0F, 0.0F));
        root.addChild("right_leg",
                ModelPartBuilder.create().uv(16, 32).cuboid(-2.0F, 0.0F, -2.0F, 4.0F, 12.0F, 4.0F),
                ModelTransform.pivot(-2.0F, 12.0F, 0.0F));
        return TexturedModelData.of(data, 64, 64);
    }

    @Override
    public void setAngles(LivingEntityRenderState state) {
        super.setAngles(state);
        head.yaw = state.relativeHeadYaw * MathHelper.RADIANS_PER_DEGREE;
        head.pitch = state.pitch * MathHelper.RADIANS_PER_DEGREE;

        // Небольшая idle-анимация: друг слегка покачивает головой и корпусом,
        // когда стоит на месте. При ходьбе остаётся обычная походка.
        float idle = MathHelper.sin(state.age * 0.08F);
        float walkAmount = state.limbSwingAmplitude;
        if (walkAmount < 0.05F) {
            head.yaw += idle * 0.08F;
            head.pitch += MathHelper.cos(state.age * 0.06F) * 0.035F;
            body.pivotY = MathHelper.sin(state.age * 0.10F) * 0.12F;
        } else {
            body.pivotY = 0.0F;
        }

        float swing = state.limbSwingAnimationProgress;
        float amount = state.limbSwingAmplitude;
        leftArm.pitch = MathHelper.cos(swing * 0.6662F + MathHelper.PI) * 2.0F * amount * 0.5F;
        rightArm.pitch = MathHelper.cos(swing * 0.6662F) * 2.0F * amount * 0.5F;
        leftLeg.pitch = MathHelper.cos(swing * 0.6662F) * 1.4F * amount;
        rightLeg.pitch = MathHelper.cos(swing * 0.6662F + MathHelper.PI) * 1.4F * amount;
    }
}
