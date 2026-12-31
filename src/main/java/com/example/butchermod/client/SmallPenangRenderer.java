package com.example.butchermod.client;

import com.example.butchermod.ButcherMod;
import com.example.butchermod.SmallPenangEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

public class SmallPenangRenderer extends MobRenderer<SmallPenangEntity, SmallPenangModel> {
    private static final ResourceLocation[] MOOD_TEXTURES = new ResourceLocation[9];

    static {
        for (int i = 0; i < MOOD_TEXTURES.length; i++) {
            MOOD_TEXTURES[i] = new ResourceLocation(ButcherMod.MODID,
                    "textures/entity/penang_mood_" + i + ".png");
        }
    }

    public SmallPenangRenderer(EntityRendererProvider.Context context) {
        super(context, new SmallPenangModel(), 0.25F);
    }

    @Override
    protected void scale(SmallPenangEntity entity, PoseStack pose, float partialTick) {
        pose.scale(0.30F, 0.30F, 0.30F);
    }

    @Override
    public ResourceLocation getTextureLocation(SmallPenangEntity entity) {
        int mood = Math.floorMod(entity.getMoodIndex(), MOOD_TEXTURES.length);
        return MOOD_TEXTURES[mood];
    }
}
