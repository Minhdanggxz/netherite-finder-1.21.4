package com.example.netheritefinder;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

import com.mojang.brigadier.context.CommandContext;

public class NetheriteFinderClient implements ClientModInitializer {
    private static KeyBinding toggleKey;
    private static KeyBinding tracerKey;
    private static KeyBinding settingsKey;
    private static boolean pendingOpen = false;

    @Override
    public void onInitializeClient() {
        Config.load();

        toggleKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.netheritefinder.toggle", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_J, "category.netheritefinder"));
        tracerKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.netheritefinder.tracers", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_K, "category.netheritefinder"));

        settingsKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.netheritefinder.settings", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_L, "category.netheritefinder"));

        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            while (settingsKey.wasPressed()) pendingOpen = true;
            if (pendingOpen && (mc.currentScreen == null)) {
                pendingOpen = false;
                mc.setScreen(new SettingsScreen());
            }
            while (toggleKey.wasPressed()) {
                Config.enabled = !Config.enabled;
                if (!Config.enabled) { Scanner.results = java.util.List.of(); Scanner.all = java.util.List.of(); }
                msg(mc, "Netherite Finder: " + (Config.enabled ? "ON" : "OFF"));
            }
            while (tracerKey.wasPressed()) {
                Config.tracers = !Config.tracers;
                Config.save();
                msg(mc, "Tracer: " + (Config.tracers ? "ON" : "OFF"));
            }
            Scanner.onTick(mc);
            if (Config.enabled) Visited.onTick(mc);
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

        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) ->
                dispatcher.register(ClientCommandManager.literal("nf")
                        .executes(c -> { pendingOpen = true; return 1; })
                        .then(ClientCommandManager.literal("tracers").executes(c -> {
                            Config.tracers = !Config.tracers;
                            Config.save();
                            fb(c, "Tracer: " + (Config.tracers ? "ON" : "OFF"));
                            return 1;
                        }))
                        .then(ClientCommandManager.literal("max")
                                .then(ClientCommandManager.argument("n", IntegerArgumentType.integer(1, 512))
                                        .executes(c -> {
                                            Config.maxBoxes = IntegerArgumentType.getInteger(c, "n");
                                            Config.save();
                                            fb(c, "So hop toi da: " + Config.maxBoxes);
                                            return 1;
                                        })))
                        .then(ClientCommandManager.literal("opacity")
                                .then(ClientCommandManager.argument("percent", IntegerArgumentType.integer(0, 100))
                                        .executes(c -> {
                                            int p = IntegerArgumentType.getInteger(c, "percent");
                                            Config.fillOpacity = p / 100f;
                                            Config.save();
                                            fb(c, "Do mo hop: " + p + "%");
                                            return 1;
                                        })))
                        .then(ClientCommandManager.literal("delay")
                                .then(ClientCommandManager.argument("seconds", IntegerArgumentType.integer(0, 3600))
                                        .executes(c -> {
                                            Config.removeDelaySeconds = IntegerArgumentType.getInteger(c, "seconds");
                                            Config.save();
                                            fb(c, "Xoa hop sau khi ra: " + Config.removeDelaySeconds + "s");
                                            return 1;
                                        })))
                        .then(ClientCommandManager.literal("reset").executes(c -> {
                            Visited.restore();
                            fb(c, "Da khoi phuc cac hop da xoa (mau xanh la)");
                            return 1;
                        }))));
    }

    private static void fb(CommandContext<FabricClientCommandSource> c, String s) {
        c.getSource().sendFeedback(Text.literal(s));
    }

    private static void msg(MinecraftClient mc, String s) {
        if (mc.player != null) mc.player.sendMessage(Text.literal(s), true);
    }
}
