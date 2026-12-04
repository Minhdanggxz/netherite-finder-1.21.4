package com.example.netheritefinder;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

public class NetheriteFinderClient implements ClientModInitializer {
    private static KeyBinding toggleKey;
    private static KeyBinding tracerKey;

    @Override
    public void onInitializeClient() {
        toggleKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.netheritefinder.toggle", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_J, "category.netheritefinder"));
        tracerKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.netheritefinder.tracers", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_K, "category.netheritefinder"));

        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            while (toggleKey.wasPressed()) {
                Config.enabled = !Config.enabled;
                if (!Config.enabled) Scanner.results = java.util.List.of();
                msg(mc, "Netherite Finder: " + (Config.enabled ? "ON" : "OFF"));
            }
            while (tracerKey.wasPressed()) {
                Config.tracers = !Config.tracers;
                msg(mc, "Tracers: " + (Config.tracers ? "ON" : "OFF"));
            }
            Scanner.onTick(mc);
        });

        WorldRenderEvents.AFTER_TRANSLUCENT.register(Renderer::render);

        HudRenderCallback.EVENT.register((ctx, tick) -> {
            if (!Config.enabled) return;
            MinecraftClient mc = MinecraftClient.getInstance();
            if (mc.player == null) return;
            long hidden = Scanner.results.stream().filter(ClusterBox::exposed).count();
            String s = Scanner.results.size() + " shown (" + hidden + " bi lap) / " + Scanner.totalFound + " found";
            ctx.drawTextWithShadow(mc.textRenderer, "netherite-finder: " + s, 6, 6, 0x55AAFF);
        });
    }

    private static void msg(MinecraftClient mc, String s) {
        if (mc.player != null) mc.player.sendMessage(Text.literal(s), true);
    }
}
