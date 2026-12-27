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

    private final Screen parent;

    OptionsPage() { this(null); }

    OptionsPage(Screen parent) {
        super(Component.literal("Pocket Stack").withStyle(ChatFormatting.BOLD));
        this.parent = parent;
    }

    @Override
    public void onClose() {
        if (parent == null) super.onClose();
        else net.minecraft.client.Minecraft.getInstance().gui.setScreen(parent);
    }

    private int tab;
    private static final String[] TABS = {"Stacking", "Feedback", "Button"};

    @Override
    protected void init() {
        top = Math.max(2, (height - 218) / 2);
        int left = width / 2 - 154;
        int right = width / 2 + 4;
        for (int i = 0; i < TABS.length; i++) {
            final int id = i;
            var title = Component.literal(TABS[i]);
            if (id == tab) title.withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD);
            addRenderableWidget(Button.builder(title, b -> {
                if (tab == id) return;
                tab = id;
                rebuildWidgets();
            }).bounds(left + 104*i, top + 20, 100, 20).build());
        }
        if (tab == 0) {
            toggle(left, 64, "Quick stack", () -> prefs.active, () -> prefs.active = !prefs.active,
                    "Deposit items into chests and barrels that already hold a match.");
            toggle(right, 64, "Include hotbar", () -> prefs.hotbar, () -> prefs.hotbar = !prefs.hotbar,
                    "Include the selected slot and the rest of the hotbar. Favorites stay with you.");
            toggle(left, 88, "Stack hotkey", () -> prefs.hotkey, () -> prefs.hotkey = !prefs.hotkey,
                    "Change the shortcut in Controls → Key Binds.");
            addRenderableWidget(new Slider(right, top + 88, "Solo range", " blocks", 2, 24,
                    prefs.range, n -> prefs.range = n, "Sets the single-player radius. Servers enforce normal reach."));
            toggle(left, 112, "Favorites", () -> prefs.favorites, () -> prefs.favorites = !prefs.favorites,
                    "Alt-click to mark a stack. Turning this off also disables protection.");
            toggle(right, 112, "Protect drops", () -> prefs.guard, () -> prefs.guard = !prefs.guard,
                    "Prevent dropping favorites with the drop key or outside the inventory.");
            var target = Exclusions.target();
            var level = net.minecraft.client.Minecraft.getInstance().level;
            var storage = Button.builder(storageLabel(level, target), b -> {
                Exclusions.toggle(level, target);
                b.setMessage(storageLabel(level, target));
            }).bounds(left, top + 146, 308, 20).tooltip(Tooltip.create(Component.literal(
                    "Aim at storage before opening F8. Both halves of a double chest share this setting."))).build();
            storage.active = target != null;
            addRenderableWidget(storage);
        } else if (tab == 1) {
            addRenderableWidget(Button.builder(modeLabel(), b -> {
                if (!prefs.feedback) { prefs.feedback = true; prefs.detailed = true; }
                else if (prefs.detailed) prefs.detailed = false;
                else prefs.feedback = false;
                b.setMessage(modeLabel());
                Feedback.clear();
                rebuildWidgets();
            }).bounds(left, top + 64, 308, 20).tooltip(Tooltip.create(Component.literal(
                    "Detailed includes destinations and leftovers. Minimal shows totals and warnings. Off silences all feedback."))).build());
            toggle(left, 88, "Success sound", () -> prefs.sound, () -> {
                prefs.sound = !prefs.sound;
                rebuildWidgets();
            }, "Play a soft amethyst chime after stacking.").active = prefs.feedback;
            toggle(right, 88, "Highlights", () -> prefs.highlights, () -> prefs.highlights = !prefs.highlights,
                    "Show green sparks above nearby destinations. Minecraft particle settings apply.").active = prefs.feedback;
            addRenderableWidget(new Slider(left, top + 112, "Volume", "%", 0, 100,
                    prefs.volume, n -> prefs.volume = n, "Set the chime volume. Minecraft's master volume still applies."))
                    .active = prefs.feedback && prefs.sound;
            addRenderableWidget(Button.builder(Component.literal("Play sound"), b ->
                    Feedback.chime(net.minecraft.client.Minecraft.getInstance()))
                    .bounds(right, top + 112, 150, 20).build()).active = prefs.feedback && prefs.sound;
            toggle(left, 136, "Outlines", () -> prefs.outlines, () -> prefs.outlines = !prefs.outlines,
                    "When you exclude storage, red particles trace its edges. Green means included again.").active = prefs.feedback;
            toggle(right, 136, "Aim icon", () -> prefs.aimLabel, () -> prefs.aimLabel = !prefs.aimLabel,
                    "A small chest with a red minus appears beside the crosshair when storage is excluded.").active = prefs.feedback;
        } else {
            toggle(left, 64, "Inventory button", () -> prefs.button, () -> prefs.button = !prefs.button,
                    "Show the Stack button in Survival and the Creative inventory tab.");
            toggle(right, 64, "Icon only", () -> prefs.compact, () -> prefs.compact = !prefs.compact,
                    "Use a smaller chest button without a text label.");
            var x = addRenderableWidget(new Slider(left, top + 88, "Button X", " px", -160, 160,
                    prefs.offsetX, n -> prefs.offsetX = n, "Move left or right. Arrow keys adjust by one pixel."));
            var y = addRenderableWidget(new Slider(right, top + 88, "Button Y", " px", -165, 50,
                    prefs.offsetY, n -> prefs.offsetY = n, "Move up or down. The button snaps away from inventory slots."));
            String[] positions = {"Left", "Center", "Reset position"};
            for (int i = 0; i < positions.length; i++) {
                final int id = i;
                addRenderableWidget(Button.builder(Component.literal(positions[i]), b -> {
                    x.setNumber((Actions.buttonWidth()-176)*(2-id)/2);
                    y.setNumber(0);
                }).bounds(left+i*104,top+112,100,20).build());
            }
        }
        addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, b -> onClose())
                .bounds(width/2-90,top+198,180,20).build());
    }

    private Component modeLabel() {
        return Component.literal("Notifications   ").append(Component.literal(
                !prefs.feedback ? "Off" : prefs.detailed ? "Detailed" : "Minimal")
                .withStyle(prefs.feedback ? ChatFormatting.AQUA : ChatFormatting.GRAY));
    }

    private static Component storageLabel(net.minecraft.world.level.Level level, net.minecraft.core.BlockPos target) {
        if (target == null) return Component.literal("Aim at storage");
        return Exclusions.contains(level, target) ? Component.literal("Include storage").withStyle(ChatFormatting.GOLD)
                : Component.literal("Exclude storage");
    }

    private Button toggle(int x, int y, String title, BooleanSupplier state, Runnable flip, String hint) {
        var button = Button.builder(label(title, state.getAsBoolean()), b -> {
            flip.run();
            b.setMessage(label(title, state.getAsBoolean()));
        }).bounds(x, top + y, 150, 20).tooltip(Tooltip.create(Component.literal(hint))).build();
        button.setTooltipDelay(Duration.ofMillis(450));
        return addRenderableWidget(button);
    }

    private static Component label(String title, boolean enabled) {
        return Component.literal(title + "  ").append(Component.literal(enabled ? "ON" : "OFF")
                .withStyle(enabled ? ChatFormatting.GREEN : ChatFormatting.GRAY));
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        super.extractRenderState(graphics, mouseX, mouseY, partialTick);
        int center = width / 2;
        int left = center - 154;
        var client = net.minecraft.client.Minecraft.getInstance();
        boolean remote = client.level != null && client.getSingleplayerServer() == null;
        graphics.fill(left,top+4,center-46,top+5,0xff82bba2);
        graphics.fill(center+46,top+4,left+308,top+5,0xff82bba2);
        graphics.centeredText(font, getTitle(), center, top, 0xffffffff);
        graphics.fill(left+104*tab,top+40,left+104*tab+100,top+42,0xff8ff4ce);
        String hint;
        String note;
        if (tab == 0) {
            hint = client.level == null ? "Range only affects single-player"
                    : remote ? "Multiplayer  •  Stay within reach" : "Single-player  •  Range in blocks";
            note = "Aim at a chest or barrel before opening settings";
        } else if (tab == 1) {
            hint = prefs.feedback ? "Sound and storage markers" : "Turn notifications on to enable effects";
            note = "";
            graphics.fill(left,top+162,left+308,top+186,0xbe101b20);
            String sample = !prefs.feedback ? "Feedback off" : (remote ? "Sent" : "Stored") +
                    " 64 items" + (prefs.detailed ? " • 2 chests • 12 left (full)" : " • Storage full");
            graphics.centeredText(font, sample, center, top+170, 0xffffffff);
        } else {
            hint = "Survival placement  •  Creative stays above slots";
            note = "";
            int px = center - 88, py = (height-166)/2;
            int dx = Actions.buttonX(this, px, py) - px;
            int dy = Actions.buttonY(this, px, py) - py;
            graphics.fill(left,top+137,left+308,top+187,0xbe101b20);
            graphics.fill(center,top+143,center+1,top+181,0xff49645e);
            int origin = center+55;
            graphics.fill(origin,top+140,origin+35,top+173,0xffb4c0bf);
            graphics.fill(origin+2,top+142,origin+33,top+155,0xff465254);
            for (int row=0; row<4; row++) {
                int sy = top+157+row*4;
                for (int col=0; col<9; col++) {
                    int sx = origin+1+col*4;
                    graphics.fill(sx,sy,sx+2,sy+3,0xff627072);
                }
            }
            if (prefs.button) {
                Actions.drawStack(graphics,center-76-Actions.buttonWidth()/2,top+154,false);
                int x = origin+Math.round(dx/5f), y = top+140+Math.round(dy/5f);
                graphics.fill(x-1,y-1,x+Actions.buttonWidth()/5+1,y+4,0xff122523);
                graphics.fill(x,y,x+Actions.buttonWidth()/5,y+3,0xff70f0b8);
            } else graphics.centeredText(font, "Button hidden", center-76, top+158, 0xffdadada);
        }
        graphics.centeredText(font, hint, center, top+49, 0xffffdf95);
        if (!note.isEmpty()) graphics.centeredText(font, note, center, top+175, 0xffdadada);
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

