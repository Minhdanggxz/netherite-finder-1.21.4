package com.example.netheritefinder;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.SliderWidget;
import net.minecraft.text.Text;

import java.util.function.IntConsumer;

/** Man hinh cai dat trong game. Mo bang phim L hoac lenh /nf. */
public class SettingsScreen extends Screen {
    private static final int COL_W = 150;
    private static final int ROW_H = 24;

    public SettingsScreen() {
        super(Text.literal("Netherite Finder - Cai dat"));
    }

    @Override
    protected void init() {
        int left = this.width / 2 - COL_W - 5;
        int right = this.width / 2 + 5;
        int y = 40;

        addDrawableChild(toggle(left, y, "Bat mod", Config.enabled, v -> {
            Config.enabled = v;
            if (!v) { Scanner.results = java.util.List.of(); Scanner.all = java.util.List.of(); }
        }));
        addDrawableChild(toggle(right, y, "Tracer hop", Config.tracers, v -> Config.tracers = v));

        y += ROW_H;
        addDrawableChild(toggle(left, y, "Highlight item rot", Config.highlightItems, v -> Config.highlightItems = v));
        addDrawableChild(toggle(right, y, "Ve hop da lo", Config.drawVisible, v -> Config.drawVisible = v));

        y += ROW_H;
        addDrawableChild(new Slider(left, y, "So hop toi da", 1, 512, Config.maxBoxes, "", v -> Config.maxBoxes = v));
        addDrawableChild(new Slider(right, y, "Do mo", 0, 100, Math.round(Config.fillOpacity * 100), "%",
                v -> Config.fillOpacity = v / 100f));

        y += ROW_H;
        addDrawableChild(new Slider(left, y, "Xoa hop sau", 0, 300, Config.removeDelaySeconds, "s",
                v -> Config.removeDelaySeconds = v));
        addDrawableChild(new Slider(right, y, "Quet moi", 5, 100, Config.scanIntervalTicks, " tick",
                v -> Config.scanIntervalTicks = v));

        y += ROW_H;
        addDrawableChild(ButtonWidget.builder(Text.literal("Khoi phuc hop da xoa"), b -> Visited.restore())
                .dimensions(this.width / 2 - 100, y, 200, 20).build());

        y += ROW_H + 10;
        addDrawableChild(ButtonWidget.builder(Text.literal("Xong"), b -> this.close())
                .dimensions(this.width / 2 - 100, y, 200, 20).build());
    }

    private static ButtonWidget toggle(int x, int y, String label, boolean init, java.util.function.Consumer<Boolean> set) {
        boolean[] state = {init};
        return ButtonWidget.builder(text(label, state[0]), b -> {
            state[0] = !state[0];
            set.accept(state[0]);
            b.setMessage(text(label, state[0]));
        }).dimensions(x, y, COL_W, 20).build();
    }

    private static Text text(String label, boolean on) {
        return Text.literal(label + ": " + (on ? "BAT" : "TAT"));
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        super.render(ctx, mouseX, mouseY, delta);
        ctx.drawCenteredTextWithShadow(this.textRenderer, this.title, this.width / 2, 15, 0xFFFFFF);
    }

    @Override
    public void removed() {
        Config.save();
    }

    private static class Slider extends SliderWidget {
        private final String label, suffix;
        private final int min, max;
        private final IntConsumer setter;

        Slider(int x, int y, String label, int min, int max, int current, String suffix, IntConsumer setter) {
            super(x, y, COL_W, 20, Text.empty(), (Math.max(min, Math.min(max, current)) - min) / (double) (max - min));
            this.label = label;
            this.suffix = suffix;
            this.min = min;
            this.max = max;
            this.setter = setter;
            updateMessage();
        }

        private int val() {
            return min + (int) Math.round(this.value * (max - min));
        }

        @Override
        protected void updateMessage() {
            setMessage(Text.literal(label + ": " + val() + suffix));
        }

        @Override
        protected void applyValue() {
            setter.accept(val());
        }
    }
}
