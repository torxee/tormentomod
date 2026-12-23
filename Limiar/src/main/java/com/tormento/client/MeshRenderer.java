package com.tormento.client;

import com.google.gson.Gson;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.tormento.Tormento;
import com.tormento.entity.HorrorEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;

/** Renderiza malhas orgânicas próprias (JSON), com animação procedural por parte. */
public class MeshRenderer<T extends HorrorEntity> extends EntityRenderer<T> {
    private static class Part { String anim; float[] pivot; float phase; boolean glow; float[] v; }
    private static class Mesh { Part[] parts; }

    private final ResourceLocation textura, olhos, modelo;
    private Mesh mesh;

    public MeshRenderer(EntityRendererProvider.Context ctx, String nome) {
        super(ctx);
        textura = new ResourceLocation(Tormento.ID, "textures/entity/" + nome + ".png");
        olhos = new ResourceLocation(Tormento.ID, "textures/entity/olho.png");
        modelo = new ResourceLocation(Tormento.ID, "meshes/" + nome + ".json");
    }

    private Mesh mesh() {
        if (mesh == null) {
            try (Reader r = new InputStreamReader(Minecraft.getInstance().getResourceManager().open(modelo), StandardCharsets.UTF_8)) {
                mesh = new Gson().fromJson(r, Mesh.class);
            } catch (Exception ex) {
                throw new IllegalStateException("Malha ausente: " + modelo, ex);
            }
        }
        return mesh;
    }

    @Override
    public boolean shouldRender(T e, Frustum f, double x, double y, double z) {
        var eu = Minecraft.getInstance().player;
        if (e.somenteAlvo() && (eu == null || !eu.getUUID().equals(e.alvoId()))) return false;
        return super.shouldRender(e, f, x, y, z);
    }

    @Override
    public void render(T e, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        float t = e.tickCount + partial;
        float corpo = Mth.rotLerp(partial, e.yBodyRotO, e.yBodyRot);
        float andar = e.walkAnimation.position(partial);
        float forca = Math.min(1f, e.walkAnimation.speed(partial));
        boolean colosso = e.getBbHeight() > 20;
        if (colosso) { andar = t * 0.12f; forca = 0.8f; }

        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(-corpo));
        for (Part part : mesh().parts) {
            pose.pushPose();
            pose.translate(part.pivot[0], part.pivot[1], part.pivot[2]);
            animar(pose, part, t + part.phase * 37, andar, forca);
            pose.translate(-part.pivot[0], -part.pivot[1], -part.pivot[2]);
            VertexConsumer vc = buffers.getBuffer(part.glow ? RenderType.eyes(olhos) : RenderType.entityCutoutNoCull(textura));
            desenhar(pose, vc, part.v, part.glow ? LightTexture.FULL_BRIGHT : light);
            pose.popPose();
        }
        pose.popPose();
        super.render(e, yaw, partial, pose, buffers, light);
    }

    private static void animar(PoseStack p, Part part, float t, float andar, float forca) {
        float s = part.phase * Mth.PI;
        switch (part.anim) {
            case "perna" -> p.mulPose(Axis.XP.rotation(Mth.sin(andar * 0.66f + s) * 0.55f * forca));
            case "braco" -> {
                p.mulPose(Axis.XP.rotation(Mth.sin(t * 0.031f + s) * 0.07f + Mth.cos(andar * 0.5f + s) * 0.4f * forca));
                p.mulPose(Axis.ZP.rotation(Mth.sin(t * 0.023f + s) * 0.04f));
            }
            case "tentaculo" -> {
                p.mulPose(Axis.XP.rotation(Mth.sin(t * 0.07f + s) * 0.28f));
                p.mulPose(Axis.ZP.rotation(Mth.cos(t * 0.053f + s) * 0.28f));
            }
            case "cabeca" -> {
                // longas pausas, depois um espasmo
                float espasmo = (t % 97) < 5 ? Mth.sin(t * 2.4f) * 0.35f : 0;
                p.mulPose(Axis.ZP.rotation(Mth.sin(t * 0.017f) * 0.22f + espasmo));
            }
            case "respira" -> {
                float k = 1f + Mth.sin(t * 0.08f) * 0.035f;
                p.scale(k, 1f, k);
            }
            default -> {}
        }
    }

    private static void desenhar(PoseStack pose, VertexConsumer vc, float[] v, int light) {
        Matrix4f m = pose.last().pose();
        Matrix3f n = pose.last().normal();
        for (int i = 0; i + 7 < v.length; i += 8) {
            vc.vertex(m, v[i], v[i + 1], v[i + 2]).color(255, 255, 255, 255).uv(v[i + 3], v[i + 4])
              .overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(n, v[i + 5], v[i + 6], v[i + 7]).endVertex();
        }
    }

    @Override
    public ResourceLocation getTextureLocation(T e) { return textura; }
}
