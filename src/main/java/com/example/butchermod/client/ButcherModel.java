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

/** Geometry is generated; animations are keyframes in ticks. Negative arm xRot raises forward. */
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
        harpoon = leftFore.getChild("harpoon");
        rightLeg = root.getChild("right_leg");
        leftLeg = root.getChild("left_leg");
    }

    public static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(0, 31).addBox(-6.5F, -1F, -5F, 13F, 2F, 10F),
                PartPose.offsetAndRotation(0F, 14F, 0F, 0F, 0F, 0F));
        PartDefinition belly = body.addOrReplaceChild("belly", CubeListBuilder.create()
                .texOffs(0, 16).addBox(-6F, -6F, -4.5F, 12F, 6F, 9F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        PartDefinition chest = body.addOrReplaceChild("chest", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-7F, -14F, -4F, 14F, 8F, 8F)
                .texOffs(24, 55).addBox(-4F, -12F, -4.6F, 8F, 6F, 1F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        PartDefinition flap = body.addOrReplaceChild("flap", CubeListBuilder.create()
                .texOffs(46, 31).addBox(-5F, 0F, -0.5F, 10F, 11F, 1F),
                PartPose.offsetAndRotation(0F, -6F, -4.8F, 0F, 0F, 0F));
        PartDefinition head = body.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(44, 0).addBox(-4F, -8F, -4F, 8F, 8F, 8F)
                .texOffs(72, 64).addBox(-4F, -6F, -4.5F, 8F, 1F, 1F)
                .texOffs(0, 64).addBox(-3.5F, -2.5F, -4.6F, 7F, 3F, 1F),
                PartPose.offsetAndRotation(0F, -14F, -1F, 0F, 0F, 0F));
        PartDefinition right_arm = body.addOrReplaceChild("right_arm", CubeListBuilder.create()
                .texOffs(42, 16).addBox(-5F, -2F, -2.5F, 5F, 8F, 5F),
                PartPose.offsetAndRotation(-7F, -12F, 0F, 0F, 0F, 0F));
        PartDefinition right_forearm = right_arm.addOrReplaceChild("right_forearm", CubeListBuilder.create()
                .texOffs(62, 16).addBox(-2.5F, 0F, -2.5F, 5F, 8F, 5F, new CubeDeformation(0.2F)),
                PartPose.offsetAndRotation(-2.5F, 6F, 0F, 0F, 0F, 0F));
        PartDefinition cleaver = right_forearm.addOrReplaceChild("cleaver", CubeListBuilder.create()
                .texOffs(42, 55).addBox(-1F, 5.5F, -6F, 2F, 2F, 5F)
                .texOffs(72, 43).addBox(-1F, 5F, -14F, 2F, 1F, 8F)
                .texOffs(76, 0).addBox(-0.5F, 6F, -14F, 1F, 8F, 8F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        PartDefinition left_arm = body.addOrReplaceChild("left_arm", CubeListBuilder.create()
                .texOffs(82, 16).addBox(0F, -2F, -2.5F, 5F, 8F, 5F)
                .texOffs(48, 43).addBox(-0.5F, -3F, -3F, 6F, 4F, 6F),
                PartPose.offsetAndRotation(7F, -12F, 0F, 0F, 0F, 0F));
        PartDefinition left_forearm = left_arm.addOrReplaceChild("left_forearm", CubeListBuilder.create()
                .texOffs(102, 16).addBox(-2.5F, 0F, -2.5F, 5F, 8F, 5F, new CubeDeformation(0.2F))
                .texOffs(24, 43).addBox(-3F, 2F, -3F, 6F, 5F, 6F)
                .texOffs(56, 55).addBox(-1.5F, 0F, 2F, 3F, 4F, 2F),
                PartPose.offsetAndRotation(2.5F, 6F, 0F, 0F, 0F, 0F));
        PartDefinition harpoon = left_forearm.addOrReplaceChild("harpoon", CubeListBuilder.create()
                .texOffs(66, 55).addBox(-1F, 7F, -1F, 2F, 4F, 2F)
                .texOffs(16, 64).addBox(-2F, 11F, -0.5F, 4F, 3F, 1F)
                .texOffs(50, 64).addBox(-1F, 14F, -0.5F, 2F, 2F, 1F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        PartDefinition barb_out = harpoon.addOrReplaceChild("barb_out", CubeListBuilder.create()
                .texOffs(74, 55).addBox(0F, -4F, -0.5F, 1F, 4F, 1F),
                PartPose.offsetAndRotation(2F, 12F, 0F, 0F, 0F, 0.5F));
        PartDefinition barb_in = harpoon.addOrReplaceChild("barb_in", CubeListBuilder.create()
                .texOffs(78, 55).addBox(-1F, -4F, -0.5F, 1F, 4F, 1F),
                PartPose.offsetAndRotation(-2F, 12F, 0F, 0F, 0F, -0.5F));
        PartDefinition right_leg = root.addOrReplaceChild("right_leg", CubeListBuilder.create()
                .texOffs(68, 31).addBox(-2.5F, 0F, -2.5F, 5F, 7F, 5F)
                .texOffs(92, 43).addBox(-3F, 7F, -3.5F, 6F, 3F, 6F),
                PartPose.offsetAndRotation(-3.2F, 14F, 0F, 0F, 0F, 0F));
        PartDefinition left_leg = root.addOrReplaceChild("left_leg", CubeListBuilder.create()
                .texOffs(88, 31).addBox(-2.5F, 0F, -2.5F, 5F, 7F, 5F)
                .texOffs(0, 55).addBox(-3F, 7F, -3.5F, 6F, 3F, 6F),
                PartPose.offsetAndRotation(3.2F, 14F, 0F, 0F, 0F, 0F));
        return LayerDefinition.create(mesh, 128, 128);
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
        rightLeg.xRot = walk * 1.1F;
        leftLeg.xRot = -walk * 1.1F;
        body.zRot = walk * 0.1F;
        body.y -= Math.abs(Mth.sin(limbSwing * 0.55F)) * limbSwingAmount * 0.8F;
        rightArm.xRot = -walk * 0.5F;
        leftArm.xRot = walk * 0.5F;
        rightArm.zRot = 0.08F + breath * 0.03F;
        leftArm.zRot = -rightArm.zRot;
        rightFore.xRot = -0.35F;
        leftFore.xRot = -0.35F;

        float t = Math.max(0, age - entity.animationStart);
        switch (entity.getState()) {
            case ButcherEntity.CHOPPING -> {
                rightArm.xRot = key(t, 0, 0, 7, -2.7F, 10, -0.7F, 13, -0.6F, 18, 0);
                rightFore.xRot = key(t, 0, -0.35F, 7, -1.2F, 10, -0.1F, 18, -0.35F);
                body.xRot = key(t, 0, 0, 7, -0.15F, 10, 0.35F, 13, 0.3F, 18, 0);
                body.yRot = key(t, 0, 0, 7, 0.4F, 10, -0.3F, 18, 0);
                leftArm.xRot = key(t, 0, 0, 7, -0.5F, 10, 0.4F, 18, 0);
            }
            case ButcherEntity.AIMING -> {
                body.yRot = key(t, 0, 0, 13, -0.55F, 17, -0.6F, 20, 0.3F);
                body.xRot = key(t, 0, 0, 13, -0.15F, 20, 0.2F);
                leftArm.xRot = key(t, 0, 0, 13, 0.7F, 17, 0.8F, 20, -1.57F);
                leftFore.xRot = key(t, 0, -0.35F, 13, -1.7F, 17, -1.8F, 20, 0);
                leftArm.yRot = -body.yRot * key(t, 13, 0, 20, 1);
                leftArm.zRot = 0;
                rightArm.xRot = key(t, 0, 0, 13, -1.2F, 20, 0.5F);
            }
            case ButcherEntity.THROWN -> {
                body.yRot = key(t, 0, 0.3F, 6, 0.15F);
                leftArm.xRot = key(t, 0, -1.57F, 2, -1.15F, 7, -1.57F); // recoil
                leftArm.yRot = -body.yRot;
                leftArm.zRot = 0;
                leftFore.xRot = 0;
                rightArm.xRot = key(t, 0, 0.5F, 6, -0.3F);
                rightLeg.xRot = 0.35F;
                leftLeg.xRot = -0.35F;
            }
            case ButcherEntity.REELING -> {
                float pull = Mth.sin(t * 0.7F);
                body.xRot = -0.22F + pull * 0.08F;
                body.yRot = pull * 0.2F;
                leftArm.xRot = -1.57F - body.xRot;
                leftArm.yRot = -body.yRot;
                leftArm.zRot = 0;
                leftFore.xRot = 0;
                rightArm.xRot = -1.3F + pull * 0.35F;
                rightArm.yRot = -0.6F;
                rightFore.xRot = -0.7F - pull * 0.5F;
                rightLeg.xRot = 0.45F;
                leftLeg.xRot = -0.45F;
            }
            case ButcherEntity.SLASHING -> slash(Math.min(t, 100));
            case ButcherEntity.PUSHING -> {
                rightArm.xRot = leftArm.xRot = key(t, 0, 0, 3, 0.6F, 6, -1.6F, 10, -1.4F);
                rightFore.xRot = leftFore.xRot = key(t, 0, -0.35F, 3, -1.6F, 6, 0, 10, 0);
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
        float[] raisedYaw = {0.5F, -0.9F, 0.5F, 0};
        float[] impactYaw = {-0.6F, 0.4F, -0.6F, 0};
        float from = beat == 0 ? 0 : impactYaw[beat - 1];
        float up = raisedYaw[beat], down = impactYaw[beat];
        boolean last = beat == 3;

        rightArm.xRot = key(p, 0, -0.5F, 4, -0.5F, 18, last ? -3.0F : -2.5F, 22, last ? -3.1F : -2.7F, 25, -0.5F);
        rightFore.xRot = key(p, 0, -0.1F, 4, -0.1F, 18, -1.2F, 22, -1.3F, 25, -0.1F);
        rightArm.yRot = key(p, 0, from, 4, from, 18, up, 22, up, 25, down);
        body.yRot = key(p, 0, from * 0.6F, 4, from * 0.6F, 18, up * 0.6F, 22, up * 0.6F, 25, down * 0.6F);
        body.xRot = key(p, 0, 0.3F, 18, -0.15F, 22, last ? -0.3F : -0.2F, 25, last ? 0.55F : 0.3F);
        leftArm.xRot = last ? rightArm.xRot + 0.2F : -1.3F;
        leftArm.yRot = 0.2F - body.yRot;
        leftFore.xRot = last ? rightFore.xRot : -0.3F;
        rightLeg.xRot = 0.25F;
        leftLeg.xRot = -0.25F;
    }
}
