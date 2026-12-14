package com.flugel.client;

import com.flugel.FlugelMod;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

import java.util.Map;
import java.util.WeakHashMap;

/**
 * Angel-style white wings that hang down while you walk and lift up while you fly,
 * plus a tilted halo floating beside the top of your head.
 */
public class FlugelWingsLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {

    private static final ResourceLocation WINGS_TEXTURE = new ResourceLocation(FlugelMod.MOD_ID, "textures/entity/wings.png");
    private static final ResourceLocation HALO_TEXTURE = new ResourceLocation(FlugelMod.MOD_ID, "textures/entity/halo.png");

    private final ModelPart wings;
    private final ModelPart leftWing;
    private final ModelPart rightWing;
    private final ModelPart halo;
    private final ModelPart haloTilt;
    private final ModelPart haloRing;

    /** 0 = wings hanging down, 1 = wings raised for flight. Smoothed per player. */
    private final Map<AbstractClientPlayer, Float> raise = new WeakHashMap<>();

    public FlugelWingsLayer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent) {
        super(parent);
        this.wings = buildWings();
        this.leftWing = wings.getChild("left_wing");
        this.rightWing = wings.getChild("right_wing");
        this.halo = buildHalo();
        this.haloTilt = halo.getChild("tilt");
        this.haloRing = haloTilt.getChild("ring");
    }

    // ---------------------------------------------------------------- wings model

    /** One fan of feathers. Feathers hang straight down from the wing root, then fan outward. */
    private static void addFeathers(PartDefinition wing, String name, float sign, int u, float[] len,
                                    float firstAngle, float step, float zStart, float tilt) {
        for (int i = 0; i < len.length; i++) {
            float angle = firstAngle + step * i;
            wing.addOrReplaceChild(name + i,
                    CubeListBuilder.create().texOffs(u, 0)
                            .addBox(-2.0f, 0.0f, zStart, 4.0f, len[i], 0.8f),
                    // outward = +x for the player's left wing, so left rolls negative
                    PartPose.offsetAndRotation(0, 0, 0, tilt, 0, -sign * angle));
        }
    }

    private static ModelPart buildWings() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();

        float[] primary   = {16, 19, 22, 24, 24, 21, 18, 14};
        float[] secondary = {14, 16, 18, 18, 16, 14, 11};
        float[] coverts   = {7, 9, 10, 9, 7};

        for (int side = 0; side < 2; side++) {
            float sign = side == 0 ? 1.0f : -1.0f; // +x is the player's left
            PartDefinition wing = root.addOrReplaceChild(
                    side == 0 ? "left_wing" : "right_wing",
                    CubeListBuilder.create(),
                    PartPose.offset(sign * 1.8f, 2.0f, 2.2f));

            // back layer first, body-side layer last
            addFeathers(wing, "p", sign, 0,  primary,   0.00f, 0.16f, 1.6f, 0.32f);
            addFeathers(wing, "s", sign, 12, secondary, 0.08f, 0.16f, 0.8f, 0.24f);
            addFeathers(wing, "c", sign, 24, coverts,   0.00f, 0.20f, 0.0f, 0.16f);
        }
        return LayerDefinition.create(mesh, 48, 32).bakeRoot();
    }

    // ---------------------------------------------------------------- halo model

    private static ModelPart buildHalo() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        // "tilt" holds the lean; "ring" spins inside it
        PartDefinition tilt = root.addOrReplaceChild("tilt", CubeListBuilder.create(), PartPose.offset(0, -13, 0));
        PartDefinition ring = tilt.addOrReplaceChild("ring", CubeListBuilder.create(), PartPose.ZERO);
        addRing(ring, "outer", 5.5f, 4.9f, 0.0f);
        addRing(ring, "inner", 3.8f, 3.3f, 0.4f);
        addSpikes(ring, 5.9f);
        return LayerDefinition.create(mesh, 16, 16).bakeRoot();
    }

    /** Radiating spikes around the outer ring: 12 of them, long and short alternating. */
    private static void addSpikes(PartDefinition parent, float startRadius) {
        for (int k = 0; k < 12; k++) {
            float phi = (float) (k * Math.PI / 6.0);
            float len = (k % 2 == 0) ? 4.2f : 2.6f;
            float r = startRadius + len / 2.0f;
            float x = r * Mth.cos(phi);
            float z = r * Mth.sin(phi);
            parent.addOrReplaceChild("spike" + k,
                    CubeListBuilder.create().texOffs(0, 0)
                            .addBox(-len / 2.0f, 0.1f, -0.3f, len, 0.6f, 0.6f),
                    PartPose.offsetAndRotation(x, 0.0f, z, 0, -phi, 0));
        }
    }

    /** An octagon ring made of 8 thin boxes. */
    private static void addRing(PartDefinition parent, String name, float radius, float segLen, float yOffset) {
        for (int k = 0; k < 8; k++) {
            float phi = (float) (k * Math.PI / 4.0);
            float x = radius * Mth.cos(phi);
            float z = radius * Mth.sin(phi);
            float yaw = -phi - (float) (Math.PI / 2.0);
            parent.addOrReplaceChild(name + k,
                    CubeListBuilder.create().texOffs(0, 0)
                            .addBox(-segLen / 2.0f, 0.0f, -0.5f, segLen, 0.8f, 1.0f),
                    PartPose.offsetAndRotation(x, yOffset, z, 0, yaw, 0));
        }
    }

    // ---------------------------------------------------------------- rendering

    @Override
    public void render(PoseStack poseStack, MultiBufferSource buffer, int packedLight,
                       AbstractClientPlayer player, float limbSwing, float limbSwingAmount, float partialTick,
                       float ageInTicks, float netHeadYaw, float headPitch) {
        if (!player.hasEffect(FlugelMod.WINGED.get())) return;
        if (player.isInvisible() || player.isSpectator()) return;

        // ----- how raised are the wings? smooth toward the target so they swing up and down
        float target;
        if (player.getAbilities().flying) target = 1.0f;
        else if (!player.onGround()) target = 0.25f;
        else target = 0.0f;
        float cur = Mth.lerp(0.12f, raise.getOrDefault(player, 0.0f), target);
        raise.put(player, cur);

        float lift = cur * 1.82f;                                       // up to about 104 degrees
        float flap = cur * 0.22f * Mth.sin(ageInTicks * 0.45f);         // flapping only while raised
        float idle = (1.0f - cur) * 0.03f * Mth.sin(ageInTicks * 0.07f); // gentle sway while hanging
        float roll = lift + flap + idle;
        leftWing.zRot = -roll;
        rightWing.zRot = roll;

        PlayerModel<AbstractClientPlayer> model = getParentModel();

        // ----- wings follow the torso (tilt with sneaking)
        poseStack.pushPose();
        model.body.translateAndRotate(poseStack);
        VertexConsumer wingConsumer = buffer.getBuffer(RenderType.entityCutoutNoCull(WINGS_TEXTURE));
        wings.render(poseStack, wingConsumer, packedLight, OverlayTexture.NO_OVERLAY, 1.0f, 1.0f, 1.0f, 1.0f);
        poseStack.popPose();

        // ----- halo: tipped to the side, floating above the head
        ModelPart head = model.head;
        poseStack.pushPose();
        poseStack.translate(head.x / 16.0f, head.y / 16.0f, head.z / 16.0f);
        haloTilt.y = -13.0f + 0.5f * Mth.sin(ageInTicks * 0.1f);
        haloTilt.x = 1.5f;
        haloTilt.zRot = 0.50f;   // lean to the side
        haloTilt.xRot = 0.15f;
        haloRing.yRot = ageInTicks * 0.05f;
        VertexConsumer haloConsumer = buffer.getBuffer(RenderType.entityCutoutNoCull(HALO_TEXTURE));
        halo.render(poseStack, haloConsumer, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
        poseStack.popPose();
    }
}
