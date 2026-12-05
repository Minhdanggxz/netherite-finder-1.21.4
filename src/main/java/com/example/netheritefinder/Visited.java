package com.example.netheritefinder;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.util.math.BlockPos;

import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Theo doi hop da vao. Trong hop: bo mau, chi ve khung.
 * Ra khoi hop X giay thi hop bi xoa (khong ve, khong quet lai) cho toi khi doi world / /nf reset.
 */
public final class Visited {
    private static final long INSIDE = -1L;
    /** key hop -> INSIDE neu dang o trong, nguoc lai la tick luc roi hop. */
    private static final Map<Long, Long> state = new ConcurrentHashMap<>();
    private static final Set<Long> removed = ConcurrentHashMap.newKeySet();
    /** Hop da xoa roi duoc khoi phuc: ve mau khac de phan biet. */
    private static final Set<Long> restored = ConcurrentHashMap.newKeySet();
    private static long tick = 0;
    private static Object lastWorld = null;

    private Visited() {}

    private static long key(ClusterBox b) {
        return BlockPos.asLong(b.minX() >> 4, b.minY() >> 4, b.minZ() >> 4);
    }

    public static boolean isVisited(ClusterBox b) { return state.containsKey(key(b)); }
    public static boolean isRemoved(ClusterBox b) { return removed.contains(key(b)); }
    public static boolean isRestored(ClusterBox b) { return restored.contains(key(b)); }

    /** Khoi phuc cac hop da xoa; chung hien lai voi mau khac cho toi khi vao/ra lai. */
    public static void restore() {
        restored.addAll(removed);
        removed.clear();
    }

    public static void clear() {
        state.clear();
        removed.clear();
        restored.clear();
    }

    public static void onTick(MinecraftClient mc) {
        if (mc.world != lastWorld) {
            lastWorld = mc.world;
            clear();
        }
        ClientPlayerEntity p = mc.player;
        if (p == null) return;
        tick++;
        double x = p.getX(), y = p.getY(), z = p.getZ();
        long delay = Config.removeDelaySeconds * 20L;

        for (ClusterBox b : Scanner.all) {
            long k = key(b);
            boolean in = x >= b.minX() && x < b.maxX() + 1
                    && y >= b.minY() && y < b.maxY() + 1
                    && z >= b.minZ() && z < b.maxZ() + 1;
            Long st = state.get(k);
            if (in) {
                state.put(k, INSIDE);
            } else if (st != null) {
                if (st == INSIDE) {
                    state.put(k, tick); // vua ra khoi hop
                } else if (tick - st >= delay) {
                    removed.add(k);
                    restored.remove(k);
                    state.remove(k);
                }
            }
        }
    }
}
