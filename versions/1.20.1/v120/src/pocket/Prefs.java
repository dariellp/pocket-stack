package pocket;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.minecraft.client.Minecraft;
import org.slf4j.LoggerFactory;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executors;

final class Prefs {
    private static final Gson JSON = new GsonBuilder().setPrettyPrinting().create();
    boolean active = true;
    boolean hotkey = true;
    boolean button = true;
    boolean favorites = true;
    boolean guard = true;
    boolean hotbar;
    boolean feedback = true;
    boolean detailed = true;
    boolean sound = true;
    boolean highlights = true;
    boolean outlines = true;
    boolean aimLabel = true;
    int volume = 55;
    boolean compact;
    int range = 12;
    int offsetX = 0;
    int offsetY = 0;
    Map<String, Map<Integer, String>> marks = new HashMap<>();

    Map<String, Set<String>> excluded = new HashMap<>();

    // Preserve ordering when a favorite is moved repeatedly. Only immutable snapshots cross threads.
    private static final java.util.concurrent.ExecutorService WRITER = Executors.newSingleThreadExecutor(r -> {
        Thread thread = new Thread(r, "Pocket Stack settings");
        thread.setDaemon(true);
        return thread;
    });
    private static CompletableFuture<Void> pending = CompletableFuture.completedFuture(null);

    private static Path path() {
        return Minecraft.getInstance().gameDirectory.toPath().resolve("config/dariellp-pocket-stack.json");
    }

    static Prefs read() {
        drain();
        Path file = path();
        boolean legacy = !Files.exists(file);
        if (legacy) file = file.resolveSibling("pocketstack.json");
        if (Files.isRegularFile(file)) {
            try (var reader = Files.newBufferedReader(file)) {
                var root = JSON.fromJson(reader, com.google.gson.JsonObject.class);
                // Another mod uses the same legacy filename. Never change that file.
                if (root == null || (legacy && !(root.has("marks") && root.has("offsetX")
                        && root.has("offsetY") && root.has("favorites") && root.has("guard")))) return new Prefs();
                var value = JSON.fromJson(root, Prefs.class);
                if (value != null) {
                    value.volume = Math.max(0, Math.min(100, value.volume));
                    value.range = net.minecraft.util.Mth.clamp(value.range, 2, 24);
                    value.offsetX = net.minecraft.util.Mth.clamp(value.offsetX, -160, 160);
                    value.offsetY = net.minecraft.util.Mth.clamp(value.offsetY, -165, 50);
                    if (value.marks == null) value.marks = new HashMap<>();
                    if (value.excluded == null) value.excluded = new HashMap<>();
                    value.marks.values().removeIf(java.util.Objects::isNull);
                    value.excluded.values().removeIf(java.util.Objects::isNull);
                    value.excluded.values().forEach(set -> set.remove(null));
                    return value;
                }
            } catch (IOException | RuntimeException error) {
                LoggerFactory.getLogger("PocketStack").warn("Could not read settings", error);
            }
        }
        return new Prefs();
    }

    void save() {
        Path target = path();
        String snapshot = JSON.toJson(this);
        pending = CompletableFuture.runAsync(() -> {
            try {
                Files.createDirectories(target.getParent());
                Path temp = Files.createTempFile(target.getParent(), "dariellp-pocket-stack-", ".tmp");
                try {
                    Files.writeString(temp, snapshot);
                    try {
                        Files.move(temp, target, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
                    } catch (java.nio.file.AtomicMoveNotSupportedException error) {
                        Files.move(temp, target, StandardCopyOption.REPLACE_EXISTING);
                    }
                } finally {
                    Files.deleteIfExists(temp);
                }
            } catch (IOException | RuntimeException error) {
                LoggerFactory.getLogger("PocketStack").error("Could not save settings", error);
                Minecraft.getInstance().execute(() -> Pocket.message("Could not save Pocket Stack settings"));
            }
        }, WRITER);
    }

    static void drain() {
        pending.join();
    }
}
