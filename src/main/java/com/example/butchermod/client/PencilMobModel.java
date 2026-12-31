package com.example.butchermod.client;

import com.example.butchermod.ButcherEntity;
import com.example.butchermod.PenangEntity;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.model.EntityModel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Mob;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Renders the editable Blockbench pencil mesh with a small animated bone hierarchy. */
public abstract class PencilMobModel<T extends Mob> extends EntityModel<T> {
    private static final float PIXEL = 1.0F / 16.0F;
    private static final GeometryData GEOMETRY = loadGeometry();

    private final Bone root = new Bone("root", 0, 0, 0);
    private final Map<String, Bone> bones = new HashMap<>();

    private final Bone body;
    private final Bone eraserCap;
    private final Bone rightArm;
    private final Bone rightForearm;
    private final Bone redLoop;
    private final Bone leftArm;
    private final Bone leftForearm;
    private final Bone rightLeg;
    private final Bone rightShin;
    private final Bone rightFoot;
    private final Bone leftLeg;
    private final Bone leftShin;
    private final Bone leftFoot;

    protected PencilMobModel() {
        bones.put("root", root);
        for (NodeData node : GEOMETRY.nodes) {
            Bone parent = bones.get(node.parent);
            if (parent == null) {
                throw new IllegalStateException("Unknown parent bone '" + node.parent + "' for '" + node.name + "'");
            }
            Bone bone = new Bone(node.name, node.pivot[0], node.pivot[1], node.pivot[2]);
            bone.meshes.addAll(node.meshes);
            parent.children.add(bone);
            bones.put(node.name, bone);
        }

        body = requireBone("body");
        eraserCap = requireBone("eraser_cap");
        rightArm = requireBone("right_arm");
        rightForearm = requireBone("right_forearm");
        redLoop = requireBone("red_loop");
        leftArm = requireBone("left_arm");
        leftForearm = requireBone("left_forearm");
        rightLeg = requireBone("right_leg");
        rightShin = requireBone("right_shin");
        rightFoot = requireBone("right_foot");
        leftLeg = requireBone("left_leg");
        leftShin = requireBone("left_shin");
        leftFoot = requireBone("left_foot");
    }

    private Bone requireBone(String name) {
        Bone bone = bones.get(name);
        if (bone == null) throw new IllegalStateException("Missing pencil bone: " + name);
        return bone;
    }

    @Override
    public void setupAnim(T entity, float limbSwing, float limbSwingAmount,
                          float ageInTicks, float netHeadYaw, float headPitch) {
        reset(root);

        float walk = Mth.cos(limbSwing * 0.72F) * limbSwingAmount;
        float oppositeWalk = -walk;
        float breathing = Mth.sin(ageInTicks * 0.08F);

        // The shaft rolls gently from side to side while the articulated limbs counter-swing.
        body.zRot = walk * 0.075F + breathing * 0.018F;
        body.xRot = Mth.abs(walk) * 0.025F;
        body.yRot = Mth.sin(ageInTicks * 0.045F) * 0.018F;
        rightLeg.xRot = walk * 0.48F;
        leftLeg.xRot = oppositeWalk * 0.48F;
        rightShin.xRot = Math.max(0, -walk) * 0.28F;
        leftShin.xRot = Math.max(0, walk) * 0.28F;
        rightFoot.xRot = -Math.max(0, walk) * 0.16F;
        leftFoot.xRot = -Math.max(0, -walk) * 0.16F;
        rightArm.xRot = -walk * 0.25F;
        leftArm.xRot = walk * 0.25F;
        rightForearm.xRot = -0.08F + Math.max(0, walk) * 0.16F;
        leftForearm.xRot = -0.08F + Math.max(0, -walk) * 0.16F;

        // The cap inherits the shaft sway and has a little independent rubbery wobble.
        eraserCap.zRot = Mth.sin(ageInTicks * 0.22F) * 0.075F - walk * 0.10F;
        eraserCap.xRot = Mth.sin(ageInTicks * 0.17F) * 0.035F;
        redLoop.zRot = Mth.sin(ageInTicks * 0.34F) * 0.11F + walk * 0.06F;

        if (entity instanceof PenangEntity pencil) {
            applyPencilAction(pencil, ageInTicks);
            // The large pencil always wears its eraser on top; it wobbles more while pulling.
            eraserCap.visible = true;
            redLoop.visible = true;
        } else {
            // Small defenders hover and spin. They have no legs, eraser or red pull-loop.
            eraserCap.visible = false;
            redLoop.visible = false;
            rightLeg.visible = false;
            leftLeg.visible = false;
            float hover = Mth.sin(ageInTicks * 0.18F) * 0.045F;
            body.yRot = ageInTicks * 0.20F;
            body.zRot = hover;
            rightArm.zRot = Mth.sin(ageInTicks * 0.30F) * 0.10F;
            leftArm.zRot = -Mth.sin(ageInTicks * 0.30F) * 0.10F;
            rightArm.xRot = -0.22F + Mth.sin(ageInTicks * 0.24F) * 0.12F;
            leftArm.xRot = -0.22F - Mth.sin(ageInTicks * 0.24F) * 0.12F;
            if (entity.getTarget() != null) {
                rightArm.xRot = -0.85F;
                leftArm.xRot = -0.85F;
            }
            if (attackTime > 0.0F) {
                float throwSwing = Mth.sin(attackTime * Mth.PI);
                // The Blockbench chalk prop is attached to the defender's left hand.
                leftArm.xRot = -0.70F - throwSwing * 0.95F;
                leftForearm.xRot = -0.20F - throwSwing * 0.80F;
                body.zRot += throwSwing * 0.08F;
            }
        }
    }

    private void applyPencilAction(PenangEntity entity, float ageInTicks) {
        float time = Math.max(0, ageInTicks - entity.animationStart);
        switch (entity.getState()) {
            case ButcherEntity.AIMING -> {
                body.xRot = -0.08F;
                rightArm.xRot = -0.75F;
                rightArm.yRot = -0.12F;
                rightForearm.xRot = -0.95F;
                leftArm.xRot = -0.35F;
            }
            case ButcherEntity.THROWN -> {
                rightArm.xRot = -1.35F;
                rightArm.yRot = -0.18F;
                rightForearm.xRot = -0.20F;
                leftArm.xRot = -0.35F;
                body.zRot += Mth.sin(time * 0.45F) * 0.035F;
            }
            case ButcherEntity.REELING -> {
                float pull = Mth.sin(time * 0.60F);
                body.xRot = -0.13F + pull * 0.035F;
                body.yRot = -pull * 0.10F;
                rightArm.xRot = -1.45F - pull * 0.12F;
                rightArm.yRot = -body.yRot;
                rightForearm.xRot = -0.45F - pull * 0.16F;
                leftArm.xRot = -0.95F + pull * 0.10F;
                leftForearm.xRot = -0.35F;
                eraserCap.zRot += pull * 0.045F;
            }
            case ButcherEntity.SLASHING, ButcherEntity.CHOPPING -> {
                float swing = Mth.sin(time * 0.32F);
                leftArm.xRot = -1.20F - Mth.abs(swing) * 1.10F;
                leftArm.yRot = swing * 0.32F;
                leftForearm.xRot = -0.60F - Mth.abs(swing) * 0.45F;
                rightArm.xRot = -0.30F;
            }
            case ButcherEntity.PUSHING -> {
                rightArm.xRot = -1.05F;
                leftArm.xRot = -1.05F;
                rightForearm.xRot = -0.45F;
                leftForearm.xRot = -0.45F;
                body.xRot = -0.10F;
            }
            case ButcherEntity.EATING -> {
                float bite = Mth.sin(time * 0.85F);
                body.xRot = 0.10F + bite * 0.04F;
                rightArm.xRot = -1.10F + bite * 0.08F;
                leftArm.xRot = -1.10F - bite * 0.08F;
                rightForearm.xRot = -0.80F;
                leftForearm.xRot = -0.80F;
            }
            default -> { }
        }
    }

    private static void reset(Bone bone) {
        bone.xRot = bone.yRot = bone.zRot = 0;
        bone.visible = true;
        for (Bone child : bone.children) reset(child);
    }

    @Override
    public void renderToBuffer(PoseStack pose, VertexConsumer consumer, int packedLight, int packedOverlay,
                               float red, float green, float blue, float alpha) {
        pose.pushPose();
        // The Blockbench face is on its -Z side. Flip it to Minecraft's mob-forward (+Z) side;
        // this also puts both arms in front of the pencil instead of behind its shaft.
        pose.mulPose(Axis.YP.rotationDegrees(180.0F));
        // Blockbench's model baseline is at y=0; the Minecraft model baseline is at y=24 pixels.
        pose.translate(0, GEOMETRY.rootOffsetY * PIXEL, 0);
        renderBone(root, pose, consumer, packedLight, packedOverlay, red, green, blue, alpha);
        pose.popPose();
    }

    private void renderBone(Bone bone, PoseStack pose, VertexConsumer consumer,
                            int packedLight, int packedOverlay,
                            float red, float green, float blue, float alpha) {
        if (!bone.visible) return;
        pose.pushPose();
        pose.translate(bone.pivotX * PIXEL, bone.pivotY * PIXEL, bone.pivotZ * PIXEL);
        if (bone.zRot != 0) pose.mulPose(Axis.ZP.rotation(bone.zRot));
        if (bone.yRot != 0) pose.mulPose(Axis.YP.rotation(bone.yRot));
        if (bone.xRot != 0) pose.mulPose(Axis.XP.rotation(bone.xRot));

        Matrix4f matrix = pose.last().pose();
        Matrix3f normalMatrix = pose.last().normal();
        for (Mesh mesh : bone.meshes) {
            for (float[][] face : mesh.faces) {
                renderFace(face, matrix, normalMatrix, consumer, packedLight, packedOverlay,
                        red, green, blue, alpha);
            }
        }
        for (Bone child : bone.children) {
            renderBone(child, pose, consumer, packedLight, packedOverlay, red, green, blue, alpha);
        }
        pose.popPose();
    }

    /** Each corner stores model-local x/y/z and atlas u/v in Blockbench pixels. */
    private static void renderFace(float[][] face, Matrix4f matrix, Matrix3f normalMatrix,
                                   VertexConsumer consumer, int packedLight, int packedOverlay,
                                   float red, float green, float blue, float alpha) {
        if (face.length < 3) return;
        float ax = face[1][0] - face[0][0];
        float ay = face[1][1] - face[0][1];
        float az = face[1][2] - face[0][2];
        float bx = face[2][0] - face[0][0];
        float by = face[2][1] - face[0][1];
        float bz = face[2][2] - face[0][2];
        float nx = ay * bz - az * by;
        float ny = az * bx - ax * bz;
        float nz = ax * by - ay * bx;
        float length = Mth.sqrt(nx * nx + ny * ny + nz * nz);
        if (length < 1.0E-6F) return;
        nx /= length;
        ny /= length;
        nz /= length;

        for (float[] corner : face) {
            consumer.vertex(matrix, corner[0] * PIXEL, corner[1] * PIXEL, corner[2] * PIXEL)
                    .color(red, green, blue, alpha)
                    .uv(corner[3] / GEOMETRY.textureWidth, corner[4] / GEOMETRY.textureHeight)
                    .overlayCoords(packedOverlay)
                    .uv2(packedLight)
                    .normal(normalMatrix, nx, ny, nz)
                    .endVertex();
        }
    }

    private static GeometryData loadGeometry() {
        String resource = "/assets/butchermod/models/entity/pencil_mesh.json";
        try (InputStream stream = PencilMobModel.class.getResourceAsStream(resource)) {
            if (stream == null) throw new IllegalStateException("Missing pencil mesh resource: " + resource);
            JsonObject json = JsonParser.parseReader(new InputStreamReader(stream, StandardCharsets.UTF_8)).getAsJsonObject();
            int textureWidth = json.get("texture_width").getAsInt();
            int textureHeight = json.get("texture_height").getAsInt();
            float rootOffsetY = json.get("root_offset_y").getAsFloat();
            List<NodeData> nodes = new ArrayList<>();
            for (JsonElement nodeElement : json.getAsJsonArray("nodes")) {
                JsonObject node = nodeElement.getAsJsonObject();
                String name = node.get("name").getAsString();
                String parent = node.get("parent").getAsString();
                float[] pivot = readVector(node.getAsJsonArray("pivot"));
                List<Mesh> meshes = new ArrayList<>();
                for (JsonElement meshElement : node.getAsJsonArray("meshes")) {
                    JsonArray faceArray = meshElement.getAsJsonObject().getAsJsonArray("faces");
                    List<float[][]> faces = new ArrayList<>();
                    for (JsonElement faceElement : faceArray) {
                        JsonArray cornerArray = faceElement.getAsJsonArray();
                        float[][] corners = new float[cornerArray.size()][5];
                        for (int i = 0; i < cornerArray.size(); i++) {
                            JsonArray corner = cornerArray.get(i).getAsJsonArray();
                            for (int j = 0; j < 5; j++) corners[i][j] = corner.get(j).getAsFloat();
                        }
                        faces.add(corners);
                    }
                    meshes.add(new Mesh(faces));
                }
                nodes.add(new NodeData(name, parent, pivot, meshes));
            }
            return new GeometryData(textureWidth, textureHeight, rootOffsetY, nodes);
        } catch (Exception exception) {
            throw new IllegalStateException("Could not load the pencil Blockbench mesh", exception);
        }
    }

    private static float[] readVector(JsonArray array) {
        return new float[]{array.get(0).getAsFloat(), array.get(1).getAsFloat(), array.get(2).getAsFloat()};
    }

    private static final class GeometryData {
        final int textureWidth;
        final int textureHeight;
        final float rootOffsetY;
        final List<NodeData> nodes;
        GeometryData(int textureWidth, int textureHeight, float rootOffsetY, List<NodeData> nodes) {
            this.textureWidth = textureWidth;
            this.textureHeight = textureHeight;
            this.rootOffsetY = rootOffsetY;
            this.nodes = nodes;
        }
    }

    private static final class NodeData {
        final String name;
        final String parent;
        final float[] pivot;
        final List<Mesh> meshes;
        NodeData(String name, String parent, float[] pivot, List<Mesh> meshes) {
            this.name = name;
            this.parent = parent;
            this.pivot = pivot;
            this.meshes = meshes;
        }
    }

    private static final class Mesh {
        final List<float[][]> faces;
        Mesh(List<float[][]> faces) { this.faces = faces; }
    }

    private static final class Bone {
        final String name;
        final float pivotX, pivotY, pivotZ;
        final List<Mesh> meshes = new ArrayList<>();
        final List<Bone> children = new ArrayList<>();
        float xRot, yRot, zRot;
        boolean visible = true;
        Bone(String name, float pivotX, float pivotY, float pivotZ) {
            this.name = name;
            this.pivotX = pivotX;
            this.pivotY = pivotY;
            this.pivotZ = pivotZ;
        }
    }
}
