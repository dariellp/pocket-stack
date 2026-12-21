package pocket;

import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.client.input.KeyEvent;

import java.time.Duration;
import java.util.function.BooleanSupplier;
import java.util.function.IntConsumer;

final class OptionsPage extends Screen {
    private final Prefs prefs = Pocket.prefs();
    private int top;

    OptionsPage() {
        super(Component.literal("Pocket Stack").withStyle(ChatFormatting.BOLD));
    }

    @Override
    protected void init() {
        top = Math.max(2, (height - 218) / 2);
        int left = width / 2 - 154;
        int right = width / 2 + 4;

        toggle(left, 30, "Quick stack", () -> prefs.active, () -> prefs.active = !prefs.active,
                "Move items into nearby storage that already holds a match.");
        toggle(right, 30, "Include hotbar", () -> prefs.hotbar, () -> prefs.hotbar = !prefs.hotbar,
                "Include all nine hotbar slots, even the selected one. Favorites stay with you.");
        toggle(left, 54, "Stack hotkey", () -> prefs.hotkey, () -> prefs.hotkey = !prefs.hotkey,
                "Stack while moving. Change the shortcut in Controls → Key Binds.");
        addRenderableWidget(new Slider(right, top + 54, "Range", " blocks", 2, 24,
                prefs.range, n -> prefs.range = n, "Single-player radius. On servers, normal interaction limits apply."));

        toggle(left, 99, "Favorites", () -> prefs.favorites, () -> prefs.favorites = !prefs.favorites,
                "Turn off to ignore favorites, including their drop protection.");
        toggle(right, 99, "Protect drops", () -> prefs.guard, () -> prefs.guard = !prefs.guard,
                "Prevent accidentally dropping a favorite with the drop key or outside your inventory.");

        toggle(left, 131, "Inventory button", () -> prefs.button, () -> prefs.button = !prefs.button,
                "Show the quick stack button in your inventory. Adjust its position below.");
        toggle(right, 131, "Messages", () -> prefs.feedback, () -> prefs.feedback = !prefs.feedback,
                "Show quick stack results and hints.");
        var x = addRenderableWidget(new Slider(left, top + 155, "Button X", " px", -160, 160,
                prefs.offsetX, n -> prefs.offsetX = n, "Move left (−) or right (+). Arrow keys adjust one pixel at a time."));
        var y = addRenderableWidget(new Slider(right, top + 155, "Button Y", " px", -165, 50,
                prefs.offsetY, n -> prefs.offsetY = n, "Move up (−) or down (+). Arrow keys adjust one pixel at a time."));
        addRenderableWidget(Button.builder(Component.literal("Reset position"), button -> {
            x.setNumber(0);
            y.setNumber(0);
        }).bounds(left, top + 198, 150, 20).build());
        addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, button -> onClose())
                .bounds(right, top + 198, 150, 20).build());
    }

    private void toggle(int x, int y, String title, BooleanSupplier state, Runnable flip, String hint) {
        var button = Button.builder(label(title, state.getAsBoolean()), b -> {
            flip.run();
            b.setMessage(label(title, state.getAsBoolean()));
        }).bounds(x, top + y, 150, 20).tooltip(Tooltip.create(Component.literal(hint))).build();
        button.setTooltipDelay(Duration.ofMillis(450));
        addRenderableWidget(button);
    }

    private static Component label(String title, boolean enabled) {
        return Component.literal(title + "  ").append(Component.literal(enabled ? "ON" : "OFF")
                .withStyle(enabled ? ChatFormatting.GREEN : ChatFormatting.GRAY));
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        super.extractRenderState(graphics, mouseX, mouseY, partialTick);
        int center = width / 2;
        graphics.centeredText(font, getTitle(), center, top, 0xffFFFFFF);
        graphics.centeredText(font, "Single-player range • Hotbar skipped by default", center, top + 15, 0xffBBDDEF);
        graphics.centeredText(font, "Alt + left click to mark or unmark a favorite", center, top + 85, 0xffFFDA80);
        graphics.centeredText(font, "Use the arrow keys for precise placement", center, top + 183, 0xffDADADA);
    }

    @Override
    public void removed() {
        prefs.save();
        super.removed();
    }

    private static final class Slider extends AbstractSliderButton {
        private final int min, max;
        private final String label, suffix;
        private final IntConsumer write;

        Slider(int x, int y, String label, String suffix, int min, int max, int initial, IntConsumer write, String hint) {
            super(x, y, 150, 20, Component.empty(), (double) (initial - min) / (max - min));
            this.label = label;
            this.suffix = suffix;
            this.min = min;
            this.max = max;
            this.write = write;
            updateMessage();
            setTooltip(Tooltip.create(Component.literal(hint)));
            setTooltipDelay(Duration.ofMillis(450));
        }

        private int number() {
            return min + (int) Math.round(value * (max - min));
        }

        void setNumber(int n) {
            value = (double) (Math.clamp(n, min, max) - min) / (max - min);
            applyValue();
            updateMessage();
        }

        @Override
        protected void updateMessage() {
            setMessage(Component.literal(label + "  " + number() + suffix));
        }

        @Override
        protected void applyValue() {
            write.accept(number());
        }

        @Override
        public boolean keyPressed(KeyEvent event) {
            int key = event.key();
            if (key == com.mojang.blaze3d.platform.InputConstants.KEY_LEFT || key == com.mojang.blaze3d.platform.InputConstants.KEY_RIGHT) {
                setNumber(number() + (key == com.mojang.blaze3d.platform.InputConstants.KEY_LEFT ? -1 : 1));
                return true;
            }
            return super.keyPressed(event);
        }
    }
}

