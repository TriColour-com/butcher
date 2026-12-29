package com.example.butchermod.client;

import com.example.butchermod.ButcherEntity;
import com.example.butchermod.ButcherMod;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.EyesLayer;
import net.minecraft.resources.ResourceLocation;

public class ButcherRenderer extends MobRenderer<ButcherEntity, ButcherModel> {
    public static final ResourceLocation TEXTURE =
            new ResourceLocation(ButcherMod.MODID, "textures/entity/butcher.png");
    private static final RenderType EYES = RenderType.eyes(
            new ResourceLocation(ButcherMod.MODID, "textures/entity/butcher_eyes.png"));

    public ButcherRenderer(EntityRendererProvider.Context context) {
        super(context, new ButcherModel(context.bakeLayer(ButcherModel.LAYER)), 0.9F);
        addLayer(new EyesLayer<ButcherEntity, ButcherModel>(this) {
            @Override
            public RenderType renderType() {
                return EYES;
            }
        });
    }

    @Override
    protected void scale(ButcherEntity entity, PoseStack pose, float partialTick) {
        pose.scale(1.25F, 1.25F, 1.25F);
    }

    @Override
    public ResourceLocation getTextureLocation(ButcherEntity entity) {
        return TEXTURE;
    }
}
