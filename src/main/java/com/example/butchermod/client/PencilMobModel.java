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
            Bone bone = new Bone(node.name, node.pivot[0], node.pivot[1], node.pivot[2],
                    (float) Math.toRadians(node.rotation[0]),
                    (float) Math.toRadians(node.rotation[1]),
                    (float) Math.toRadians(node.rotation[2]));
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

        float walk = Mth.clamp(limbSwingAmount, 0.0F, 1.0F);
        float gait = limbSwing * 0.6662F;
        float stride = Mth.cos(gait) * walk;
        float breathing = Mth.sin(ageInTicks * 0.055F);

        if (entity instanceof PenangEntity pencil) {
            // Restrained biped gait: the hips alternate, knees only flex on the
            // recovering leg, and the arms counter-swing. The body stays upright.
            root.y = -Mth.abs(Mth.sin(gait * 2.0F)) * 0.12F * walk
                    + breathing * 0.025F;
            body.xRot = -0.018F * walk + breathing * 0.003F;
            body.zRot = Mth.sin(gait * 2.0F) * 0.014F * walk
                    + breathing * 0.005F;
            body.yRot = Mth.sin(gait) * 0.009F * walk;

            rightLeg.xRot = stride * 0.48F;
            leftLeg.xRot = -stride * 0.48F;
            rightShin.xRot = Mth.clamp(-stride, 0.0F, 1.0F) * 0.28F;
            leftShin.xRot = Mth.clamp(stride, 0.0F, 1.0F) * 0.28F;
            rightFoot.xRot = -(rightLeg.xRot + rightShin.xRot) * 0.62F;
            leftFoot.xRot = -(leftLeg.xRot + leftShin.xRot) * 0.62F;

            rightArm.xRot = -stride * 0.22F;
            leftArm.xRot = stride * 0.22F;
            rightArm.zRot = -0.018F + Mth.sin(gait) * 0.012F * walk;
            leftArm.zRot = 0.018F - Mth.sin(gait) * 0.012F * walk;
            rightForearm.xRot = -0.07F + Mth.clamp(stride, 0.0F, 1.0F) * 0.10F;
            leftForearm.xRot = -0.07F + Mth.clamp(-stride, 0.0F, 1.0F) * 0.10F;

            // The cap and elastic band inherit the same subtle shaft motion.
            eraserCap.zRot = body.zRot * 0.60F + Mth.sin(ageInTicks * 0.075F) * 0.008F;
            eraserCap.xRot = body.xRot * 0.45F;
            redLoop.zRot = rightArm.zRot + rightForearm.xRot * 0.16F;
            eraserCap.visible = true;
            redLoop.visible = true;

            applyPencilAction(pencil, ageInTicks);
        } else if (entity instanceof com.example.butchermod.SmallPenangEntity defender) {
            // Flying defenders do not walk. Their flight has a gentle bob and
            // slight banking; the entity's yaw already follows its orbit/target.
            eraserCap.visible = false;
            redLoop.visible = false;
            rightLeg.visible = false;
            leftLeg.visible = false;
            rightShin.visible = false;
            leftShin.visible = false;
            rightFoot.visible = false;
            leftFoot.visible = false;

            root.y = Mth.sin(ageInTicks * 0.10F) * 0.08F;
            body.xRot = Mth.sin(ageInTicks * 0.045F) * 0.018F;
            body.yRot = Mth.sin(ageInTicks * 0.035F) * 0.045F;
            body.zRot = Mth.sin(ageInTicks * 0.11F) * 0.022F;
            rightArm.xRot = -0.16F + Mth.sin(ageInTicks * 0.10F) * 0.035F;
            leftArm.xRot = -0.16F - Mth.sin(ageInTicks * 0.10F) * 0.035F;
            rightArm.zRot = -0.025F;
            leftArm.zRot = 0.025F;
            rightForearm.xRot = -0.08F;
            leftForearm.xRot = -0.08F;

            float throwProgress = defender.getChalkAttackProgress(ageInTicks);
            if (throwProgress < 1.0F) {
                // An 18-tick throw: draw the chalk back, release at 7 ticks,
                // follow through, then return naturally to neutral. The release
                // key matches SmallPenangEntity.CHALK_WINDUP_TICKS exactly.
                leftArm.xRot = sampleKeys(throwProgress,
                        0.00F, -0.12F,
                        0.16F, -0.34F,
                        0.30F, -0.78F,
                        0.375F, -1.08F,
                        0.49F, -0.76F,
                        0.68F, -0.40F,
                        0.86F, -0.20F,
                        1.00F, -0.12F);
                leftArm.yRot = sampleKeys(throwProgress,
                        0.00F, 0.00F,
                        0.30F, -0.035F,
                        0.40F, 0.055F,
                        0.70F, 0.018F,
                        1.00F, 0.00F);
                leftForearm.xRot = sampleKeys(throwProgress,
                        0.00F, -0.06F,
                        0.16F, -0.24F,
                        0.30F, -0.66F,
                        0.375F, -0.12F,
                        0.52F, -0.34F,
                        0.76F, -0.18F,
                        1.00F, -0.06F);
                rightArm.xRot = sampleKeys(throwProgress,
                        0.00F, -0.16F,
                        0.22F, -0.02F,
                        0.38F, 0.13F,
                        0.55F, 0.08F,
                        0.78F, -0.08F,
                        1.00F, -0.16F);
                rightForearm.xRot = sampleKeys(throwProgress,
                        0.00F, -0.08F,
                        0.30F, -0.16F,
                        0.48F, -0.02F,
                        0.76F, -0.06F,
                        1.00F, -0.08F);
                body.xRot = sampleKeys(throwProgress,
                        0.00F, 0.00F,
                        0.22F, -0.018F,
                        0.375F, 0.038F,
                        0.58F, 0.018F,
                        0.82F, -0.006F,
                        1.00F, 0.00F);
                body.zRot += sampleKeys(throwProgress,
                        0.00F, 0.00F,
                        0.25F, -0.016F,
                        0.40F, 0.026F,
                        0.66F, 0.010F,
                        1.00F, 0.00F);
            }
        }
    }

    private void applyPencilAction(PenangEntity entity, float ageInTicks) {
        float time = Math.max(0.0F, ageInTicks - entity.animationStart);
        switch (entity.getState()) {
            case ButcherEntity.AIMING -> {
                float windup = smooth(time / 14.0F);
                body.xRot = Mth.lerp(windup, body.xRot, 0.032F);
                rightArm.xRot = Mth.lerp(windup, rightArm.xRot, -0.86F);
                rightArm.yRot = Mth.lerp(windup, rightArm.yRot, -0.065F);
                rightForearm.xRot = Mth.lerp(windup, rightForearm.xRot, -0.56F);
                leftArm.xRot = Mth.lerp(windup, leftArm.xRot, -0.24F);
                leftForearm.xRot = Mth.lerp(windup, leftForearm.xRot, -0.10F);
            }
            case ButcherEntity.THROWN -> {
                float release = Mth.clamp(time / 11.0F, 0.0F, 1.0F);
                body.xRot = sampleKeys(release,
                        0.00F, 0.028F, 0.24F, -0.052F, 0.55F, -0.026F, 1.00F, 0.00F);
                rightArm.xRot = sampleKeys(release,
                        0.00F, -0.88F, 0.22F, -1.12F, 0.42F, -0.36F, 0.68F, -0.54F, 1.00F, -0.24F);
                rightArm.yRot = sampleKeys(release,
                        0.00F, -0.05F, 0.38F, -0.12F, 0.72F, -0.02F, 1.00F, 0.00F);
                rightForearm.xRot = sampleKeys(release,
                        0.00F, -0.55F, 0.22F, -0.72F, 0.43F, -0.16F, 0.72F, -0.27F, 1.00F, -0.08F);
                leftArm.xRot = Mth.lerp(smooth(release), -0.22F, 0.10F);
                leftForearm.xRot = -0.08F;
                eraserCap.zRot += Mth.sin(time * 0.09F) * 0.012F;
            }
            case ButcherEntity.REELING -> {
                float pull = Mth.sin(time * 0.105F);
                body.xRot = -0.038F + pull * 0.010F;
                body.yRot = -pull * 0.025F;
                rightArm.xRot = -0.92F - pull * 0.055F;
                rightArm.yRot = -body.yRot * 0.75F;
                rightForearm.xRot = -0.30F - pull * 0.045F;
                leftArm.xRot = -0.42F + pull * 0.035F;
                leftForearm.xRot = -0.14F;
                eraserCap.zRot += pull * 0.018F;
                redLoop.zRot += pull * 0.035F;
            }
            case ButcherEntity.SLASHING -> {
                // Four distinct, evenly spaced strokes during the five-second combo.
                float cycle = (time % 25.0F) / 25.0F;
                leftArm.xRot = sampleKeys(cycle,
                        0.00F, -0.16F,
                        0.26F, 0.12F,
                        0.46F, -1.28F,
                        0.68F, -0.64F,
                        0.86F, -0.32F,
                        1.00F, -0.16F);
                leftArm.yRot = sampleKeys(cycle,
                        0.00F, 0.00F, 0.30F, -0.12F, 0.50F, 0.18F, 1.00F, 0.00F);
                leftForearm.xRot = sampleKeys(cycle,
                        0.00F, -0.06F, 0.26F, -0.48F, 0.46F, -0.14F, 0.72F, -0.24F, 1.00F, -0.06F);
                body.xRot = sampleKeys(cycle,
                        0.00F, -0.010F, 0.28F, 0.022F, 0.48F, -0.045F, 0.76F, -0.012F, 1.00F, -0.010F);
                rightArm.xRot = -0.16F + Mth.sin(cycle * Mth.PI) * 0.07F;
            }
            case ButcherEntity.CHOPPING -> {
                float cycle = Mth.clamp(time / 18.0F, 0.0F, 1.0F);
                leftArm.xRot = sampleKeys(cycle,
                        0.00F, -0.14F,
                        0.28F, 0.16F,
                        0.54F, -1.30F,
                        0.80F, -0.56F,
                        1.00F, -0.14F);
                leftForearm.xRot = sampleKeys(cycle,
                        0.00F, -0.04F,
                        0.28F, -0.52F,
                        0.54F, -0.12F,
                        0.82F, -0.24F,
                        1.00F, -0.04F);
                body.xRot = sampleKeys(cycle,
                        0.00F, -0.008F, 0.28F, 0.025F, 0.54F, -0.048F, 0.86F, -0.014F, 1.00F, -0.008F);
                rightArm.xRot = 0.07F;
            }
            case ButcherEntity.PUSHING -> {
                body.xRot = 0.06F;
                rightArm.xRot = -0.92F;
                leftArm.xRot = -0.92F;
                rightForearm.xRot = -0.32F;
                leftForearm.xRot = -0.32F;
            }
            case ButcherEntity.EATING -> {
                float chew = Mth.sin(time * 0.34F);
                body.xRot = 0.055F + chew * 0.022F;
                body.zRot += Mth.sin(time * 0.17F) * 0.012F;
                rightArm.xRot = -0.88F + chew * 0.055F;
                leftArm.xRot = -0.88F - chew * 0.055F;
                rightForearm.xRot = -0.56F;
                leftForearm.xRot = -0.56F;
            }
            default -> { }
        }
    }

    private static float smooth(float value) {
        float t = Mth.clamp(value, 0.0F, 1.0F);
        return t * t * (3.0F - 2.0F * t);
    }

    /** Smoothly interpolates a list of time/value keyframes (time is normalized 0..1). */
    private static float sampleKeys(float time, float... keys) {
        if (keys.length < 4 || (keys.length & 1) != 0) return 0.0F;
        if (time <= keys[0]) return keys[1];
        for (int i = 0; i < keys.length - 2; i += 2) {
            float t0 = keys[i];
            float v0 = keys[i + 1];
            float t1 = keys[i + 2];
            float v1 = keys[i + 3];
            if (time <= t1) {
                float span = Math.max(1.0E-5F, t1 - t0);
                return Mth.lerp(smooth((time - t0) / span), v0, v1);
            }
        }
        return keys[keys.length - 1];
    }

    private static void reset(Bone bone) {
        bone.xRot = bone.yRot = bone.zRot = 0;
        bone.x = bone.y = bone.z = 0;
        bone.visible = true;
        for (Bone child : bone.children) reset(child);
    }

    @Override
    public void renderToBuffer(PoseStack pose, VertexConsumer consumer, int packedLight, int packedOverlay,
                               float red, float green, float blue, float alpha) {
        pose.pushPose();
        // The Blockbench face is already on local -Z, the standard forward
        // side for Minecraft entity models. Do not add a 180-degree mirror: it
        // swaps left/right limbs and moves the rubber-band hand to the wrong side.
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
        pose.translate((bone.pivotX + bone.x) * PIXEL,
                (bone.pivotY + bone.y) * PIXEL,
                (bone.pivotZ + bone.z) * PIXEL);
        // Blockbench's source is Y-up; the runtime mesh reflects Y to Minecraft's
        // Y-down convention. Under that reflection X/Z rotation angles must change
        // sign, while Y rotation is unchanged. Apply this to every bone so face,
        // arms, legs, hands, chalk and the rubber loop keep one shared forward axis.
        float xRotation = bone.baseXRot - bone.xRot;
        float yRotation = bone.baseYRot + bone.yRot;
        float zRotation = bone.baseZRot - bone.zRot;
        if (zRotation != 0) pose.mulPose(Axis.ZP.rotation(zRotation));
        if (yRotation != 0) pose.mulPose(Axis.YP.rotation(yRotation));
        if (xRotation != 0) pose.mulPose(Axis.XP.rotation(xRotation));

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
        // Blockbench uses Y-up coordinates; this mesh is converted to Minecraft's
        // Y-down model space when it is generated. That reflection reverses winding.
        // Reverse each polygon here and invert its normal so the visible/outside side
        // remains the face authored in Blockbench (the face with the eyes and mouth).
        nx = -nx / length;
        ny = -ny / length;
        nz = -nz / length;

        for (int i = face.length - 1; i >= 0; i--) {
            float[] corner = face[i];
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
                float[] rotation = node.has("rotation")
                        ? readVector(node.getAsJsonArray("rotation")) : new float[]{0, 0, 0};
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
                nodes.add(new NodeData(name, parent, pivot, rotation, meshes));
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
        final float[] rotation;
        final List<Mesh> meshes;
        NodeData(String name, String parent, float[] pivot, float[] rotation, List<Mesh> meshes) {
            this.name = name;
            this.parent = parent;
            this.pivot = pivot;
            this.rotation = rotation;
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
        float x, y, z;
        final float baseXRot, baseYRot, baseZRot;
        boolean visible = true;
        Bone(String name, float pivotX, float pivotY, float pivotZ) {
            this(name, pivotX, pivotY, pivotZ, 0.0F, 0.0F, 0.0F);
        }
        Bone(String name, float pivotX, float pivotY, float pivotZ,
             float baseXRot, float baseYRot, float baseZRot) {
            this.name = name;
            this.pivotX = pivotX;
            this.pivotY = pivotY;
            this.pivotZ = pivotZ;
            this.baseXRot = baseXRot;
            this.baseYRot = baseYRot;
            this.baseZRot = baseZRot;
        }
    }
}
