package com.example.netheritefinder;

import net.minecraft.block.Blocks;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.world.chunk.ChunkSection;
import net.minecraft.world.chunk.WorldChunk;

import java.util.*;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Quet theo chunk section (16x16x16): section nao co ancient debris trong palette
 * thi ve nguyen hop 16x16x16 do. Khong can thay chinh xac tung block.
 */
public final class Scanner {
    private static final AtomicBoolean DONE = new AtomicBoolean(true);
    private static int tickCounter = 0;

    public static volatile List<ClusterBox> results = List.of();
    public static volatile int totalFound = 0;
    /** Tat ca hop (truoc khi cat theo maxBoxes), dung de theo doi vao/ra hop. */
    public static volatile List<ClusterBox> all = List.of();

    private Scanner() {}

    public static void onTick(MinecraftClient mc) {
        if (!Config.enabled) return;
        if (++tickCounter < Config.scanIntervalTicks) return;
        tickCounter = 0;

        ClientWorld world = mc.world;
        ClientPlayerEntity player = mc.player;
        if (world == null || player == null) {
            results = List.of();
            all = List.of();
            return;
        }
        if (!DONE.compareAndSet(true, false)) return;

        int r = mc.options.getViewDistance().getValue();
        ChunkPos pc = player.getChunkPos();
        List<WorldChunk> chunks = new ArrayList<>();
        for (int dx = -r; dx <= r; dx++) {
            for (int dz = -r; dz <= r; dz++) {
                WorldChunk c = world.getChunkManager().getWorldChunk(pc.x + dx, pc.z + dz);
                if (c != null) chunks.add(c);
            }
        }
        final double px = player.getX(), py = player.getY(), pz = player.getZ();

        Thread t = new Thread(() -> {
            try {
                List<ClusterBox> boxes = new ArrayList<>();
                for (WorldChunk chunk : chunks) scanChunk(chunk, boxes);

                boxes.removeIf(Visited::isRemoved);
                // Section da thay block debris that (count > 0) = da lo -> khong ve hop
                if (!Config.drawVisible) boxes.removeIf(b -> !b.exposed());
                all = new ArrayList<>(boxes);

                // section bi lap (flag) truoc, roi khoang cach binh phuong
                boxes.sort(Comparator
                        .comparing((ClusterBox b) -> !b.exposed())
                        .thenComparingDouble(b -> b.distSq(px, py, pz)));
                totalFound = boxes.size();
                if (boxes.size() > Config.maxBoxes) boxes = new ArrayList<>(boxes.subList(0, Config.maxBoxes));
                results = boxes;
            } catch (Throwable ignored) {
            } finally {
                DONE.set(true);
            }
        }, "netherite-finder-scan");
        t.setDaemon(true);
        t.start();
    }

    private static void scanChunk(WorldChunk chunk, List<ClusterBox> out) {
        ChunkSection[] sections = chunk.getSectionArray();
        int bottom = chunk.getBottomSectionCoord();
        int bx = chunk.getPos().getStartX(), bz = chunk.getPos().getStartZ();
        for (int i = 0; i < sections.length; i++) {
            ChunkSection s = sections[i];
            if (s == null || s.isEmpty()) continue;
            // Palette co ancient debris => section nay co debris
            if (!s.hasAny(st -> st.isOf(Blocks.ANCIENT_DEBRIS))) continue;

            int baseY = (bottom + i) << 4;
            // Dem block that (chi de thong tin / sap xep); khong dung de loc
            int count = 0;
            for (int x = 0; x < 16; x++)
                for (int y = 0; y < 16; y++)
                    for (int z = 0; z < 16; z++)
                        if (s.getBlockState(x, y, z).isOf(Blocks.ANCIENT_DEBRIS)) count++;

            // flag = BI LAP: palette bao co debris nhung khong thay block that nao (dao vao se co)
            out.add(new ClusterBox(bx, baseY, bz, bx + 15, baseY + 15, bz + 15, count == 0, count));
        }
    }
}
