package com.livingbuddy.client.render;

import com.livingbuddy.LivingBuddyMod;
import com.livingbuddy.entity.LivingBuddyEntity;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.render.entity.MobEntityRenderer;
import net.minecraft.client.render.entity.model.EntityModelLayer;
import net.minecraft.client.render.entity.state.LivingEntityRenderState;
import net.minecraft.util.Identifier;

public final class LivingBuddyRenderer extends MobEntityRenderer<LivingBuddyEntity, LivingEntityRenderState, LivingBuddyModel> {
    public static final EntityModelLayer MODEL_LAYER =
            new EntityModelLayer(LivingBuddyMod.BUDDY_ID, "main");
    private static final Identifier TEXTURE =
            Identifier.of(LivingBuddyMod.MOD_ID, "textures/entity/living_buddy.png");

    public LivingBuddyRenderer(EntityRendererFactory.Context context) {
        super(context, new LivingBuddyModel(context.getPart(MODEL_LAYER)), 0.35F);
    }

    @Override
    public LivingEntityRenderState createRenderState() {
        return new LivingEntityRenderState();
    }

    @Override
    public Identifier getTexture(LivingEntityRenderState state) {
        return TEXTURE;
    }
}
