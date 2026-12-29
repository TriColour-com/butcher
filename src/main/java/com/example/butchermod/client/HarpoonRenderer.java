package com.example.butchermod.client;

import com.example.butchermod.ButcherMod;
import com.example.butchermod.HarpoonEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.*;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

public class HarpoonRenderer extends EntityRenderer<HarpoonEntity> {
    public static final ModelLayerLocation LAYER =
            new ModelLayerLocation(new ResourceLocation(ButcherMod.MODID, "harpoon"), "main");

    private final ModelPart tip, link;

    public HarpoonRenderer(EntityRendererProvider.Context context) {
        super(context);
        ModelPart root = context.bakeLayer(LAYER);
        tip = root.getChild("tip");
        link = root.getChild("link");
    }

    public static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition tip = root.addOrReplaceChild("tip", CubeListBuilder.create()
                .texOffs(0, 43).addBox(-1F, -1F, -7F, 2F, 2F, 10F)
                .texOffs(26, 64).addBox(-1.5F, -1.5F, -7F, 3F, 3F, 1F)
                .texOffs(34, 64).addBox(-2.5F, -0.5F, 3F, 5F, 1F, 3F)
                .texOffs(56, 64).addBox(-1.5F, -0.5F, 6F, 3F, 1F, 2F)
                .texOffs(66, 64).addBox(-0.5F, -0.5F, 8F, 1F, 1F, 2F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        PartDefinition barb_a = tip.addOrReplaceChild("barb_a", CubeListBuilder.create()
                .texOffs(82, 55).addBox(0F, -0.5F, -4F, 1F, 1F, 4F),
                PartPose.offsetAndRotation(2F, 0F, 4F, 0F, 0.45F, 0F));
        PartDefinition barb_b = tip.addOrReplaceChild("barb_b", CubeListBuilder.create()
                .texOffs(92, 55).addBox(-1F, -0.5F, -4F, 1F, 1F, 4F),
                PartPose.offsetAndRotation(-2F, 0F, 4F, 0F, -0.45F, 0F));
        PartDefinition link = root.addOrReplaceChild("link", CubeListBuilder.create()
                .texOffs(102, 55).addBox(-1.5F, -0.5F, 0F, 1F, 1F, 4F)
                .texOffs(112, 55).addBox(0.5F, -0.5F, 0F, 1F, 1F, 4F)
                .texOffs(90, 64).addBox(-0.5F, -0.5F, 0F, 1F, 1F, 1F)
                .texOffs(94, 64).addBox(-0.5F, -0.5F, 3F, 1F, 1F, 1F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        return LayerDefinition.create(mesh, 128, 128);
    }

    @Override
    public void render(HarpoonEntity entity, float yaw, float partialTick, PoseStack pose,
                       MultiBufferSource buffers, int light) {
        if (entity.level().getEntity(entity.getOwnerId()) instanceof LivingEntity owner) {
            float body = Mth.lerp(partialTick, owner.yBodyRotO, owner.yBodyRot) * Mth.DEG_TO_RAD;
            Vec3 start = HarpoonEntity.hand(owner.getPosition(partialTick), body)
                    .subtract(entity.getPosition(partialTick));
            double length = start.length();
            if (length > 0.05) {
                VertexConsumer vc = buffers.getBuffer(RenderType.entityCutoutNoCull(ButcherRenderer.TEXTURE));
                Vec3 out = start.scale(-1.0 / length);
                float age = entity.tickCount + partialTick;

                pose.pushPose();
                orient(pose, out);
                if (entity.getPhase() == HarpoonEntity.FLYING) pose.mulPose(Axis.ZP.rotation(age * 0.9F));
                tip.render(pose, vc, light, OverlayTexture.NO_OVERLAY);
                pose.popPose();

                // taut and shaking while it holds a victim, sagging otherwise
                boolean taut = entity.getPhase() == HarpoonEntity.HOOKED
                        || entity.getPhase() == HarpoonEntity.ANCHORED;
                double sag = taut ? Math.sin(age * 2.5) * 0.04 : Math.min(0.6, length * 0.05);
                int links = Mth.ceil(length / 0.19);
                Vec3 prev = start;
                for (int i = 1; i <= links; i++) {
                    double f = (double) i / links;
                    Vec3 next = start.scale(1 - f).add(0, -Math.sin(Math.PI * f) * sag, 0);
                    pose.pushPose();
                    pose.translate(prev.x, prev.y, prev.z);
                    orient(pose, next.subtract(prev).normalize());
                    if (i % 2 == 0) pose.mulPose(Axis.ZP.rotationDegrees(90));
                    link.render(pose, vc, light, OverlayTexture.NO_OVERLAY);
                    pose.popPose();
                    prev = next;
                }
            }
        }
        super.render(entity, yaw, partialTick, pose, buffers, light);
    }

    /** Turns local +Z to point along dir. */
    private static void orient(PoseStack pose, Vec3 dir) {
        pose.mulPose(Axis.YP.rotation((float) Math.atan2(dir.x, dir.z)));
        pose.mulPose(Axis.XP.rotation((float) -Math.asin(Mth.clamp(dir.y, -1.0, 1.0))));
    }

    @Override
    public ResourceLocation getTextureLocation(HarpoonEntity entity) {
        return ButcherRenderer.TEXTURE;
    }
}
