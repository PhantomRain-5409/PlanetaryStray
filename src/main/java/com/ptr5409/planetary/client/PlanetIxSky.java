package com.ptr5409.planetary.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.ptr5409.planetary.PlanetaryStray;
import com.ptr5409.planetary.worldgen.PlanetIx;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix4f;

// 雾晕固定在 +X 地平线，条带从该方向横向舒展；与实体冰云分层绘制。
@Mod.EventBusSubscriber(modid = PlanetaryStray.MOD_ID, value = Dist.CLIENT)
public final class PlanetIxSky {
    private static final double TAU = Math.PI * 2.0;
    private static final double RADIUS = 180.0;
    private static final double[] PROFILE = {-1.0, -0.78, -0.45, 0.0, 0.45, 0.78, 1.0};
    private static final float[] OPACITY = {0.0F, 0.25F, 0.82F, 1.0F, 0.82F, 0.25F, 0.0F};
    private static final float[][] COLORS = {
            {0.27F, 0.27F, 0.40F}, {0.33F, 0.31F, 0.48F}, {0.26F, 0.32F, 0.47F},
            {0.31F, 0.29F, 0.45F}, {0.28F, 0.32F, 0.47F}, {0.28F, 0.27F, 0.42F},
            {0.27F, 0.26F, 0.40F}
    };

    private PlanetIxSky() { }

    @SubscribeEvent
    public static void render(RenderLevelStageEvent event) {
        var level = Minecraft.getInstance().level;
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_SKY || level == null || !PlanetIx.isDimension(level)) return;
        // 液氨中交给流体雾遮蔽天空，避免雾层叠到水下视野。
        var camera = event.getCamera();
        var fluid = level.getFluidState(camera.getBlockPosition());
        if (!fluid.isEmpty() && camera.getPosition().y < camera.getBlockPosition().getY()
                + fluid.getHeight(level, camera.getBlockPosition())) return;
        double time = level.getGameTime() + event.getPartialTick();
        Matrix4f matrix = event.getPoseStack().last().pose();
        float fogStart = RenderSystem.getShaderFogStart();
        float fogEnd = RenderSystem.getShaderFogEnd();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableCull();
        RenderSystem.disableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
        // 星空后的地形雾会把远处几何染黑，天空雾自身必须独立于该雾距离。
        RenderSystem.setShaderFogStart(10000.0F);
        RenderSystem.setShaderFogEnd(100000.0F);
        try {
            RenderSystem.setShader(GameRenderer::getPositionColorShader);
            BufferBuilder out = Tesselator.getInstance().getBuilder();
            out.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
            drawNebulaBackdrop(out, matrix, time);
            drawHalo(out, matrix);
            for (int band = 0; band < COLORS.length; band++) drawBand(out, matrix, time, band);
            BufferUploader.drawWithShader(out.end());
        } finally {
            RenderSystem.setShaderFogStart(fogStart);
            RenderSystem.setShaderFogEnd(fogEnd);
            RenderSystem.depthMask(true);
            RenderSystem.enableDepthTest();
            RenderSystem.enableCull();
            RenderSystem.disableBlend();
        }
    }

    private static void drawHalo(BufferBuilder out, Matrix4f matrix) {
        float[] color = {0.24F, 0.21F, 0.37F};
        for (int ring = 0; ring < 36; ring++) {
            double inner = ring * 0.027;
            double outer = (ring + 1) * 0.027;
            float a0 = haloIntensity(inner);
            float a1 = haloIntensity(outer);
            for (int s = 0; s < 96; s++) {
                double p0 = s * Math.PI * 2.0 / 96.0;
                double p1 = (s + 1) * Math.PI * 2.0 / 96.0;
                emit(out, matrix, inner, p0, color, a0);
                emit(out, matrix, inner, p1, color, a0);
                emit(out, matrix, outer, p1, color, a1);
                emit(out, matrix, outer, p0, color, a1);
            }
        }
    }

    private static float haloIntensity(double angle) {
        double core = 0.24 * Math.exp(-square(angle / 0.12));
        double innerRing = 0.16 * Math.exp(-square((angle - 0.29) / 0.10));
        double middleRing = 0.12 * Math.exp(-square((angle - 0.58) / 0.13));
        double outerHaze = 0.055 * Math.exp(-square(angle / 0.92));
        return (float) Math.min(0.48, core + innerRing + middleRing + outerHaze);
    }

    private static void drawNebulaBackdrop(BufferBuilder out, Matrix4f matrix, double time) {
        float[] color = {0.22F, 0.22F, 0.35F};
        for (int segment = 0; segment < 288; segment++) {
            double phi0 = segment * Math.PI * 2.0 / 288.0;
            double phi1 = (segment + 1) * Math.PI * 2.0 / 288.0;
            for (int ring = 0; ring < 18; ring++) {
                double a0 = ring * Math.PI / 18.0;
                double a1 = (ring + 1) * Math.PI / 18.0;
                float alpha0 = backdropAlpha(a0, phi0, time);
                float alpha1 = backdropAlpha(a1, phi1, time);
                emit(out, matrix, a0, phi0, color, alpha0);
                emit(out, matrix, a0, phi1, color, alpha0);
                emit(out, matrix, a1, phi1, color, alpha1);
                emit(out, matrix, a1, phi0, color, alpha1);
            }
        }
    }

    private static float backdropAlpha(double angle, double phi, double time) {
        double lowWave = 0.5 + 0.5 * Math.sin(phi * 3.0 + angle * 4.0 + time * 0.000035);
        double highWave = 0.5 + 0.5 * Math.sin(phi * 7.0 - angle * 2.0 - time * 0.000024);
        double upperWeight = 0.82 + 0.18 * Math.sin(angle);
        double poleFade = Math.pow(Math.sin(angle), 2.0);
        double polar = 0.035 + poleFade * (0.030 * lowWave + 0.014 * highWave);
        return (float) (polar * upperWeight);
    }

    private static void drawBand(BufferBuilder out, Matrix4f matrix, double time, int band) {
        double drift = time * (band % 2 == 0 ? 0.000055 : -0.000045);
        // 留出两端极点，防止整圈云带在轴心收拢成花瓣；正 X 端由圆斑晕单独过渡。
        double base = 0.38 + band * 0.39;
        for (int segment = 0; segment < 384; segment++) {
            double phi0 = segment * TAU / 384.0;
            double phi1 = (segment + 1) * TAU / 384.0;
            double c0 = center(base, phi0, drift, band);
            double c1 = center(base, phi1, drift, band);
            double w0 = width(phi0, drift, band);
            double w1 = width(phi1, drift, band);
            float a0 = intensity(phi0, drift, band);
            float a1 = intensity(phi1, drift, band);
            for (int strip = 0; strip < PROFILE.length - 1; strip++) {
                emit(out, matrix, c0 + PROFILE[strip] * w0, phi0, COLORS[band], a0 * OPACITY[strip]);
                emit(out, matrix, c1 + PROFILE[strip] * w1, phi1, COLORS[band], a1 * OPACITY[strip]);
                emit(out, matrix, c1 + PROFILE[strip + 1] * w1, phi1, COLORS[band], a1 * OPACITY[strip + 1]);
                emit(out, matrix, c0 + PROFILE[strip + 1] * w0, phi0, COLORS[band], a0 * OPACITY[strip + 1]);
            }
        }
    }

    private static double center(double base, double phi, double drift, int band) {
        return base + 0.050 * Math.sin(phi * 4.0 + band * 1.7 + drift)
                + 0.018 * Math.sin(phi * 11.0 - band + drift * 1.3);
    }

    private static double width(double phi, double drift, int band) {
        return 0.145 + 0.026 * Math.sin(phi * 5.0 + band + drift)
                + 0.014 * Math.sin(phi * 13.0 - drift);
    }

    private static float intensity(double phi, double drift, int band) {
        return (float) (0.63 + 0.10 * Math.sin(phi * 7.0 + band * 2.0 + drift)
                + 0.045 * Math.sin(phi * 19.0 - drift * 0.7));
    }

    private static double square(double value) { return value * value; }

    private static void emit(BufferBuilder out, Matrix4f matrix, double angle, double phi, float[] color, float alpha) {
        double x = RADIUS * Math.cos(angle);
        double y = RADIUS * Math.sin(angle) * Math.cos(phi);
        double z = RADIUS * Math.sin(angle) * Math.sin(phi);
        // 雾晕圆心略低于 +X 地平线，并由全周球面带覆盖其上下两侧。
        out.vertex(matrix, (float) (x * Math.cos(-0.075) - y * Math.sin(-0.075)),
                (float) (x * Math.sin(-0.075) + y * Math.cos(-0.075)), (float) z)
                .color(color[0], color[1], color[2], alpha).endVertex();
    }
}
