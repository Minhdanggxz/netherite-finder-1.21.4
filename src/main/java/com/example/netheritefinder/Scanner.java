package com.example.netheritefinder;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.world.chunk.ChunkSection;
import net.minecraft.world.chunk.WorldChunk;

import java.util.*;
import java.util.concurrent.atomic.AtomicBoolean;

public final class Scanner {
    private static final AtomicBoolean DONE = new AtomicBoolean(true);
    private static int tickCounter = 0;

    /** Ket qua moi nhat, doc tu render thread. */
    public static volatile List<ClusterBox> results = List.of();
    public static volatile int totalFound = 0;

    private Scanner() {}

    public static void onTick(MinecraftClient mc) {
        if (!Config.enabled) return;
        if (++tickCounter < Config.scanIntervalTicks) return;
        tickCounter = 0;

        ClientWorld world = mc.world;
        ClientPlayerEntity player = mc.player;
        if (world == null || player == null) {
            results = List.of();
            return;
        }
        // Lan quet truoc chua xong thi bo qua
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
                Set<Long> found = new HashSet<>();
                for (WorldChunk chunk : chunks) scanChunk(chunk, found);

                List<ClusterBox> boxes = cluster(world, found);
                // exposed truoc, roi khoang cach binh phuong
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

    private static void scanChunk(WorldChunk chunk, Set<Long> out) {
        ChunkSection[] sections = chunk.getSectionArray();
        int bottom = chunk.getBottomSectionCoord();
        int bx = chunk.getPos().getStartX(), bz = chunk.getPos().getStartZ();
        for (int i = 0; i < sections.length; i++) {
            ChunkSection s = sections[i];
            if (s == null || s.isEmpty()) continue;
            // Hoi palette truoc: rat nhanh, khong phai duyet tung block
            if (!s.hasAny(st -> st.isOf(Blocks.ANCIENT_DEBRIS))) continue;
            int baseY = (bottom + i) << 4;
            for (int x = 0; x < 16; x++)
                for (int y = 0; y < 16; y++)
                    for (int z = 0; z < 16; z++) {
                        BlockState st = s.getBlockState(x, y, z);
                        if (st.getBlock() == Blocks.ANCIENT_DEBRIS) {
                            out.add(new BlockPos(bx + x, baseY + y, bz + z).asLong());
                        }
                    }
        }
    }

    private static List<ClusterBox> cluster(ClientWorld world, Set<Long> blocks) {
        List<ClusterBox> boxes = new ArrayList<>();
        Set<Long> visited = new HashSet<>();
        for (long start : blocks) {
            if (!visited.add(start)) continue;
            ArrayDeque<Long> queue = new ArrayDeque<>();
            queue.add(start);
            BlockPos s0 = BlockPos.fromLong(start);
            int minX = s0.getX(), minY = s0.getY(), minZ = s0.getZ();
            int maxX = minX, maxY = minY, maxZ = minZ, count = 0;
            boolean exposed = false;
            while (!queue.isEmpty()) {
                BlockPos p = BlockPos.fromLong(queue.poll());
                count++;
                minX = Math.min(minX, p.getX()); maxX = Math.max(maxX, p.getX());
                minY = Math.min(minY, p.getY()); maxY = Math.max(maxY, p.getY());
                minZ = Math.min(minZ, p.getZ()); maxZ = Math.max(maxZ, p.getZ());
                if (!exposed) exposed = isExposed(world, p);
                // 26 lang gieng (ke ca cheo)
                for (int dx = -1; dx <= 1; dx++)
                    for (int dy = -1; dy <= 1; dy++)
                        for (int dz = -1; dz <= 1; dz++) {
                            if (dx == 0 && dy == 0 && dz == 0) continue;
                            long n = p.add(dx, dy, dz).asLong();
                            if (blocks.contains(n) && visited.add(n)) queue.add(n);
                        }
            }
            boxes.add(new ClusterBox(minX, minY, minZ, maxX, maxY, maxZ, exposed, count));
        }
        return boxes;
    }

    private static boolean isExposed(ClientWorld world, BlockPos p) {
        for (net.minecraft.util.math.Direction d : net.minecraft.util.math.Direction.values()) {
            BlockState st = world.getBlockState(p.offset(d));
            if (st.isAir() || !st.getFluidState().isEmpty()) return true;
        }
        return false;
    }
}
