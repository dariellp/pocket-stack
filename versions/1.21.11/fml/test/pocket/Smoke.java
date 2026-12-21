package pocket;

import net.minecraft.client.Minecraft;

/** Entry point for test-only mixins. Requires a fresh game directory. */
public final class Smoke {
    private static int elapsed;
    private static final String mode = System.getProperty("pocketstack.mode", "");
    public static void tick(Minecraft mc) {
        if (!Boolean.getBoolean("pocketstack.disposable")) return;
        if (++elapsed == 180 || elapsed % 600 == 0) {
            System.out.println("[PocketSmoke] screen " + mc.screen + " overlay " + mc.getOverlay());
            if (mc.player==null) net.minecraft.client.Screenshot.grab(mc.gameDirectory, "startup-"+elapsed+".png", mc.getMainRenderTarget(),1, ignored -> {});
        }
        switch (mode) {
            case "creative" -> CreativeCase.tick(mc);
            case "survival" -> SurvivalCase.tick(mc);
        }
    }
    public static boolean alt() { return CreativeCase.alt || SurvivalCase.alt; }
}


