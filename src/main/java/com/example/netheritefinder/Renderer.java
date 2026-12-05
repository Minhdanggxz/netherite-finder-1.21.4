package com.example.netheritefinder;

import com.mojang.blaze3d.systems.RenderSystem;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.ShaderProgramKeys;
import net.minecraft.client.render.*;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.Entity;
import net.minecraft.entity.ItemEntity;
import net.minecraft.item.Item;
import net.minecraft.item.Items;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.List;

public final class Renderer {
    private Renderer() {}

    private static boolean isNetheriteItem(Item i) {
        return i == Items.NETHERITE_SCRAP || i == Items.NETHERITE_INGOT || i == Items.ANCIENT_DEBRIS
                || i == Items.NETHERITE_BLOCK;
    }

    public static void render(WorldRenderContext ctx) {
        if (!Config.enabled) return;
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.world == null || mc.player == null) return;

        Vec3d cam = ctx.camera().getPos();
        MatrixStack ms = ctx.matrixStack();
        if (ms == null) return;
        Matrix4f m = ms.peek().getPositionMatrix();

        // Gom cac hop can ve: {minX,minY,minZ,maxX,maxY,maxZ,r,g,b}
        List<double[]> boxes = new ArrayList<>();
        for (ClusterBox b : Scanner.results) {
            // Hop da vao: bo mau, chi ve khung trang
            boolean visited = Visited.isVisited(b);
            boolean restored = Visited.isRestored(b);
            boxes.add(new double[]{b.minX(), b.minY(), b.minZ(), b.maxX() + 1, b.maxY() + 1, b.maxZ() + 1,
                    visited ? 1.0 : restored ? 0.2 : 0.6,
                    visited ? 1.0 : restored ? 0.9 : 0.25,
                    visited ? 1.0 : restored ? 0.3 : 1.0,
                    1.0, visited ? 1.0 : 0.0, 0.0});
        }
        if (Config.highlightItems) {
            for (Entity e : mc.world.getEntities()) {
                if (e instanceof ItemEntity ie && isNetheriteItem(ie.getStack().getItem())) {
                    Box bb = ie.getBoundingBox().expand(0.1);
                    boxes.add(new double[]{bb.minX, bb.minY, bb.minZ, bb.maxX, bb.maxY, bb.maxZ, 1.0, 0.65, 0.2, 2.0, 0.0, 1.0});
                }
            }
        }
        if (boxes.isEmpty()) return;

        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableDepthTest(); // xuyen tuong
        RenderSystem.disableCull();      // van thay hop khi dung ben trong
        RenderSystem.setShader(ShaderProgramKeys.POSITION_COLOR);

        // To mau
        boolean anyFill = false;
        for (double[] d : boxes) if (d[10] == 0) { anyFill = true; break; }
        if (anyFill) {
            BufferBuilder fill = Tessellator.getInstance().begin(VertexFormat.DrawMode.QUADS, VertexFormats.POSITION_COLOR);
            float a = Config.fillOpacity;
            for (double[] d : boxes) if (d[10] == 0) fillBox(fill, m, d, cam, a);
            BufferRenderer.drawWithGlobalProgram(fill.end());
        }

        // Vien + tracer
        RenderSystem.lineWidth(2f);
        BufferBuilder lines = Tessellator.getInstance().begin(VertexFormat.DrawMode.DEBUG_LINES, VertexFormats.POSITION_COLOR);
        for (double[] d : boxes) outline(lines, m, d, cam);
        {
            Vec3d look = mc.player.getRotationVec(ctx.tickCounter().getTickDelta(false)).multiply(1.0);
            for (double[] d : boxes) {
                if (d[10] != 0) continue; // khong ve tracer toi hop da vao
                boolean isItem = d[11] != 0;
                if (!isItem && !Config.tracers) continue; // tat tracer chi tat tracer hop, tracer item luon ve
                float cx = (float) ((d[0] + d[3]) / 2 - cam.x);
                float cy = (float) ((d[1] + d[4]) / 2 - cam.y);
                float cz = (float) ((d[2] + d[5]) / 2 - cam.z);
                lines.vertex(m, (float) look.x, (float) look.y, (float) look.z).color((float) d[6], (float) d[7], (float) d[8], 0.9f);
                lines.vertex(m, cx, cy, cz).color((float) d[6], (float) d[7], (float) d[8], 0.9f);
            }
        }
        BufferRenderer.drawWithGlobalProgram(lines.end());

        RenderSystem.lineWidth(1f);
        RenderSystem.enableCull();
        RenderSystem.enableDepthTest();
        RenderSystem.disableBlend();
    }

    private static void fillBox(BufferBuilder b, Matrix4f m, double[] d, Vec3d cam, float a) {
        float x1 = (float) (d[0] - cam.x), y1 = (float) (d[1] - cam.y), z1 = (float) (d[2] - cam.z);
        float x2 = (float) (d[3] - cam.x), y2 = (float) (d[4] - cam.y), z2 = (float) (d[5] - cam.z);
        float r = (float) d[6], g = (float) d[7], bl = (float) d[8];
        a = Math.min(1f, a * (float) d[9]);
        // bottom
        q(b, m, x1,y1,z1, x2,y1,z1, x2,y1,z2, x1,y1,z2, r,g,bl,a);
        // top
        q(b, m, x1,y2,z1, x1,y2,z2, x2,y2,z2, x2,y2,z1, r,g,bl,a);
        // north
        q(b, m, x1,y1,z1, x1,y2,z1, x2,y2,z1, x2,y1,z1, r,g,bl,a);
        // south
        q(b, m, x1,y1,z2, x2,y1,z2, x2,y2,z2, x1,y2,z2, r,g,bl,a);
        // west
        q(b, m, x1,y1,z1, x1,y1,z2, x1,y2,z2, x1,y2,z1, r,g,bl,a);
        // east
        q(b, m, x2,y1,z1, x2,y2,z1, x2,y2,z2, x2,y1,z2, r,g,bl,a);
    }

    private static void q(BufferBuilder b, Matrix4f m,
                          float ax, float ay, float az, float bx, float by, float bz,
                          float cx, float cy, float cz, float dx, float dy, float dz,
                          float r, float g, float bl, float a) {
        b.vertex(m, ax, ay, az).color(r, g, bl, a);
        b.vertex(m, bx, by, bz).color(r, g, bl, a);
        b.vertex(m, cx, cy, cz).color(r, g, bl, a);
        b.vertex(m, dx, dy, dz).color(r, g, bl, a);
    }

    private static void outline(BufferBuilder b, Matrix4f m, double[] d, Vec3d cam) {
        float x1 = (float) (d[0] - cam.x), y1 = (float) (d[1] - cam.y), z1 = (float) (d[2] - cam.z);
        float x2 = (float) (d[3] - cam.x), y2 = (float) (d[4] - cam.y), z2 = (float) (d[5] - cam.z);
        float r = (float) d[6], g = (float) d[7], bl = (float) d[8];
        float[][] c = {
                {x1,y1,z1},{x2,y1,z1},{x2,y1,z2},{x1,y1,z2},
                {x1,y2,z1},{x2,y2,z1},{x2,y2,z2},{x1,y2,z2}};
        int[][] e = {{0,1},{1,2},{2,3},{3,0},{4,5},{5,6},{6,7},{7,4},{0,4},{1,5},{2,6},{3,7}};
        for (int[] ed : e) {
            b.vertex(m, c[ed[0]][0], c[ed[0]][1], c[ed[0]][2]).color(r, g, bl, 1f);
            b.vertex(m, c[ed[1]][0], c[ed[1]][1], c[ed[1]][2]).color(r, g, bl, 1f);
        }
    }
}
