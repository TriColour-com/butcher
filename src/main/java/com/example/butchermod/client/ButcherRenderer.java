package com.example.butchermod.client;

import com.example.butchermod.ButcherEntity;
import com.example.butchermod.ButcherMod;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

public class ButcherRenderer extends MobRenderer<ButcherEntity, ButcherModel> {
    public static final ResourceLocation TEXTURE =
            new ResourceLocation(ButcherMod.MODID, "textures/entity/butcher.png");

    public ButcherRenderer(EntityRendererProvider.Context context) {
        super(context, new ButcherModel(context.bakeLayer(ButcherModel.LAYER)), 0.9F);
    }

    @Override
    protected void scale(ButcherEntity entity, PoseStack pose, float partialTick) {
        pose.scale(1.35F, 1.35F, 1.35F);
    }

    @Override
    public ResourceLocation getTextureLocation(ButcherEntity entity) {
        return TEXTURE;
    }
}
