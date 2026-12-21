package pocket;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.LevelResource;
import java.util.HashMap;
import java.util.Map;

public final class Pocket {
    public static final KeyMapping STACK = new KeyMapping("key.pocketstack.stack", com.mojang.blaze3d.platform.InputConstants.KEY_K, KeyMapping.Category.INVENTORY);
    public static final KeyMapping OPTIONS = new KeyMapping("key.pocketstack.options", com.mojang.blaze3d.platform.InputConstants.KEY_F8, KeyMapping.Category.INVENTORY);
    private static Prefs prefs;
    private static Object connection;
    private static Map<Integer, String> marked = new HashMap<>();
    private static String status = "";
    private static long expires;
    private static boolean pending;
    private static boolean dirty;
    private static int saveDelay;
    private static boolean carrying;
    private static int origin = -1;
    private static Object menu;
    private static Object owner;
    private static int grace;

    static Prefs prefs() {
        if (prefs == null) prefs = Prefs.read();
        return prefs;
    }

    public static void tick(Minecraft mc) {
        if (mc.getConnection() != connection || mc.player != owner) {
            if (dirty) flush();
            owner = mc.player;
            grace = 60;
            connection = mc.getConnection();
            menu = null;
            carrying = false;
            pending = false;
            Remote.reset();
            marked = new HashMap<>();
            if (connection != null && mc.player != null) {
                var server = mc.getSingleplayerServer();
                var entry = mc.getCurrentServer();
                String world = server != null ? server.getWorldPath(LevelResource.ROOT).toAbsolutePath().normalize().toString()
                        : entry != null ? entry.ip : null;
                if (world != null) {
                    String key = java.util.UUID.nameUUIDFromBytes((world + "|" + mc.player.getUUID())
                            .getBytes(java.nio.charset.StandardCharsets.UTF_8)).toString();
                    marked = prefs().marks.computeIfAbsent(key, ignored -> new HashMap<>());
                }
            }
        }
        if (mc.player == null) return;
        if (menu != mc.player.containerMenu) {
            menu = mc.player.containerMenu;
            carrying = false;
        }
        if (mc.player.containerMenu.getCarried().isEmpty()) carrying = false;
        if (grace > 0) grace--;
        else if (!marked.isEmpty() && marked.entrySet().removeIf(entry -> {
            int index = entry.getKey();
            if (index < 0 || index > 40) return true;
            var stack = mc.player.getInventory().getItem(index);
            return stack.isEmpty() || !item(stack).equals(entry.getValue());
        })) changed();
        if (dirty && --saveDelay <= 0) flush();
        Remote.tick(mc);
        while (OPTIONS.consumeClick()) {
            if (mc.gui.screen() == null) mc.gui.setScreen(new OptionsPage());
        }
        while (STACK.consumeClick()) {
            if (prefs().hotkey && mc.gui.screen() == null) request();
        }
    }

    private static void changed() {
        dirty = true;
        saveDelay = 5;
    }

    public static void flush() {
        if (dirty) prefs().save();
        dirty = false;
    }

    private static String item(ItemStack stack) {
        return BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
    }

    static void mark(int slot, boolean value) {
        var stack = Minecraft.getInstance().player.getInventory().getItem(slot);
        if (value && !stack.isEmpty()) marked.put(slot, item(stack));
        else marked.remove(slot);
        changed();
    }

    public static boolean favorite(int slot) {
        var player = Minecraft.getInstance().player;
        if (slot < 0 || slot > 35 || player == null || !prefs().favorites || !marked.containsKey(slot)) return false;
        var stack = player.getInventory().getItem(slot);
        return !stack.isEmpty() && item(stack).equals(marked.get(slot));
    }

    public static boolean protectedSlot(int slot) {
        return prefs().guard && favorite(slot);
    }

    public static boolean holdingFavorite() {
        return carrying && prefs().favorites && prefs().guard;
    }

    public static void picked(int slot, boolean favorite) {
        carrying = favorite;
        origin = favorite ? slot : -1;
    }

    public static boolean carrying() { return carrying; }
    public static int origin() { return origin; }

    static ItemStack[] snapshot() {
        var inventory = Minecraft.getInstance().player.getInventory();
        var expected = new ItemStack[36];
        for (int i = 0; i < expected.length; i++) {
            if ((i < 9 && !prefs().hotbar) || favorite(i)) continue;
            var stack = inventory.getItem(i);
            if (!stack.isEmpty()) expected[i] = stack.copy();
        }
        return expected;
    }

    static void request() {
        var mc = Minecraft.getInstance();
        var player = mc.player;
        if (!prefs().active || pending || Remote.busy() || player == null || player.isSpectator()) return;
        boolean creativeTab = Actions.playerTab(mc.gui.screen()) && player.isCreative()
                && ((net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen)mc.gui.screen()).getMenu() == player.containerMenu;
        if ((!creativeTab && player.containerMenu != player.inventoryMenu) || !player.containerMenu.getCarried().isEmpty()) {
            message("Clear the cursor and close other containers");
            return;
        }
        var expected = snapshot();
        if (java.util.Arrays.stream(expected).allMatch(java.util.Objects::isNull)) {
            message(prefs().hotbar ? "No eligible items" : "No eligible items • Hotbar kept");
            return;
        }
        var server = mc.getSingleplayerServer();
        if (server == null) {
            Remote.begin(mc, expected);
            return;
        }
        var id = player.getUUID();
        var dimension = player.level().dimension();
        int radius = prefs().range;
        pending = true;
        server.execute(() -> {
            var host = server.getPlayerList().getPlayer(id);
            int count = host != null && host.level().dimension().equals(dimension)
                    ? Deposit.run(host, expected, radius) : 0;
            mc.execute(() -> {
                if (mc.player == player) {
                    pending = false;
                    message(count > 0 ? "Stored " + count + " items" : "No matching storage with room");
                }
            });
        });
    }

    public static void message(String text) {
        var mc = Minecraft.getInstance();
        if (!prefs().feedback || mc.player == null) return;
        status = text;
        expires = System.currentTimeMillis() + 2400;
        if (!Actions.visible(mc.gui.screen())) mc.player.sendOverlayMessage(Component.literal(text));
    }

    static String status() {
        return System.currentTimeMillis() < expires ? status : "";
    }
}

