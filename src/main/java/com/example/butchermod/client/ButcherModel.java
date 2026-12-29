package com.example.butchermod.client;

import com.example.butchermod.ButcherEntity;
import com.example.butchermod.ButcherMod;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/** Geometry is generated; animations are keyframes in ticks. Negative arm xRot raises forward.
 * The cleaver is in his left hand, the chain hook in his right. */
public class ButcherModel extends HierarchicalModel<ButcherEntity> {
    public static final ModelLayerLocation LAYER =
            new ModelLayerLocation(new ResourceLocation(ButcherMod.MODID, "butcher"), "main");

    private final ModelPart root, body, chest, flap, head, rightArm, rightFore, leftArm, leftFore,
            harpoon, rightLeg, leftLeg;

    public ButcherModel(ModelPart root) {
        this.root = root;
        body = root.getChild("body");
        chest = body.getChild("chest");
        flap = body.getChild("flap");
        head = body.getChild("head");
        rightArm = body.getChild("right_arm");
        rightFore = rightArm.getChild("right_forearm");
        leftArm = body.getChild("left_arm");
        leftFore = leftArm.getChild("left_forearm");
        harpoon = rightFore.getChild("harpoon");
        rightLeg = root.getChild("right_leg");
        leftLeg = root.getChild("left_leg");
    }

    /** The texture is drawn at twice this size for finer stitches. */
    public static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition p_body = root.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(10, 18).addBox(-7F, -3F, -3.5F, 14F, 5F, 7F)
                .texOffs(153, 18).addBox(-7.5F, -3F, -5F, 15F, 2F, 9F),
                PartPose.offsetAndRotation(0F, 13F, 0F, 0F, 0F, 0F));
        PartDefinition p_chest = p_body.addOrReplaceChild("chest", CubeListBuilder.create()
                .texOffs(38, 0).addBox(-8F, -16F, -4F, 16F, 7F, 8.5F)
                .texOffs(161, 0).addBox(-7F, -9F, -4.5F, 14F, 6F, 8F)
                .texOffs(219, 32).addBox(-5F, -12F, -5F, 10F, 4F, 1F)
                .texOffs(84, 43).addBox(-6F, -16.5F, -4.5F, 2F, 4.5F, 0.5F)
                .texOffs(85, 32).addBox(-6F, -16.5F, -4F, 2F, 0.5F, 8.5F)
                .texOffs(0, 18).addBox(-6F, -16.5F, 4.5F, 2F, 13.5F, 0.5F)
                .texOffs(89, 43).addBox(4F, -16.5F, -4.5F, 2F, 4.5F, 0.5F)
                .texOffs(106, 32).addBox(4F, -16.5F, -4F, 2F, 0.5F, 8.5F)
                .texOffs(5, 18).addBox(4F, -16.5F, 4.5F, 2F, 13.5F, 0.5F)
                .texOffs(52, 18).addBox(-6F, -9F, -7F, 12F, 9F, 2.5F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        PartDefinition p_flap = p_body.addOrReplaceChild("flap", CubeListBuilder.create()
                .texOffs(185, 32).addBox(-5F, 0F, -0.5F, 10F, 5F, 1F),
                PartPose.offsetAndRotation(0F, 0F, -5.5F, 0F, 0F, 0F));
        PartDefinition p_head = p_body.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-5F, -9F, -5F, 10F, 9F, 9F)
                .texOffs(52, 32).addBox(-5.5F, -3F, -6.5F, 11F, 4F, 5.5F)
                .texOffs(210, 43).addBox(-1.5F, -5F, -6F, 3F, 2F, 1F)
                .texOffs(0, 48).addBox(-4.5F, -7F, -5.5F, 9F, 1F, 0.5F)
                .texOffs(228, 43).addBox(-3.5F, -4F, -7F, 1F, 1.5F, 1F)
                .texOffs(232, 43).addBox(2.5F, -4F, -7F, 1F, 1.5F, 1F)
                .texOffs(72, 43).addBox(-6F, -6F, -1F, 1F, 3F, 2F)
                .texOffs(78, 43).addBox(5F, -6F, -1F, 1F, 3F, 2F)
                .texOffs(167, 32).addBox(-1.5F, -11F, -5F, 3F, 2F, 6F)
                .texOffs(236, 43).addBox(-1.5F, -12.5F, -4F, 1F, 1.5F, 1F)
                .texOffs(19, 48).addBox(0.5F, -12F, -2F, 1F, 1F, 1F)
                .texOffs(218, 43).addBox(-0.5F, -12F, -0.5F, 1F, 1F, 1.5F)
                .texOffs(94, 43).addBox(1.5F, -10F, -2F, 2F, 1F, 3F),
                PartPose.offsetAndRotation(0F, -15F, -0.5F, 0F, 0F, 0F));
        PartDefinition p_right_arm = p_body.addOrReplaceChild("right_arm", CubeListBuilder.create()
                .texOffs(87, 0).addBox(-6.5F, -3F, -3.5F, 6.5F, 9F, 7F),
                PartPose.offsetAndRotation(-8F, -13F, 0F, 0F, 0F, 0F));
        PartDefinition p_right_forearm = p_right_arm.addOrReplaceChild("right_forearm", CubeListBuilder.create()
                .texOffs(81, 18).addBox(-3F, 0F, -3F, 6F, 6F, 6F, new CubeDeformation(0.15F))
                .texOffs(127, 32).addBox(-2.5F, 6F, -2.5F, 5F, 4F, 5F),
                PartPose.offsetAndRotation(-3.5F, 6F, 0F, 0F, 0F, 0F));
        PartDefinition p_harpoon = p_right_forearm.addOrReplaceChild("harpoon", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0F, 8F, -3F, 0F, 0F, 0F));
        PartDefinition p_chain = p_harpoon.addOrReplaceChild("chain", CubeListBuilder.create()
                .texOffs(151, 43).addBox(-1.5F, -1F, -0.5F, 1F, 3F, 1F)
                .texOffs(155, 43).addBox(0.5F, -1F, -0.5F, 1F, 3F, 1F)
                .texOffs(23, 48).addBox(-0.5F, -1F, -0.5F, 1F, 1F, 1F)
                .texOffs(27, 48).addBox(-0.5F, 1F, -0.5F, 1F, 1F, 1F)
                .texOffs(159, 43).addBox(-0.5F, 1F, -1.5F, 1F, 3F, 1F)
                .texOffs(163, 43).addBox(-0.5F, 1F, 0.5F, 1F, 3F, 1F)
                .texOffs(31, 48).addBox(-0.5F, 1F, -0.5F, 1F, 1F, 1F)
                .texOffs(35, 48).addBox(-0.5F, 3F, -0.5F, 1F, 1F, 1F)
                .texOffs(167, 43).addBox(-1.5F, 3F, -0.5F, 1F, 3F, 1F)
                .texOffs(171, 43).addBox(0.5F, 3F, -0.5F, 1F, 3F, 1F)
                .texOffs(39, 48).addBox(-0.5F, 3F, -0.5F, 1F, 1F, 1F)
                .texOffs(43, 48).addBox(-0.5F, 5F, -0.5F, 1F, 1F, 1F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0.75F));
        PartDefinition p_tail = p_harpoon.addOrReplaceChild("tail", CubeListBuilder.create()
                .texOffs(175, 43).addBox(-0.5F, 0F, -1.5F, 1F, 3F, 1F)
                .texOffs(179, 43).addBox(-0.5F, 0F, 0.5F, 1F, 3F, 1F)
                .texOffs(47, 48).addBox(-0.5F, 0F, -0.5F, 1F, 1F, 1F)
                .texOffs(51, 48).addBox(-0.5F, 2F, -0.5F, 1F, 1F, 1F)
                .texOffs(183, 43).addBox(-1.5F, 2F, -0.5F, 1F, 3F, 1F)
                .texOffs(187, 43).addBox(0.5F, 2F, -0.5F, 1F, 3F, 1F)
                .texOffs(55, 48).addBox(-0.5F, 2F, -0.5F, 1F, 1F, 1F)
                .texOffs(59, 48).addBox(-0.5F, 4F, -0.5F, 1F, 1F, 1F)
                .texOffs(191, 43).addBox(-0.5F, 4F, -1.5F, 1F, 3F, 1F)
                .texOffs(195, 43).addBox(-0.5F, 4F, 0.5F, 1F, 3F, 1F)
                .texOffs(63, 48).addBox(-0.5F, 4F, -0.5F, 1F, 1F, 1F)
                .texOffs(67, 48).addBox(-0.5F, 6F, -0.5F, 1F, 1F, 1F),
                PartPose.offsetAndRotation(2F, 0.5F, 0F, 0F, 0F, 0F));
        PartDefinition p_hook = p_harpoon.addOrReplaceChild("hook", CubeListBuilder.create()
                .texOffs(104, 43).addBox(-1F, 0F, -0.75F, 2F, 2F, 1.5F)
                .texOffs(111, 43).addBox(-2F, 1F, -0.75F, 2F, 2F, 1.5F)
                .texOffs(118, 43).addBox(-3F, 2F, -0.75F, 2F, 2F, 1.5F)
                .texOffs(65, 43).addBox(-4F, 3F, -0.75F, 2F, 3F, 1.5F)
                .texOffs(125, 43).addBox(-3F, 5F, -0.75F, 2F, 2F, 1.5F)
                .texOffs(199, 43).addBox(-2F, 6F, -0.75F, 4F, 1.5F, 1.5F)
                .texOffs(132, 43).addBox(1F, 5F, -0.75F, 2F, 2F, 1.5F)
                .texOffs(139, 43).addBox(2F, 4F, -0.75F, 2F, 2F, 1.5F)
                .texOffs(223, 43).addBox(3F, 3F, -0.75F, 1F, 1F, 1.5F),
                PartPose.offsetAndRotation(-3.9F, 4F, 0F, 0.15F, 0F, 0F));
        PartDefinition p_left_arm = p_body.addOrReplaceChild("left_arm", CubeListBuilder.create()
                .texOffs(114, 0).addBox(0F, -3F, -3.5F, 6.5F, 9F, 7F),
                PartPose.offsetAndRotation(8F, -13F, 0F, 0F, 0F, 0F));
        PartDefinition p_left_forearm = p_left_arm.addOrReplaceChild("left_forearm", CubeListBuilder.create()
                .texOffs(105, 18).addBox(-3F, 0F, -3F, 6F, 6F, 6F, new CubeDeformation(0.15F))
                .texOffs(147, 32).addBox(-2.5F, 6F, -2.5F, 5F, 4F, 5F),
                PartPose.offsetAndRotation(3.5F, 6F, 0F, 0F, 0F, 0F));
        PartDefinition p_cleaver = p_left_forearm.addOrReplaceChild("cleaver", CubeListBuilder.create()
                .texOffs(30, 32).addBox(-1F, -1F, -4.5F, 2F, 2F, 9F)
                .texOffs(241, 32).addBox(-1.5F, -1.5F, 4F, 3F, 3F, 2F)
                .texOffs(40, 43).addBox(-1.5F, -1.5F, -5F, 3F, 3F, 1.5F)
                .texOffs(141, 0).addBox(-0.5F, -2F, -14F, 1F, 7F, 9F),
                PartPose.offsetAndRotation(0F, 8F, 0F, 0.5F, 0.45F, 0F));
        PartDefinition p_right_leg = root.addOrReplaceChild("right_leg", CubeListBuilder.create()
                .texOffs(205, 0).addBox(-3F, 0F, -3F, 6F, 8F, 6F)
                .texOffs(201, 18).addBox(-3.5F, 8F, -4.5F, 7F, 3F, 8F),
                PartPose.offsetAndRotation(-4F, 13F, 0F, 0F, 0F, 0F));
        PartDefinition p_left_leg = root.addOrReplaceChild("left_leg", CubeListBuilder.create()
                .texOffs(229, 0).addBox(-3F, 0F, -3F, 6F, 8F, 6F)
                .texOffs(0, 32).addBox(-3.5F, 8F, -4.5F, 7F, 3F, 8F),
                PartPose.offsetAndRotation(4F, 13F, 0F, 0F, 0F, 0F));
        return LayerDefinition.create(mesh, 256, 128);
    }

    @Override
    public ModelPart root() {
        return root;
    }

    /** Smoothly interpolates between (time, value) pairs. */
    private static float key(float t, float... k) {
        if (t <= k[0]) return k[1];
        for (int i = 2; i < k.length; i += 2) {
            if (t <= k[i]) {
                float f = (t - k[i - 2]) / (k[i] - k[i - 2]);
                f = f * f * (3 - 2 * f);
                return Mth.lerp(f, k[i - 1], k[i + 1]);
            }
        }
        return k[k.length - 1];
    }

    @Override
    public void setupAnim(ButcherEntity entity, float limbSwing, float limbSwingAmount,
                          float age, float headYaw, float headPitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        float walk = Mth.cos(limbSwing * 0.55F) * limbSwingAmount;
        float breath = Mth.sin(age * 0.08F);

        // idle breathing and heavy walk
        chest.y += breath * 0.2F;
        rightLeg.xRot = walk * 0.9F;
        leftLeg.xRot = -walk * 0.9F;
        body.zRot = walk * 0.1F;
        body.y -= Math.abs(Mth.sin(limbSwing * 0.55F)) * limbSwingAmount * 0.8F;
        rightArm.xRot = -walk * 0.5F;
        leftArm.xRot = walk * 0.5F;
        rightArm.zRot = 0.14F + breath * 0.03F;
        leftArm.zRot = -rightArm.zRot;
        rightFore.xRot = -0.25F;
        leftFore.xRot = -0.25F;

        float t = Math.max(0, age - entity.animationStart);
        switch (entity.getState()) {
            case ButcherEntity.CHOPPING -> {
                leftArm.xRot = key(t, 0, 0, 7, -2.7F, 10, -0.7F, 13, -0.6F, 18, 0);
                leftFore.xRot = key(t, 0, -0.25F, 7, -1.2F, 10, -0.1F, 18, -0.25F);
                body.xRot = key(t, 0, 0, 7, -0.15F, 10, 0.35F, 13, 0.3F, 18, 0);
                body.yRot = key(t, 0, 0, 7, -0.4F, 10, 0.3F, 18, 0);
                rightArm.xRot = key(t, 0, 0, 7, -0.5F, 10, 0.4F, 18, 0);
            }
            case ButcherEntity.AIMING -> {
                body.yRot = key(t, 0, 0, 13, 0.55F, 17, 0.6F, 20, -0.3F);
                body.xRot = key(t, 0, 0, 13, -0.15F, 20, 0.2F);
                rightArm.xRot = key(t, 0, 0, 13, 0.7F, 17, 0.8F, 20, -1.57F);
                rightFore.xRot = key(t, 0, -0.25F, 13, -1.7F, 17, -1.8F, 20, 0);
                rightArm.yRot = -body.yRot * key(t, 13, 0, 20, 1);
                rightArm.zRot = 0;
                leftArm.xRot = key(t, 0, 0, 13, -1.2F, 20, 0.5F);
            }
            case ButcherEntity.THROWN -> {
                body.yRot = key(t, 0, -0.3F, 6, -0.15F);
                rightArm.xRot = key(t, 0, -1.57F, 2, -1.15F, 7, -1.57F); // recoil
                rightArm.yRot = -body.yRot;
                rightArm.zRot = 0;
                rightFore.xRot = 0;
                leftArm.xRot = key(t, 0, 0.5F, 6, -0.3F);
                rightLeg.xRot = -0.35F;
                leftLeg.xRot = 0.35F;
            }
            case ButcherEntity.REELING -> {
                float pull = Mth.sin(t * 0.7F);
                body.xRot = -0.22F + pull * 0.08F;
                body.yRot = -pull * 0.2F;
                rightArm.xRot = -1.57F - body.xRot;
                rightArm.yRot = -body.yRot;
                rightArm.zRot = 0;
                rightFore.xRot = 0;
                leftArm.xRot = -1.3F + pull * 0.35F;
                leftArm.yRot = 0.6F;
                leftFore.xRot = -0.7F - pull * 0.5F;
                rightLeg.xRot = -0.45F;
                leftLeg.xRot = 0.45F;
            }
            case ButcherEntity.SLASHING -> slash(Math.min(t, 100));
            case ButcherEntity.PUSHING -> {
                rightArm.xRot = leftArm.xRot = key(t, 0, 0, 3, 0.6F, 6, -1.6F, 10, -1.4F);
                rightFore.xRot = leftFore.xRot = key(t, 0, -0.25F, 3, -1.6F, 6, 0, 10, 0);
                body.xRot = key(t, 0, 0, 3, -0.2F, 6, 0.4F, 10, 0.2F);
            }
            case ButcherEntity.EATING -> {
                float bite = Mth.sin(t * 1.1F);
                body.xRot = 0.15F + bite * 0.08F;
                rightArm.xRot = -1.5F + bite * 0.15F;
                leftArm.xRot = -1.5F - bite * 0.15F;
                rightArm.yRot = -0.45F;
                leftArm.yRot = 0.45F;
                rightFore.xRot = leftFore.xRot = -1.4F;
            }
            default -> { }
        }

        head.yRot = headYaw * Mth.DEG_TO_RAD - body.yRot;
        head.xRot = headPitch * Mth.DEG_TO_RAD - body.xRot;
        if (entity.getState() == ButcherEntity.EATING) head.xRot += 0.2F + Mth.sin(t * 1.1F) * 0.25F;
        flap.xRot = Math.min(0, Math.min(rightLeg.xRot, leftLeg.xRot)) - body.xRot;
        harpoon.visible = !entity.isHarpoonOut();
    }

    /** Four 25-tick cuts: forehand, backhand, forehand, two-armed finisher. Damage lands on each impact. */
    private void slash(float t) {
        int beat = Math.min(3, (int) (t / 25));
        float p = t - beat * 25;
        float[] raisedYaw = {-0.5F, 0.9F, -0.5F, 0};
        float[] impactYaw = {0.6F, -0.4F, 0.6F, 0};
        float from = beat == 0 ? 0 : impactYaw[beat - 1];
        float up = raisedYaw[beat], down = impactYaw[beat];
        boolean last = beat == 3;

        leftArm.xRot = key(p, 0, -0.5F, 4, -0.5F, 18, last ? -3.0F : -2.5F, 22, last ? -3.1F : -2.7F, 25, -0.5F);
        leftFore.xRot = key(p, 0, -0.1F, 4, -0.1F, 18, -1.2F, 22, -1.3F, 25, -0.1F);
        leftArm.yRot = key(p, 0, from, 4, from, 18, up, 22, up, 25, down);
        body.yRot = key(p, 0, from * 0.6F, 4, from * 0.6F, 18, up * 0.6F, 22, up * 0.6F, 25, down * 0.6F);
        body.xRot = key(p, 0, 0.3F, 18, -0.15F, 22, last ? -0.3F : -0.2F, 25, last ? 0.55F : 0.3F);
        rightArm.xRot = last ? leftArm.xRot + 0.2F : -1.3F;
        rightArm.yRot = -0.2F - body.yRot;
        rightFore.xRot = last ? leftFore.xRot : -0.3F;
        rightLeg.xRot = -0.25F;
        leftLeg.xRot = 0.25F;
    }
}
