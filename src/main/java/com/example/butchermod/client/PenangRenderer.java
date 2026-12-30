package com.example.butchermod.client;

import com.example.butchermod.ButcherMod;
import com.example.butchermod.PenangEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

public class PenangRenderer extends MobRenderer<PenangEntity, PenangModel> {
    public static final ResourceLocation TEXTURE =
            new ResourceLocation(ButcherMod.MODID, "textures/entity/penang.png");
    private static final ResourceLocation[] MOOD_TEXTURES = new ResourceLocation[9];

    static {
        for (int i = 0; i < MOOD_TEXTURES.length; i++) {
            MOOD_TEXTURES[i] = new ResourceLocation(ButcherMod.MODID,
                    "textures/entity/penang_mood_" + i + ".png");
        }
    }

    public PenangRenderer(EntityRendererProvider.Context context) {
        super(context, new PenangModel(), 0.55F);
    }

    @Override
    protected void scale(PenangEntity entity, PoseStack pose, float partialTick) {
        pose.scale(1.0F, 1.0F, 1.0F);
    }

    @Override
    public ResourceLocation getTextureLocation(PenangEntity entity) {
        int mood = Math.floorMod(entity.getMoodIndex(), MOOD_TEXTURES.length);
        return MOOD_TEXTURES[mood];
    }
}
