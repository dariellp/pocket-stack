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
    public static final int OFFHAND = 40;
    private static Hands swap;
    private static int swapTicks;

    private record Hands(int slot, ItemStack main, ItemStack off, boolean mainMarked, boolean offMarked) {}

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
            Feedback.clear();
            expires = 0;
            Exclusions.bind(null);
            swap = null;
            marked = new HashMap<>();
            if (connection != null && mc.player != null) {
                var server = mc.getSingleplayerServer();
                var entry = mc.getCurrentServer();
                String world = server != null ? server.getWorldPath(LevelResource.ROOT).toAbsolutePath().normalize().toString()
                        : entry != null ? entry.ip : null;
                if (world != null) {
                    String key = java.util.UUID.nameUUIDFromBytes((world + "|" + mc.player.getUUID())
                            .getBytes(java.nio.charset.StandardCharsets.UTF_8)).toString();
                    Exclusions.bind(key);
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
        checkHands();
        if (grace > 0) grace--;
        else if (!marked.isEmpty() && marked.entrySet().removeIf(entry -> {
            int index = entry.getKey();
            if (!playerSlot(index)) return true;
            if (swap != null && (index == swap.slot() || index == OFFHAND)) return false;
            var stack = mc.player.getInventory().getItem(index);
            return stack.isEmpty() || !item(stack).equals(entry.getValue());
        })) changed();
        if (dirty && --saveDelay <= 0) flush();
        Remote.tick(mc);
        Feedback.tick(mc);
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

    public static void shutdown() {
        flush();
        Prefs.drain();
    }

    static boolean playerSlot(int slot) {
        return slot >= 0 && slot < 36 || slot == OFFHAND;
    }

    // Gameplay F sends a vanilla swap request. A server may delay or deny it.
    // Observe the response without consuming the key or sending our own packet.
    public static void watchHands(int slot) {
        checkHands();
        boolean main = favorite(slot), off = favorite(OFFHAND);
        if (!main && !off) return;
        var bag = Minecraft.getInstance().player.getInventory();
        swap = new Hands(slot, bag.getItem(slot).copy(), bag.getItem(OFFHAND).copy(), main, off);
        swapTicks = 60;
    }

    private static void checkHands() {
        Hands previous = swap;
        if (previous == null) return;
        var bag = Minecraft.getInstance().player.getInventory();
        if (ItemStack.matches(previous.main(), bag.getItem(OFFHAND)) &&
                ItemStack.matches(previous.off(), bag.getItem(previous.slot()))) {
            swap = null;
            mark(previous.slot(), previous.offMarked());
            mark(OFFHAND, previous.mainMarked());
        } else if (--swapTicks <= 0) swap = null;
    }

    private static String item(ItemStack stack) {
        return BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
    }

    static void mark(int slot, boolean value) {
        var stack = Minecraft.getInstance().player.getInventory().getItem(slot);
        if (swap != null && (slot == swap.slot() || slot == OFFHAND)) swap = null;
        if (value && !stack.isEmpty()) {
            String id = item(stack);
            if (!id.equals(marked.put(slot, id))) changed();
        } else if (marked.remove(slot) != null) changed();
    }

    public static boolean favorite(int slot) {
        var player = Minecraft.getInstance().player;
        if (!playerSlot(slot) || player == null || !prefs().favorites || !marked.containsKey(slot)) return false;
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
            Feedback result = host != null && host.level().dimension().equals(dimension)
                    ? Deposit.run(host, expected, radius) : new Feedback(false).reason("Stack stopped • World changed");
            mc.execute(() -> {
                if (mc.player == player) {
                    pending = false;
                    if (player.level().dimension().equals(dimension)) result.show(mc);
                }
            });
        });
    }

    public static void message(String text) {
        var mc = Minecraft.getInstance();
        if (!prefs().feedback || mc.player == null) return;
        status = text;
        expires = System.currentTimeMillis() + (prefs().detailed ? 3200 : 2000);
        if (!Actions.visible(mc.gui.screen())) mc.player.sendOverlayMessage(Component.literal(text));
    }

    static String status() {
        return prefs().feedback && System.currentTimeMillis() < expires ? status : "";
    }
}

