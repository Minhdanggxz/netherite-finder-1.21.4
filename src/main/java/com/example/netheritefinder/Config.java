package com.example.netheritefinder;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.nio.file.Files;
import java.nio.file.Path;

/** Cai dat, luu tai config/netherite-finder.json. Chinh trong game bang /nf ... */
public final class Config {
    public static volatile boolean enabled = true;
    public static volatile boolean tracers = true;

    /** So tick giua hai lan quet. */
    public static int scanIntervalTicks = 20;
    /** So hop toi da hien thi. */
    public static volatile int maxBoxes = 64;
    /** Do mo cua phan to mau, 0..1. */
    public static volatile float fillOpacity = 0.3f;
    /** Ve ca hop cua section da thay debris lo ra (mac dinh tat de do che tam nhin). */
    public static volatile boolean drawVisible = false;
    /** Highlight item netherite roi tren dat. */
    public static boolean highlightItems = true;
    /** Roi khoi hop bao nhieu giay thi xoa hop do. */
    public static volatile int removeDelaySeconds = 30;

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private static class Data {
        boolean tracers = true;
        boolean drawVisible = false;
        int maxBoxes = 64;
        float fillOpacity = 0.3f;
        boolean highlightItems = true;
        int removeDelaySeconds = 30;
        int scanIntervalTicks = 20;
    }

    private static Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve("netherite-finder.json");
    }

    public static void load() {
        try {
            Path f = file();
            if (!Files.exists(f)) { save(); return; }
            Data d = GSON.fromJson(Files.readString(f), Data.class);
            if (d == null) return;
            tracers = d.tracers;
            drawVisible = d.drawVisible;
            maxBoxes = Math.max(1, d.maxBoxes);
            fillOpacity = Math.max(0f, Math.min(1f, d.fillOpacity));
            highlightItems = d.highlightItems;
            removeDelaySeconds = Math.max(0, d.removeDelaySeconds);
            scanIntervalTicks = Math.max(1, d.scanIntervalTicks);
        } catch (Throwable ignored) {}
    }

    public static void save() {
        try {
            Data d = new Data();
            d.tracers = tracers;
            d.drawVisible = drawVisible;
            d.maxBoxes = maxBoxes;
            d.fillOpacity = fillOpacity;
            d.highlightItems = highlightItems;
            d.removeDelaySeconds = removeDelaySeconds;
            d.scanIntervalTicks = scanIntervalTicks;
            Files.writeString(file(), GSON.toJson(d));
        } catch (Throwable ignored) {}
    }

    private Config() {}
}
