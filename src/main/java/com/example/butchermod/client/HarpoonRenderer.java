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
import com.example.butchermod.ButcherEntity;
import com.example.butchermod.PenangEntity;
import net.minecraft.world.phys.Vec3;

public class HarpoonRenderer extends EntityRenderer<HarpoonEntity> {
    public static final ModelLayerLocation LAYER =
            new ModelLayerLocation(new ResourceLocation(ButcherMod.MODID, "harpoon"), "main");

    public static final ModelLayerLocation BAND_LAYER =
            new ModelLayerLocation(new ResourceLocation(ButcherMod.MODID, "rubber_band"), "main");
    private static final ResourceLocation PENANG_BAND_TEXTURE =
            new ResourceLocation(ButcherMod.MODID, "textures/entity/penang_band.png");

    private final ModelPart tip, link, loop, strand;

    public HarpoonRenderer(EntityRendererProvider.Context context) {
        super(context);
        ModelPart root = context.bakeLayer(LAYER);
        tip = root.getChild("tip");
        link = root.getChild("link");
        ModelPart band = context.bakeLayer(BAND_LAYER);
        loop = band.getChild("loop");
        strand = band.getChild("strand");
    }

    public static LayerDefinition createBandLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition loop = root.addOrReplaceChild("loop", CubeListBuilder.create()
                .texOffs(26, 59).addBox(-2F, -0.5F, -4F, 4F, 1F, 1F)
                .texOffs(36, 59).addBox(-2F, -0.5F, 3F, 4F, 1F, 1F)
                .texOffs(72, 52).addBox(-4F, -0.5F, -2F, 1F, 1F, 4F)
                .texOffs(82, 52).addBox(3F, -0.5F, -2F, 1F, 1F, 4F)
                .texOffs(46, 59).addBox(-3F, -0.5F, -3F, 1F, 1F, 1F)
                .texOffs(50, 59).addBox(2F, -0.5F, -3F, 1F, 1F, 1F)
                .texOffs(54, 59).addBox(-3F, -0.5F, 2F, 1F, 1F, 1F)
                .texOffs(58, 59).addBox(2F, -0.5F, 2F, 1F, 1F, 1F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        PartDefinition strand = root.addOrReplaceChild("strand", CubeListBuilder.create()
                .texOffs(92, 52).addBox(-0.5F, -0.5F, 0F, 1F, 1F, 4F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        return LayerDefinition.create(mesh, 128, 128);
    }

    /** Penang's rubber band: two stretched strands and a loop that widens around a catch. */
    private void renderBand(HarpoonEntity entity, PoseStack pose, MultiBufferSource buffers, int light,
                            Vec3 start, double length) {
        VertexConsumer vc = buffers.getBuffer(RenderType.entityCutoutNoCull(PENANG_BAND_TEXTURE));
        Vec3 out = start.scale(-1.0 / length);
        float thick = (float) Mth.clamp(1.3 - length * 0.04, 0.5, 1.2); // thins as it stretches
        for (double side : new double[]{-0.09, 0.09}) {
            pose.pushPose();
            pose.translate(start.x, start.y, start.z);
            orient(pose, out);
            pose.translate(side, 0, 0);
            pose.scale(thick, thick, (float) (length * 4));
            strand.render(pose, vc, light, OverlayTexture.NO_OVERLAY);
            pose.popPose();
        }
        pose.pushPose();
        orient(pose, out);
        float size = entity.getPhase() == HarpoonEntity.HOOKED ? 2.0F : 1.0F;
        pose.scale(size, size, size);
        loop.render(pose, vc, light, OverlayTexture.NO_OVERLAY);
        pose.popPose();
    }

    /** A thrown J-hook and one chain link, sharing the Butcher's texture. */
    public static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition p_tip = root.addOrReplaceChild("tip", CubeListBuilder.create()
                .texOffs(0, 43).addBox(-1.5F, -1.5F, -8F, 3F, 3F, 2F)
                .texOffs(129, 18).addBox(-1F, -1F, -6F, 2F, 2F, 10F)
                .texOffs(49, 43).addBox(-1F, -1F, 4F, 2F, 3F, 2F)
                .texOffs(57, 43).addBox(-1F, 1F, 5F, 2F, 3F, 2F)
                .texOffs(207, 32).addBox(-1F, 3F, 2F, 2F, 2F, 4F)
                .texOffs(10, 43).addBox(-1F, 2F, 0F, 2F, 2F, 3F)
                .texOffs(146, 43).addBox(-0.5F, 1F, -1F, 1F, 2F, 1.5F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        PartDefinition p_link = root.addOrReplaceChild("link", CubeListBuilder.create()
                .texOffs(20, 43).addBox(-1.5F, -0.5F, 0F, 1F, 1F, 4F)
                .texOffs(30, 43).addBox(0.5F, -0.5F, 0F, 1F, 1F, 4F)
                .texOffs(71, 48).addBox(-0.5F, -0.5F, 0F, 1F, 1F, 1F)
                .texOffs(75, 48).addBox(-0.5F, -0.5F, 3F, 1F, 1F, 1F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        return LayerDefinition.create(mesh, 256, 128);
    }

    @Override
    public void render(HarpoonEntity entity, float yaw, float partialTick, PoseStack pose,
                       MultiBufferSource buffers, int light) {
        if (entity.level().getEntity(entity.getOwnerId()) instanceof ButcherEntity owner) {
            float body = Mth.lerp(partialTick, owner.yBodyRotO, owner.yBodyRot) * Mth.DEG_TO_RAD;
            Vec3 start = owner.handPosition(owner.getPosition(partialTick), body)
                    .subtract(entity.getPosition(partialTick));
            double length = start.length();
            if (length > 0.05 && owner instanceof PenangEntity) {
                renderBand(entity, pose, buffers, light, start, length);
            } else if (length > 0.05) {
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
