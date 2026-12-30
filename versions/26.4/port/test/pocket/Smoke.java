package pocket;

import net.minecraft.client.Minecraft;

/** Entry point for test-only mixins. Requires a fresh game directory. */
public final class Smoke {
    // 26.4 resolves hovered widgets from the live mouse handler, even for key input.
    static void hover(double x, double y) {
        var mc = Minecraft.getInstance();
        var window = mc.getWindow();
        mc.mouseHandler.onMove(window.handle(), x * window.getScreenWidth() / window.getGuiScaledWidth(),
                y * window.getScreenHeight() / window.getGuiScaledHeight(), 0, 0);
    }

    // 26.4's Creative inventory tab omits the result and four crafting slots.
    static net.minecraft.world.inventory.Slot creativeSlot(net.minecraft.world.inventory.AbstractContainerMenu menu, int id) {
        return menu.getSlot(id - 5);
    }

    public static int sounds, sparks, red, green;
    public static float volume;
    public static double redMin = Double.MAX_VALUE, redMax = -Double.MAX_VALUE;
    private static int elapsed;
    private static final String mode = System.getProperty("pocketstack.mode", "");
    public static void tick(Minecraft mc) {
        if (!Boolean.getBoolean("pocketstack.disposable")) return;
        if (++elapsed == 180 || elapsed % 600 == 0) {
            System.out.println("[PocketSmoke] screen " + mc.gui.screen() + " overlay " + mc.gui.overlay());
            if (mc.player==null) net.minecraft.client.Screenshot.grab(mc.gameDirectory, "startup-"+elapsed+".png", mc.gameRenderer.mainRenderTarget(),1, ignored -> {});
        }
        switch (mode) {
            case "guest" -> GuestCase.tick(mc);
            case "persistence" -> PersistenceCase.tick(mc);
            case "creative" -> CreativeCase.tick(mc);
            case "survival" -> SurvivalCase.tick(mc);
        }
    }
    public static boolean alt() { return GuestCase.alt || CreativeCase.alt || SurvivalCase.alt; }
}


